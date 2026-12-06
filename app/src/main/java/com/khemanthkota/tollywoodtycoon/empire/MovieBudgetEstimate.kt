package com.khemanthkota.tollywoodtycoon.empire

internal data class MovieBudgetEstimate(
    val base: Int,
    val crew: Int,
    val decisions: Int,
    val reserve: Int,
    val paidRights: Int,
) {
    val remaining: Long get() = base.toLong() + crew + decisions + reserve
    val total: Long get() = remaining + paidRights

    fun crewLimit(target: Int, availableForCrew: Long): Long =
        minOf(availableForCrew, target.toLong() - (total - crew))
}
