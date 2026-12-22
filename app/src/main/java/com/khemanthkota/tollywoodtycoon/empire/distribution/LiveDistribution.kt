package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

data class StudioScreenRequest(val requested: Int, val previous: Int, val changedDay: Int)

data class LiveDistribution(
    val openingScreens: Int,
    val requestedPublicScreens: Int,
    val openingStudioScreens: Int,
    val lastScreens: Int = openingScreens,
    val promotionThrough: Int? = null,
    val studioRequest: StudioScreenRequest? = null,
) {
    init {
        require(openingScreens > 0 && requestedPublicScreens in 0..100 && openingStudioScreens >= 0 && lastScreens >= 0)
        require(studioRequest == null || (studioRequest.requested in 0..openingStudioScreens &&
            studioRequest.previous in 0..openingStudioScreens && studioRequest.changedDay >= 0))
    }

    internal val requestedStudioScreens: Int get() = studioRequest?.requested ?: openingStudioScreens

    internal fun studioScreensOn(releaseDay: Int, day: Int): Int {
        if (day.toLong() - releaseDay !in 0L until STUDIO_BOOKING_DAYS.toLong()) return 0
        val request = studioRequest ?: return openingStudioScreens
        return if (day == request.changedDay) request.previous else request.requested
    }

    internal fun encode() = JSONObject().put("opening", openingScreens).put("request", requestedPublicScreens)
        .put("owned", openingStudioScreens).put("last", lastScreens).put("promotion", promotionThrough)
        .put("studioRequest", studioRequest?.let {
            JSONObject().put("requested", it.requested).put("previous", it.previous).put("day", it.changedDay)
        })

    companion object {
        const val PROMOTION_COST = 6
        const val PROMOTION_DAYS = 3
        const val STUDIO_BOOKING_DAYS = 7

        internal fun decode(saved: JSONObject?): LiveDistribution? = saved?.let {
            LiveDistribution(it.getInt("opening"), it.getInt("request"), it.getInt("owned"),
                it.getInt("last"), it.optInt("promotion", -1).takeIf { day -> day >= 0 },
                it.optJSONObject("studioRequest")?.let { request ->
                    StudioScreenRequest(request.getInt("requested"), request.getInt("previous"), request.getInt("day"))
                })
        }

        internal fun allocate(requests: Map<Int, Int>, available: Int): Map<Int, Int> =
            ScreenAllocation.allocate(requests, available)

        internal fun screensFor(history: List<FilmResult>, day: Int, public: Int, owned: Int): Map<Int, Int> {
            val active = history.mapIndexedNotNull { index, film ->
                val run = film.exhibition?.takeUnless { it.complete } ?: return@mapIndexedNotNull null
                val daysSinceOpening = day - film.actualReleaseDay
                run.distribution?.takeIf { daysSinceOpening in 1 until ExhibitionRun.DURATION }
                    ?.let { index to it }
            }.toMap()
            val publicScreens = allocate(active.mapValues { it.value.requestedPublicScreens }, public)
            val studioScreens = allocate(active.mapValues { (index, run) ->
                run.studioScreensOn(history[index].actualReleaseDay, day)
            }, owned)
            return active.keys.associateWith { publicScreens.getValue(it) + studioScreens.getValue(it) }
        }
    }
}

internal enum class DistributionAction { ADD_SCREENS, DROP_SCREENS, PROMOTE, ADD_STUDIO_SCREEN, DROP_STUDIO_SCREEN }

internal fun Save.manageDistribution(index: Int, action: DistributionAction, availableCash: Long): Save? {
    val film = history.getOrNull(index) ?: return null
    val run = film.exhibition?.takeUnless { it.complete } ?: return null
    val distribution = run.distribution ?: return null
    val charge = if (action == DistributionAction.PROMOTE) LiveDistribution.PROMOTION_COST else 0
    if (charge > availableCash || charge > career.cash) return null
    val revised = when (action) {
        DistributionAction.ADD_SCREENS -> distribution.copy(requestedPublicScreens = (distribution.requestedPublicScreens + 10).coerceAtMost(100))
        DistributionAction.DROP_SCREENS -> distribution.copy(requestedPublicScreens = (distribution.requestedPublicScreens - 10).coerceAtLeast(0))
        DistributionAction.ADD_STUDIO_SCREEN, DistributionAction.DROP_STUDIO_SCREEN -> {
            if (gameDay.toLong() - film.actualReleaseDay !in 0L until (LiveDistribution.STUDIO_BOOKING_DAYS - 1).toLong()) return null
            val step = if (action == DistributionAction.ADD_STUDIO_SCREEN) 1 else -1
            val current = distribution.requestedStudioScreens
            val requested = (current.toLong() + step).coerceIn(0L, distribution.openingStudioScreens.toLong()).toInt()
            if (requested == current) return null
            val today = distribution.studioScreensOn(film.actualReleaseDay, gameDay)
            distribution.copy(studioRequest = StudioScreenRequest(requested, today, gameDay))
        }
        DistributionAction.PROMOTE -> {
            if ((distribution.promotionThrough ?: -1) > gameDay || ExhibitionRun.DURATION - run.daysCollected < LiveDistribution.PROMOTION_DAYS) {
                return null
            }
            distribution.copy(promotionThrough = gameDay + LiveDistribution.PROMOTION_DAYS)
        }
    }
    if (distribution == revised) return null
    val performance = film.performance?.let { record ->
        if (charge == 0 || record.costItems.isEmpty()) record
        else {
            val line = "Theatrical promotion"
            record.copy(costItems = record.costItems + (line to Math.addExact(record.costItems[line] ?: 0, charge)))
        }
    }
    val updated = film.copy(cost = Math.addExact(film.cost, charge), exhibition = run.copy(distribution = revised),
        performance = performance)
    return copy(history = history.mapIndexed { i, item -> if (i == index) updated else item },
        career = career.copy(cash = career.cash - charge), accounts = accounts.record(-charge.toLong()))
}

/** Observed delivery from the most recent settled day, never opening forecasts. */
internal data class DistributionDelivery(
    val screens: Int,
    val tickets: Int? = null,
    val shows: Int? = null,
    val occupancyPercent: Int? = null,
)

internal fun ExhibitionRun.latestDelivery(): DistributionDelivery? {
    if (daysCollected == 0) return null
    val i = daysCollected - 1
    val actual = ledger
    if (actual != null) {
        val capacity = actual.cap[i]
        return DistributionDelivery(actual.screens[i], actual.sold[i], actual.shows[i],
            if (capacity > 0) (100L * actual.sold[i] / capacity).toInt().coerceIn(0, 100) else null)
    }
    return if (track == null) distribution?.let { DistributionDelivery(it.lastScreens) } else null
}
