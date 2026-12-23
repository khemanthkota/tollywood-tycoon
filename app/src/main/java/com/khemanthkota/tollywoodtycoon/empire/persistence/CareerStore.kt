package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class CareerStore(context: Context, private val slot: String = "legacy") {
    private val prefs = empireCareerPreferences(context, slot)
    // Cash, the in-game date and the journal share a single committed snapshot.
    private var observedSnapshot = prefs.getString("career", null)
    private var lastSaved: Save? = null
    var journal by mutableStateOf(CashJournal())
        private set
    private var lastCash: Int? = null
    var notice by mutableStateOf("")
        private set

    fun load(): Save {
        val raw = prefs.getString("career", null)
        observedSnapshot = raw
        lastSaved = null
        if (raw == null) {
            lastCash = null
            journal = CashJournal()
            return newMarketStudio(kotlin.random.Random.nextInt()).also { lastSaved = it }
        }
        val snapshot = CareerSaveCodec.decode(CareerSaveProtection.open(raw, slot))
        lastCash = snapshot.save.career.cash
        journal = snapshot.journal
        return snapshot.save.also { lastSaved = it }
    }
    /** Explicit migration, called after verified portable recovery or by isolated QA. */
    fun enableProtection(): Boolean = synchronized(prefs) {
        val raw = prefs.getString("career", null) ?: return@synchronized false
        if (raw != observedSnapshot || lastSaved == null) return@synchronized false
        if (CareerSaveProtection.isProtected(raw)) return@synchronized true
        val sealedValue = try {
            // Validate the original and verify the exact encrypted payload before committing it.
            CareerSaveCodec.decode(raw)
            CareerSaveProtection.protect(raw, slot, createKey = true).also {
                check(CareerSaveProtection.open(it, slot) == raw) { "Career encryption verification failed" }
            }
        } catch (_: Exception) { return@synchronized false }
        val committed = prefs.edit().putString("career", sealedValue).commit()
        if (committed) observedSnapshot = sealedValue
        else {
            // SharedPreferences may change its in-memory value even when disk commit fails.
            // Best-effort rollback; the caller must not report successful protection.
            prefs.edit().putString("career", raw).commit()
        }
        committed
    }

    fun writeFinancialTransition(
        before: Save,
        after: Save,
        known: List<Pair<String, Long>>,
        reason: String = "Studio transaction",
    ): Boolean = synchronized(prefs) {
        if (lastSaved != before || after.career.cash.toLong() - before.career.cash != known.sumOf { it.second }) {
            return@synchronized false
        }
        write(after, reason, known)
    }

    fun write(
        s: Save,
        reason: String = "Studio transaction",
        known: List<Pair<String, Long>> = emptyList(),
    ): Boolean = synchronized(prefs) {
        if (observedSnapshot != prefs.getString("career", null)) return@synchronized false
        val protectedSave = observedSnapshot?.let(CareerSaveProtection::isProtected) == true
        // A damaged or unreadable protected career must never be replaced with a new save.
        if ((protectedSave || observedSnapshot?.trimStart()?.startsWith("{") == false) && lastSaved == null) return@synchronized false
        val startingCash = lastCash ?: if (s.requiresOwnedCrew) EconomicDifficulty.STANDARD.newStudioCash else Career().cash
        val restarting = reason == "New studio"
        val nextJournal = if (restarting) CashJournal(started = s.gameDay)
            else journal.record(s.gameDay, startingCash, s.career.cash, known, reason)
        val raw = CareerSaveCodec.encode(s, nextJournal)
        val encoded = if (protectedSave) {
            try { CareerSaveProtection.protect(raw, slot, createKey = false) }
            catch (_: Exception) { return@synchronized false }
        } else raw
        val previous = observedSnapshot
        val committed = prefs.edit().putString("career", encoded).commit()
        if (committed) {
            observedSnapshot = encoded
            lastSaved = s
            val change = s.career.cash.toLong() - startingCash
            val keyItems = known.filter { (label, amount) ->
                amount != 0L && (label.startsWith("Streaming") || label.startsWith("Salaries") || label.startsWith("Annual tax"))
            }
            if (keyItems.isNotEmpty()) {
                notice = keyItems.joinToString(" · ") { (label, amount) -> "$label ${CineCredits.lakh(kotlin.math.abs(amount))}" }
            } else if (restarting) {
                notice = ""
            } else if (kotlin.math.abs(change) >= 25 && known.none { it.first == "Theater operations" }) {
                notice = "$reason · ${if (change > 0) "+" else "−"}${CineCredits.lakh(kotlin.math.abs(change))}"
            }
            lastCash = s.career.cash
            journal = nextJournal
        } else {
            // A failed commit still changes the in-memory value. Put back the last saved career, or every later save
            // in this session would look like a conflict and be refused.
            prefs.edit().apply { if (previous == null) remove("career") else putString("career", previous) }.commit()
        }
        committed
    }
}

