package com.khemanthkota.tollywoodtycoon.empire

enum class StudioMarket(
    val label: String,
    val publicScreens: Int,
    val officeCost: Int,
    val requiredFilms: Int,
    val requiredCredibility: Int
) {
    TELUGU("Telugu", 100, 0, 0, 0),
    TAMIL("Tamil", 95, 140, 3, 55),
    HINDI("Hindi", 120, 240, 6, 65);

    companion object {
        fun fromSave(name: String): StudioMarket = entries.firstOrNull { it.name == name } ?: TELUGU
    }
}

internal fun Set<StudioMarket>.openOffice(
    market: StudioMarket,
    career: Career,
    availableCash: Long
): Set<StudioMarket>? {
    if (market in this || market == StudioMarket.TELUGU ||
        career.completed < market.requiredFilms || career.credibility < market.requiredCredibility ||
        availableCash < market.officeCost) return null
    return this + market
}
