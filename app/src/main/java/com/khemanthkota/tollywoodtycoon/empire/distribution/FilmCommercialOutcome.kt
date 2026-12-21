package com.khemanthkota.tollywoodtycoon.empire

internal enum class FilmCommercialOutcome(val label: String) {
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

internal val FilmResult.fullMovieCost: Long get() = cost.toLong() + (performance?.prepaidStoryRights ?: 0)

internal val FilmResult.commercialOutcome: FilmCommercialOutcome?
    get() = if (exhibition?.complete == false) null
        else FilmCommercialOutcome.classify(revenue.toLong() - fullMovieCost, fullMovieCost)

internal enum class MovieLibraryOrder(val label: String) {
    RECENT("Newest"), PROFIT("Highest profit"), QUALITY("Highest quality")
}

internal fun orderedMovieIndices(
    history: List<FilmResult>,
    genre: Genre?,
    order: MovieLibraryOrder,
    outcome: FilmCommercialOutcome? = null,
): List<Int> {
    val dates = compareByDescending<Int> { history[it].actualReleaseDay }.thenByDescending { it }
    val ordering = when (order) {
        MovieLibraryOrder.RECENT -> dates
        MovieLibraryOrder.PROFIT -> compareByDescending<Int> { history[it].revenue.toLong() - history[it].fullMovieCost }.then(dates)
        MovieLibraryOrder.QUALITY -> compareByDescending<Int> { history[it].quality }.then(dates)
    }
    return history.indices.filter { index ->
        val film = history[index]
        (genre == null || film.genre == genre) && (outcome == null || film.commercialOutcome == outcome)
    }.sortedWith(ordering)
}
