package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.roundToInt

/** Comparable opening conditions; the score is not a revenue or profit forecast. */
internal data class ReleaseOpportunity(val publicScreens: Int, val privateScreens: Int,
    val occupancyPercent: Int, val rivalCount: Int, val capacityScore: Double) {
    val availableScreens: Int get() = publicScreens + privateScreens
}

internal fun ReleaseForecast.opportunity(): ReleaseOpportunity = ReleaseOpportunity(
    (availableScreens - studioScreens).coerceAtLeast(0), studioScreens.coerceIn(0, availableScreens),
    (occupancy * 100).roundToInt(), rivals.size, availableScreens * occupancy)

internal fun ReleaseOpportunity.comparisonTo(baseline: ReleaseOpportunity): String {
    val screens = availableScreens - baseline.availableScreens
    val occupancy = occupancyPercent - baseline.occupancyPercent
    val screenLabel = when {
        screens > 0 -> "+$screens screens"
        screens < 0 -> "$screens screens"
        else -> "Same screens"
    }
    val occupancyLabel = when {
        occupancy > 0 -> "+$occupancy pts occupancy"
        occupancy < 0 -> "$occupancy pts occupancy"
        else -> "Same occupancy"
    }
    return "$screenLabel · $occupancyLabel"
}

internal data class RivalRecordedPerformance(val releases: Int, val netResult: Long, val latest: RivalFilmCredit?)

internal fun rivalRecordedPerformance(studio: String, day: Int, credits: List<RivalFilmCredit>): RivalRecordedPerformance {
    val films = credits.filter { it.studio == studio && it.day in 0..day }
    val recent = films.filter { day.toLong() - it.day < 90L }
    return RivalRecordedPerformance(recent.size, recent.sumOf { it.profit.toLong() }, films.maxByOrNull { it.day })
}
