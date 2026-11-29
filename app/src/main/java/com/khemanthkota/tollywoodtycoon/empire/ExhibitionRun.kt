package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import kotlin.math.roundToInt

/** The settlement forecast stays in the save while the public film record tracks collections to date. */
data class ExhibitionRun(
    val targetGross: Int,
    val targetStudioShare: Int,
    val daysCollected: Int = 0,
    val distribution: LiveDistribution? = null,
) {
    init {
        require(targetGross >= 0 && targetStudioShare in 0..targetGross && daysCollected in 0..DURATION)
    }

    val complete: Boolean get() = daysCollected == DURATION

    internal fun encode() = JSONObject().put("gross", targetGross)
        .put("share", targetStudioShare).put("days", daysCollected).put("distribution", distribution?.encode())

    internal fun collect(film: FilmResult, day: Int, allocatedScreens: Int? = null): FilmResult {
        val elapsed = (day - film.actualReleaseDay + 1).coerceIn(0, DURATION)
        if (elapsed <= daysCollected) return film
        val grossDelta = total(targetGross, elapsed) - total(targetGross, daysCollected)
        val receipts = total(targetStudioShare, elapsed) - total(targetStudioShare, daysCollected)
        val deployment = distribution
        val screens = allocatedScreens ?: deployment?.openingScreens
        val capacity = if (deployment != null && screens != null) {
            (screens.toDouble() / deployment.openingScreens).coerceIn(0.0, 1.5)
        } else 1.0
        val promoted = deployment?.promotionThrough?.let { day <= it } == true
        val exposure = capacity * if (promoted) 1.25 else 1.0
        return film.copy(
            gross = Math.addExact(film.gross, (grossDelta * exposure).roundToInt()),
            revenue = Math.addExact(film.revenue, (receipts * exposure).roundToInt()),
            exhibition = copy(daysCollected = elapsed,
                distribution = deployment?.copy(lastScreens = screens ?: deployment.lastScreens)),
        )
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
            ExhibitionRun(it.getInt("gross"), it.getInt("share"), it.getInt("days"),
                LiveDistribution.decode(it.optJSONObject("distribution")))
        }

        internal fun open(projected: FilmResult, forecast: ReleaseForecast? = null): FilmResult {
            if (projected.gross <= 0) return projected
            val distribution = forecast?.takeIf { it.availableScreens > 0 }?.let {
                LiveDistribution(it.availableScreens, (it.availableScreens - it.studioScreens).coerceIn(0, 100), it.studioScreens)
            }
            val run = ExhibitionRun(projected.gross, projected.revenue - projected.rights, distribution = distribution)
            return run.collect(projected.copy(gross = 0, revenue = projected.rights, exhibition = run), projected.actualReleaseDay)
        }
    }
}
