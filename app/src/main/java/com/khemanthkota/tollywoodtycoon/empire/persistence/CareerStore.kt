package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class CareerStore(context: Context, slot: String = "legacy") {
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
        val snapshot = CareerSaveCodec.decode(raw)
        lastCash = snapshot.save.career.cash
        journal = snapshot.journal
        return snapshot.save.also { lastSaved = it }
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
        val startingCash = lastCash ?: if (s.requiresOwnedCrew) EconomicDifficulty.STANDARD.newStudioCash else Career().cash
        val restarting = reason == "New studio"
        val nextJournal = if (restarting) CashJournal(started = s.gameDay)
            else journal.record(s.gameDay, startingCash, s.career.cash, known, reason)
        val encoded = CareerSaveCodec.encode(s, nextJournal)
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
        }
        committed
    }
}

