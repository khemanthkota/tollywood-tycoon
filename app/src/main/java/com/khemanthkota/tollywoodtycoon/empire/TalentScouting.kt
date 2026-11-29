package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random

internal data class TalentRoster(
    val discovered: Set<Talent> = emptySet(),
    val nextScoutingDay: Int = 0,
) {
    fun available(completedFilms: Int): List<Talent> = Talent.entries.filter { isAvailable(it, completedFilms) }

    fun isAvailable(talent: Talent, completedFilms: Int): Boolean =
        talent.requiredFilms <= completedFilms && canBrowse(talent)

    fun canBrowse(talent: Talent): Boolean = !talent.requiresScouting || talent in discovered

    fun prospect(seed: Int, day: Int, completedFilms: Int = 0): Talent? {
        val randomSeed = seed xor (day / SCOUT_INTERVAL)
        val legacy = legacyScouts.shuffled(Random(randomSeed)).firstOrNull { it !in discovered }
        return legacy ?: expansionScouts
            .filter { it.requiredFilms <= completedFilms }
            .shuffled(Random(randomSeed))
            .firstOrNull { it !in discovered }
    }

    fun nextScoutingUnlock(completedFilms: Int): Int? = expansionScouts
        .filter { it !in discovered && it.requiredFilms > completedFilms }
        .minOfOrNull { it.requiredFilms }

    fun discover(candidate: Talent, seed: Int, day: Int, availableCash: Long, completedFilms: Int = 0): TalentRoster? {
        if (day < nextScoutingDay || availableCash < SCOUT_COST || prospect(seed, day, completedFilms) != candidate) return null
        return TalentRoster(discovered + candidate, day + SCOUT_INTERVAL)
    }

    companion object {
        const val SCOUT_COST = 12
        const val SCOUT_INTERVAL = 28
        private val legacyScouts = Talent.entries.filter { it.requiresScouting && it.requiredFilms == 0 }
        private val expansionScouts = Talent.entries.filter { it.requiresScouting && it.requiredFilms > 0 }
    }
}
