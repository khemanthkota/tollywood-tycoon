package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class LiveDistributionTest {
    private val projection = FilmResult("Premiere", 73, 931, 0, 419, 314, 0, actualReleaseDay = 100,
        performance = FilmPerformance(314, 30, null, null, null, null, null, null, false, 45,
            costItems = mapOf("Production" to 314)))
    private val forecast = ReleaseForecast(100, emptyList(), emptyList(), 1.0, 100, .65)

    @Test fun deliveryShowsActualSettledAdmissionsRatherThanForecast() {
        val distribution = LiveDistribution(100, 80, 0, lastScreens = 99)
        val ledger = Sales().apply {
            screens[0] = 12; sold[0] = 900; cap[0] = 1200; shows[0] = 48
        }
        val run = ExhibitionRun(100, 45, distribution = distribution, ledger = ledger)
        assertNull(run.latestDelivery())
        assertEquals(DistributionDelivery(12, 900, 48, 75), run.copy(daysCollected = 1).latestDelivery())
        assertEquals(DistributionDelivery(0, 0, 0, null), run.copy(daysCollected = 2).latestDelivery())
        assertEquals(DistributionDelivery(99), run.copy(daysCollected = 1, ledger = null).latestDelivery())
    }

    @Test fun overlappingRunsShareAvailableScreens() {
        val opening = ExhibitionRun.open(projection, forecast)
        val second = ExhibitionRun.open(projection.copy(title = "Second"), forecast)
        assertEquals(mapOf(0 to 33, 1 to 32), LiveDistribution.screensFor(listOf(opening, second), 101, 65, 0))
        val reduced = opening.exhibition!!.collect(opening, 101, 30)
        val full = opening.exhibition.collect(opening, 101, 100)
        assertTrue(reduced.gross > opening.gross)
        assertTrue(full.gross > reduced.gross)
        assertEquals(reduced, reduced.exhibition!!.collect(reduced, 101, 100))
    }

    @Test fun promotionChargesOnceAndOnlyChangesFutureCollections() {
        val opening = ExhibitionRun.open(projection, forecast)
        val state = Save(career = Career(cash = 100), history = listOf(opening), gameDay = 100)
        assertNull(state.manageDistribution(0, DistributionAction.PROMOTE, 5))
        val promoted = requireNotNull(state.manageDistribution(0, DistributionAction.PROMOTE, 6))
        assertEquals(94, promoted.career.cash)
        assertEquals(-6L, promoted.accounts.taxableProfit)
        val film = promoted.history.single()
        assertEquals(opening.cost + 6, film.cost)
        assertEquals(6, film.performance?.costItems?.get("Theatrical promotion"))
        assertEquals(film.cost, film.performance?.costItems?.values?.sum())
        assertEquals(opening.gross, film.gross)
        assertNull(promoted.manageDistribution(0, DistributionAction.PROMOTE, 100))
        val regular = opening.exhibition!!.collect(opening, 101, 100)
        val boosted = film.exhibition!!.collect(film, 101, 100)
        assertTrue(boosted.gross > regular.gross)
        assertEquals(regular.rights, boosted.rights)
    }

    @Test fun remainingScreensGoToLargestUnmetProportionalShares() {
        val requests = linkedMapOf(0 to 1, 1 to 99, 2 to 0)
        assertEquals(mapOf(0 to 0, 1 to 1, 2 to 0), LiveDistribution.allocate(requests, 1))
        assertEquals(mapOf(0 to 1, 1 to 98, 2 to 0), LiveDistribution.allocate(requests, 99))
        assertEquals(requests, LiveDistribution.allocate(requests, 100))
        val reversed = linkedMapOf(1 to 100, 0 to 100)
        assertEquals(mapOf(0 to 33, 1 to 32), LiveDistribution.allocate(reversed, 65))
    }

    @Test fun catchUpSettlesOnlyTheActualThreePromotedDays() {
        val opening = ExhibitionRun.open(projection, forecast)
        val state = Save(history = listOf(opening), gameDay = 100)
        val normallyCollected = (101..106).fold(opening) { film, day ->
            film.exhibition!!.collect(film, day, 81)
        }
        val promoted = requireNotNull(state.manageDistribution(0, DistributionAction.PROMOTE, 6)).history.single()
        val daily = (101..106).fold(promoted) { film, day -> film.exhibition!!.collect(film, day, 81) }
        val caughtUp = promoted.exhibition!!.collect(promoted, 106, 81)

        assertEquals(daily, caughtUp)
        assertTrue(caughtUp.gross > normallyCollected.gross)
        assertTrue(caughtUp.revenue > normallyCollected.revenue)
        val throughCampaign = promoted.exhibition.collect(promoted, 103, 81)
        val normalLateDays = (104..106).fold(throughCampaign) { film, day -> film.exhibition!!.collect(film, day, 81) }
        assertEquals(normalLateDays, caughtUp)
    }

    @Test fun screenRequestChangesWithoutAffectingPastReceipts() {
        val film = ExhibitionRun.open(projection, forecast)
        val state = Save(history = listOf(film), gameDay = 100)
        val reduced = requireNotNull(state.manageDistribution(0, DistributionAction.DROP_SCREENS, 0))
        assertEquals(state.career.cash, reduced.career.cash)
        assertEquals(film.gross, reduced.history.single().gross)
        assertEquals(mapOf(0 to 90), LiveDistribution.screensFor(reduced.history, 101, 100, 0))
    }
    @Test fun changingOwnedRequestsKeepsTodaysBookingAndChangesFutureAllocationOnly() {
        val ownedForecast = ReleaseForecast(100, emptyList(), emptyList(), 1.0, 100, .65, 2)
        val film = ExhibitionRun.open(projection, ownedForecast)
        val state = Save(history = listOf(film), gameDay = 100)
        val reduced = requireNotNull(state.manageDistribution(0, DistributionAction.DROP_STUDIO_SCREEN, 0))
        val revised = reduced.history.single()
        val distribution = requireNotNull(revised.exhibition?.distribution)
        assertEquals(1, distribution.requestedStudioScreens)
        assertEquals(2, distribution.studioScreensOn(100, 100))
        assertEquals(mapOf(0 to 1), LiveDistribution.screensFor(reduced.history, 101, 0, 2))
        assertEquals(mapOf(0 to 0), LiveDistribution.screensFor(reduced.history, 107, 0, 2))
        assertEquals(state.career.cash, reduced.career.cash)
        assertEquals(film.gross, revised.gross)
        assertEquals(film.revenue, revised.revenue)
        assertNull(reduced.copy(gameDay = 106).manageDistribution(0, DistributionAction.ADD_STUDIO_SCREEN, 0))

        val restored = requireNotNull(reduced.manageDistribution(0, DistributionAction.ADD_STUDIO_SCREEN, 0))
        assertEquals(mapOf(0 to 2), LiveDistribution.screensFor(restored.history, 101, 0, 2))
    }

}
