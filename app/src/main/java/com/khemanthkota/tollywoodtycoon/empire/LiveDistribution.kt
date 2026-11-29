package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

data class LiveDistribution(
    val openingScreens: Int,
    val requestedPublicScreens: Int,
    val openingStudioScreens: Int,
    val lastScreens: Int = openingScreens,
    val promotionThrough: Int? = null,
) {
    init {
        require(openingScreens > 0 && requestedPublicScreens in 0..100 && openingStudioScreens >= 0 && lastScreens >= 0)
    }

    internal fun encode() = JSONObject().put("opening", openingScreens).put("request", requestedPublicScreens)
        .put("owned", openingStudioScreens).put("last", lastScreens).put("promotion", promotionThrough)

    companion object {
        const val PROMOTION_COST = 6
        const val PROMOTION_DAYS = 3

        internal fun decode(saved: JSONObject?): LiveDistribution? = saved?.let {
            LiveDistribution(it.getInt("opening"), it.getInt("request"), it.getInt("owned"),
                it.getInt("last"), it.optInt("promotion", -1).takeIf { day -> day >= 0 })
        }

        internal fun allocate(requests: Map<Int, Int>, available: Int): Map<Int, Int> {
            require(available >= 0 && requests.values.all { it >= 0 })
            val total = requests.values.sumOf { it.toLong() }
            if (total <= available) return requests
            val weighted = requests.mapValues { (_, request) -> request.toLong() * available }
            val allocated = weighted.mapValues { (_, weight) -> (weight / total).toInt() }.toMutableMap()
            val spare = available - allocated.values.sum()
            // Use the largest fractional shares first, breaking equal shares in film-history order.
            weighted.entries.sortedWith(compareByDescending<Map.Entry<Int, Long>> { it.value % total }.thenBy { it.key })
                .take(spare).forEach { (index, _) -> allocated[index] = allocated.getValue(index) + 1 }
            return allocated
        }

        internal fun screensFor(history: List<FilmResult>, day: Int, public: Int, owned: Int): Map<Int, Int> {
            val active = history.mapIndexedNotNull { index, film ->
                val run = film.exhibition?.takeUnless { it.complete } ?: return@mapIndexedNotNull null
                val daysSinceOpening = day - film.actualReleaseDay
                run.distribution?.takeIf { daysSinceOpening in 1 until ExhibitionRun.DURATION }
                    ?.let { index to it }
            }.toMap()
            val publicScreens = allocate(active.mapValues { it.value.requestedPublicScreens }, public)
            val studioScreens = allocate(active.mapValues { (index, run) ->
                if (day - history[index].actualReleaseDay <= 6) run.openingStudioScreens else 0
            }, owned)
            return active.keys.associateWith { publicScreens.getValue(it) + studioScreens.getValue(it) }
        }
    }
}

internal enum class DistributionAction { ADD_SCREENS, DROP_SCREENS, PROMOTE }

internal fun Save.manageDistribution(index: Int, action: DistributionAction, availableCash: Long): Save? {
    val film = history.getOrNull(index) ?: return null
    val run = film.exhibition?.takeUnless { it.complete } ?: return null
    val distribution = run.distribution ?: return null
    val charge = if (action == DistributionAction.PROMOTE) LiveDistribution.PROMOTION_COST else 0
    if (charge > availableCash || charge > career.cash) return null
    val revised = when (action) {
        DistributionAction.ADD_SCREENS -> distribution.copy(requestedPublicScreens = (distribution.requestedPublicScreens + 10).coerceAtMost(100))
        DistributionAction.DROP_SCREENS -> distribution.copy(requestedPublicScreens = (distribution.requestedPublicScreens - 10).coerceAtLeast(0))
        DistributionAction.PROMOTE -> {
            if ((distribution.promotionThrough ?: -1) > gameDay || ExhibitionRun.DURATION - run.daysCollected < LiveDistribution.PROMOTION_DAYS) {
                return null
            }
            distribution.copy(promotionThrough = gameDay + LiveDistribution.PROMOTION_DAYS)
        }
    }
    if (distribution == revised) return null
    val updated = film.copy(cost = Math.addExact(film.cost, charge), exhibition = run.copy(distribution = revised))
    return copy(history = history.mapIndexed { i, item -> if (i == index) updated else item },
        career = career.copy(cash = career.cash - charge), accounts = accounts.record(-charge.toLong()))
}
