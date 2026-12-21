package com.khemanthkota.tollywoodtycoon.empire

enum class FilmCommercialOutcome(val label: String) {
    DISASTER("Disaster"),
    FLOP("Flop"),
    BELOW_AVERAGE("Below average"),
    AVERAGE("Average"),
    BREAK_EVEN("Break-even"),
    HIT("Hit"),
    SUPER_HIT("Super hit"),
    BLOCKBUSTER("Blockbuster"),
    INDUSTRY_HIT("Industry hit");

    companion object {
        fun classify(profit: Long, productionCost: Long): FilmCommercialOutcome? {
            if (productionCost <= 0) return null
            val roi = profit.toDouble() / productionCost
            return when {
                profit == 0L -> BREAK_EVEN
                roi <= -.60 -> DISASTER
                roi <= -.30 -> FLOP
                roi <= -.10 -> BELOW_AVERAGE
                roi < .20 -> AVERAGE
                roi < .50 -> HIT
                roi < 1.00 -> SUPER_HIT
                roi < 2.00 -> BLOCKBUSTER
                else -> INDUSTRY_HIT
            }
        }
    }
}

