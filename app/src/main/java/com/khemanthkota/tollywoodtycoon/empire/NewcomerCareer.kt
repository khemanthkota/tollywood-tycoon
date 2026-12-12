package com.khemanthkota.tollywoodtycoon.empire

/** Career state overlays the existing celebrity identity, photos and genre specialties. */
internal data class NewcomerCareer(
    val talent: Talent,
    val debutDay: Int,
    val popularity: Int = (talent.appeal / 3).coerceIn(5, 20),
    val films: Int = 0,
    val acting: Int = talent.skill
) {
    val feeLakh: Int get() = (talent.fee.toLong() * (20 + popularity * 2) / 100)
        .toInt().coerceAtLeast(3)

    fun afterRelease(performance: Int, audienceResponse: Int): NewcomerCareer {
        val response = audienceResponse.coerceIn(0, 100)
        val skill = performance.coerceIn(0, 100)
        val gain = ((response - 50) / 5 + (skill - 50) / 10).coerceIn(-8, 15)
        return copy(popularity = (popularity + gain).coerceIn(0, 100),
            acting = (acting + if (skill >= 60) 1 else 0).coerceAtMost(100),
            films = films + 1)
    }
}

internal object NewcomerIntake {
    const val INTERVAL_DAYS = 180

    /** Only undiscovered, eligible existing profiles can enter; no duplicate identities. */
    fun candidates(roster: TalentRoster, completedFilms: Int, existing: Set<Talent>): List<Talent> =
        LeadRole.entries.mapNotNull { role ->
            Talent.entries.filter { it.role == role && it.requiresScouting &&
                it.requiredFilms <= completedFilms && !roster.canBrowse(it) && it !in existing }
                .minWithOrNull(compareBy<Talent> { it.requiredFilms }.thenBy { it.appeal }.thenBy { it.name })
        }
}
