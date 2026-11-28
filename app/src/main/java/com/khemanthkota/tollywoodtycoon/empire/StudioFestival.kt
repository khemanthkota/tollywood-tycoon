package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random

internal enum class FestivalResult(val label: String, val credibility: Int, val audience: Int) {
    WINNER("Jury winner", 8, 5),
    NOMINATED("Official nominee", 3, 2),
    NOT_SELECTED("Passed over by the jury", 0, 0)
}

internal data class FestivalEntry(
    val year: Int,
    val filmTitle: String,
    val releaseDay: Int,
    val juryScore: Int,
    val result: FestivalResult? = null
)

internal object StudioFestival {
    const val NAME = "Deccan Film Festival"
    const val ENTRY_COST = 12
    const val SUBMISSIONS_START = 250
    const val SUBMISSIONS_END = 305
    const val CEREMONY_DAY = 330
    private const val YEAR_LENGTH = 365

    fun entriesOpen(day: Int): Boolean = day % YEAR_LENGTH in SUBMISSIONS_START..SUBMISSIONS_END

    fun eligible(day: Int, film: FilmResult): Boolean =
        film.actualReleaseDay in (day / YEAR_LENGTH * YEAR_LENGTH)..day && film.quality >= 50

    fun submit(
        day: Int,
        film: FilmResult,
        history: List<FestivalEntry>,
        availableCash: Long
    ): FestivalEntry? {
        val year = day / YEAR_LENGTH
        if (!entriesOpen(day) || !eligible(day, film) || history.any { it.year == year } ||
            availableCash < ENTRY_COST) return null
        val buzz = (film.productionDecisions.count { it.quality > 0 } / 3).coerceAtMost(5)
        return FestivalEntry(year, film.title, film.actualReleaseDay, (film.quality + buzz).coerceAtMost(100))
    }

    fun resolve(day: Int, entry: FestivalEntry): FestivalEntry {
        if (entry.result != null || day / YEAR_LENGTH < entry.year ||
            (day / YEAR_LENGTH == entry.year && day % YEAR_LENGTH < CEREMONY_DAY)) return entry
        val rivalScore = Random(entry.year xor 7413).nextInt(74, 90)
        val outcome = when {
            entry.juryScore >= rivalScore -> FestivalResult.WINNER
            entry.juryScore >= rivalScore - 12 -> FestivalResult.NOMINATED
            else -> FestivalResult.NOT_SELECTED
        }
        return entry.copy(result = outcome)
    }
}
