package com.khemanthkota.tollywoodtycoon.empire

internal data class MovieRevenueForecast(val low: Long, val high: Long) {
    fun profitRange(totalCost: Long) = (low - totalCost)..(high - totalCost)
}

// Illustrative mid-range results from the same release model, with independent scenario seeds.
// Never inspect the production's eventual outcome or assume an unsigned streaming deal.
internal fun Save.previewTheatricalRevenue(
    movie: Production,
    assignments: Map<FilmCraft, CraftInvestment>,
    day: Int,
): MovieRevenueForecast {
    val forecast = ReleaseSeasonPlanner.around(day, "Telugu", 0)
        .forecast(day, "Telugu", movie.releaseAppeal(), 100, genre = movie.plan.genre)
    val safeCash = Int.MAX_VALUE / 2
    val plan = movie.plan.copy(budget = maxOf(movie.plan.budget, movie.plan.minimumCost))
    val scenarios = (0 until 15).map { index ->
        EmpireEngine.finishWithRights(
            career.copy(cash = safeCash),
            movie.copy(plan = plan, event = false, seed = 731 * index + 17),
            null, assignments, RightsBook(), forecast, craftStaff, craftAssets.available(gameDay),
        ).second.revenue.toLong()
    }.sorted()
    return MovieRevenueForecast(scenarios[3], scenarios[11])
}
