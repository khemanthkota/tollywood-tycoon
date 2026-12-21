package com.khemanthkota.tollywoodtycoon.empire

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
