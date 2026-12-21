package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random

internal object AudienceTrends {
    private const val CYCLE_DAYS = 28

    fun multiplier(genre: Genre, day: Int): Double {
        require(day >= 0)
        val cycle = day / CYCLE_DAYS
        val fraction = (day % CYCLE_DAYS).toDouble() / CYCLE_DAYS
        val start = anchor(genre, cycle)
        val end = anchor(genre, cycle + 1)
        return (start + (end - start) * fraction) / 100.0
    }

    private fun anchor(genre: Genre, cycle: Int): Int =
        Random((genre.ordinal * 0x4553) xor cycle xor 0x1A3E).nextInt(88, 113)
}
