package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random

internal data class TalentRoster(
    val discovered: Set<Talent> = emptySet(),
    val nextScoutingDay: Int = 0,
) {
    val available: List<Talent>
        get() = Talent.entries.filter { !it.requiresScouting || it in discovered }

    fun prospect(seed: Int, day: Int): Talent? =
        Talent.entries.filter { it.requiresScouting }
            .shuffled(Random(seed xor (day / SCOUT_INTERVAL)))
            .firstOrNull { it !in discovered }

    fun discover(candidate: Talent, seed: Int, day: Int, availableCash: Long): TalentRoster? {
        if (day < nextScoutingDay || availableCash < SCOUT_COST || prospect(seed, day) != candidate) return null
        return TalentRoster(discovered + candidate, day + SCOUT_INTERVAL)
    }

    companion object {
        const val SCOUT_COST = 12
        const val SCOUT_INTERVAL = 28
    }
}
