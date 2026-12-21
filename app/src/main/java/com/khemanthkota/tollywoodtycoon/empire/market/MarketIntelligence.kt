package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.roundToInt

internal data class GenreMarketSignal(
    val genre: Genre,
    val demandToday: Int,
    val demandAtPremiere: Int,
    val rivalsFocused: Int,
)

internal object MarketIntelligence {
    fun genreSignals(day: Int, premiereDay: Int, rivals: List<RivalStudio>): List<GenreMarketSignal> {
        require(premiereDay >= day)
        return Genre.entries.map { genre ->
            GenreMarketSignal(
                genre = genre,
                demandToday = (AudienceTrends.multiplier(genre, day) * 100).roundToInt(),
                demandAtPremiere = (AudienceTrends.multiplier(genre, premiereDay) * 100).roundToInt(),
                rivalsFocused = rivals.count { it.preferredGenre == genre },
            )
        }
    }
}
