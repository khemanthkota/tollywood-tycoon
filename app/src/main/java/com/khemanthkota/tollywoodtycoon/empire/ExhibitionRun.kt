package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** The settlement forecast stays in the save while the public film record tracks collections to date. */
data class ExhibitionRun(val targetGross: Int, val targetStudioShare: Int, val daysCollected: Int = 0) {
    init {
        require(targetGross >= 0 && targetStudioShare in 0..targetGross && daysCollected in 0..DURATION)
    }

    val complete: Boolean get() = daysCollected == DURATION

    internal fun encode() = JSONObject().put("gross", targetGross)
        .put("share", targetStudioShare).put("days", daysCollected)

    internal fun collect(film: FilmResult, day: Int): FilmResult {
        val elapsed = (day - film.actualReleaseDay + 1).coerceIn(0, DURATION)
        if (elapsed <= daysCollected) return film
        val grossDelta = total(targetGross, elapsed) - total(targetGross, daysCollected)
        val receipts = total(targetStudioShare, elapsed) - total(targetStudioShare, daysCollected)
        return film.copy(gross = film.gross + grossDelta, revenue = film.revenue + receipts,
            exhibition = copy(daysCollected = elapsed))
    }

    private fun total(amount: Int, days: Int): Int =
        (amount.toLong() * cumulativeWeight[days] / cumulativeWeight.last()).toInt()

    companion object {
        const val DURATION = 28
        private val cumulativeWeight = (0 until DURATION).runningFold(0) { weight, index ->
            weight + when (index) {
                0 -> 17
                1 -> 14
                2 -> 12
                in 3..6 -> 5
                in 7..13 -> 3
                in 14..20 -> 2
                else -> 1
            }
        }

        internal fun decode(json: JSONObject?): ExhibitionRun? = json?.let {
            ExhibitionRun(it.getInt("gross"), it.getInt("share"), it.getInt("days"))
        }

        internal fun open(projected: FilmResult): FilmResult {
            if (projected.gross <= 0) return projected
            val run = ExhibitionRun(projected.gross, projected.revenue - projected.rights)
            return run.collect(projected.copy(gross = 0, revenue = projected.rights, exhibition = run), projected.actualReleaseDay)
        }
    }
}
