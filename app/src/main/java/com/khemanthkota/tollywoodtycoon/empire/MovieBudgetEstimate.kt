package com.khemanthkota.tollywoodtycoon.empire

internal data class MovieBudgetEstimate(
    val base: Int,
    val crew: Int,
    val decisions: Int,
    val reserve: Int,
    val paidRights: Int,
    val buffer: Int = 0,
) {
    val remaining: Long get() = base.toLong() + crew + decisions + reserve
    val committed: Long get() = remaining + paidRights
    val total: Long get() = committed + buffer

    fun crewLimit(target: Int, availableForCrew: Long): Long =
        minOf(availableForCrew, target.toLong() - (committed - crew))
}
