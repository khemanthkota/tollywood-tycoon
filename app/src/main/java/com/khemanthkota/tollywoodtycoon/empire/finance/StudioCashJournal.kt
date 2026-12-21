package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject

internal data class CashMovement(val day: Int, val reason: String, val amount: Long)

internal data class CashJournal(val movements: List<CashMovement> = emptyList(), val started: Int? = null) {
    fun record(day: Int, before: Int, after: Int, known: List<Pair<String, Long>>, fallback: String): CashJournal {
        val remainder = after.toLong() - before - known.sumOf { it.second }
        val entries = (known + (fallback to remainder)).filter { it.second != 0L }
            .map { (reason, amount) -> CashMovement(day, reason, amount) }
        val cutoff = (day - 730).coerceAtLeast(0)
        return CashJournal((movements + entries).filter { it.day >= cutoff }, maxOf(started ?: day, cutoff))
    }

    fun statement(period: (Int) -> Boolean): Pair<Long, Long> {
        val amounts = movements.filter { period(it.day) }.map { it.amount }
        return amounts.filter { it > 0 }.sum() to -amounts.filter { it < 0 }.sum()
    }

    fun encode() = JSONObject().put("started", started).put("entries", JSONArray().apply {
        movements.forEach { put(JSONObject().put("day", it.day).put("reason", it.reason).put("amount", it.amount)) }
    })

    companion object {
        fun decode(value: JSONObject?): CashJournal {
            val entries = value?.optJSONArray("entries") ?: return CashJournal()
            return CashJournal(List(entries.length()) { index ->
                val item = entries.getJSONObject(index)
                CashMovement(item.getInt("day"), item.getString("reason"), item.getLong("amount"))
            }, value.optInt("started", -1).takeIf { it >= 0 })
        }

        // Transactions posted on closing day belong to the period that just closed.
        fun month(day: Int) = (day - 1).coerceAtLeast(0).toLong() * 12 / 365
        fun year(day: Int) = (day - 1).coerceAtLeast(0) / 365
    }
}
