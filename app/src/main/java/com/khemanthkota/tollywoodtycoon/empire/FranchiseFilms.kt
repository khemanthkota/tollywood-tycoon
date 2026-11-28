package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.roundToInt

enum class FollowUpKind(val label: String, val developmentCost: Int) {
    SEQUEL("Sequel", 25),
    REMAKE("Remake", 15)
}

data class FranchiseFilm(
    val kind: FollowUpKind,
    val sourceIndex: Int,
    val franchiseIndex: Int,
    val recognition: Int
) {
    init {
        require(sourceIndex >= 0 && franchiseIndex in 0..sourceIndex)
        require(recognition in -15..30)
    }

    val demandMultiplier: Double get() = 1.0 + recognition / 100.0
}

internal fun List<FilmResult>.develop(index: Int, kind: FollowUpKind): FranchiseFilm? {
    val source = getOrNull(index) ?: return null
    if (source.actualReleaseDay < 0) return null
    val returnOnCost = if (source.cost > 0) source.profit.toDouble() / source.cost else 0.0
    val returnSignal = (returnOnCost * 12).coerceIn(-10.0, 15.0)
    val reception = (source.quality - 55) * .45 + returnSignal
    val recognition = when (kind) {
        FollowUpKind.SEQUEL -> reception.roundToInt().coerceIn(-15, 30)
        FollowUpKind.REMAKE -> (reception * .55 + 4).roundToInt().coerceIn(-8, 20)
    }
    return FranchiseFilm(kind, index, source.franchise?.franchiseIndex ?: index, recognition)
}
