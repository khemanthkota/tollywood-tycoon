package com.khemanthkota.tollywoodtycoon.empire

internal val simulationSpeeds = listOf(0, 1, 2, 5, 10)

internal enum class DeadlineUrgency { UPCOMING, APPROACHING, CRITICAL }
internal enum class DeadlineGuard(val label: String) {
    MANUAL("Alerts only"), SLOW("Slow to 1× when critical"), PAUSE("Pause when critical")
}

internal enum class DeadlineDestination { OTT, LIBRARY, CONTRACTS, ASSETS }

internal data class SimulationDeadline(
    val key: String,
    val title: String,
    val expiresDay: Int,
    val destination: DeadlineDestination,
    val slotId: String? = null,
    val filmIndex: Int? = null
) {
    fun urgency(day: Int): DeadlineUrgency? = when (expiresDay - day) {
        1 -> DeadlineUrgency.CRITICAL
        in 2..3 -> DeadlineUrgency.APPROACHING
        in 4..7 -> DeadlineUrgency.UPCOMING
        else -> null
    }

    fun token(day: Int) = "$key:$expiresDay:${urgency(day)}"
}

internal fun guardedSimulationSpeed(requested: Int, guard: DeadlineGuard, critical: Boolean): Int =
    if (!critical) requested else when (guard) {
        DeadlineGuard.MANUAL -> requested
        DeadlineGuard.SLOW -> minOf(requested, 1)
        DeadlineGuard.PAUSE -> 0
    }

internal fun Save.simulationDeadlines(): List<SimulationDeadline> = buildList {
    fun ott(movie: Production?, signed: RightsOffer?, offers: List<RightsNegotiation>, slotId: String?) {
        if (movie == null || signed != null) return
        for (deal in offers) {
            val expires = deal.expiresDay ?: continue
            if (!deal.isOpenOn(gameDay)) continue
            add(SimulationDeadline("ott:${movie.seed}:${movie.plan.title}:${deal.offer.buyer}",
                "${deal.offer.buyer} · ${movie.plan.title}", expires, DeadlineDestination.OTT, slotId))
        }
    }

    ott(pending, ottDeal, ottOffers, null)
    slots.movies.forEach { ott(it.production, it.ottDeal, it.ottOffers, it.id) }
    history.forEachIndexed { index, film ->
        if (!film.ottSold && film.actualReleaseDay >= 0 && film.gross > 0) {
            add(SimulationDeadline("library:$index", "OTT sales window · ${film.title}",
                film.actualReleaseDay + PostReleaseStreaming.LAST_SALE_DAY + 1, DeadlineDestination.LIBRARY, filmIndex = index))
        }
    }
    contracts.filter { it.remainingFilms > 0 }.forEach {
        val talentName = Talent.entries.firstOrNull { talent -> talent.name == it.talent }?.displayName ?: it.talent
        add(SimulationDeadline("contract:${it.id}", "Talent agreement · $talentName",
            it.expiresDay, DeadlineDestination.CONTRACTS))
    }
    owned.filter { it.renter != null }.forEach {
        add(SimulationDeadline("booking:${it.id}", "Equipment booking · ${it.technologyId}",
            it.bookedUntil, DeadlineDestination.ASSETS))
    }
}.filter { it.urgency(gameDay) != null }.sortedWith(compareBy({ it.expiresDay }, { it.key }))
