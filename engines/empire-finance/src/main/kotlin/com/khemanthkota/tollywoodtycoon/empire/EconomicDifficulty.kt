package com.khemanthkota.tollywoodtycoon.empire

enum class EconomicDifficulty(
    val label: String,
    val openingCash: Int,
    val boxOfficeSharePercent: Int,
    val loanRateAdjustmentBps: Int
) {
    ACCESSIBLE("Accessible", 1250, 50, -250),
    STANDARD("Standard", 1000, 45, 0),
    EXPERT("Expert", 800, 40, 300);

    val newStudioCash get() = openingCash + 500

    fun loanRateBps(credibility: Int): Int = 1800 - credibility * 10 + loanRateAdjustmentBps

    companion object {
        fun fromSave(value: String): EconomicDifficulty = entries.firstOrNull { it.name == value } ?: STANDARD
    }
}
