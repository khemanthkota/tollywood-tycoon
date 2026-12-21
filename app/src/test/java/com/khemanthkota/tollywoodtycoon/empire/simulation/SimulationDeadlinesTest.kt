package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class SimulationDeadlinesTest {
    @Test fun protectsLastActionableDayAtEverySelectedSpeed() {
        for (speed in simulationSpeeds) {
            assertEquals(speed, guardedSimulationSpeed(speed, DeadlineGuard.PAUSE, critical = false))
            assertEquals(0, guardedSimulationSpeed(speed, DeadlineGuard.PAUSE, critical = true))
            assertEquals(minOf(speed, 1), guardedSimulationSpeed(speed, DeadlineGuard.SLOW, critical = true))
            assertEquals(speed, guardedSimulationSpeed(speed, DeadlineGuard.MANUAL, critical = true))
        }
    }

    @Test fun urgencyEscalatesUntilTheExclusiveExpirationDay() {
        val deadline = SimulationDeadline("contract", "Talent agreement", 15, DeadlineDestination.CONTRACTS)
        assertNull(deadline.urgency(7))
        assertEquals(DeadlineUrgency.UPCOMING, deadline.urgency(8))
        assertEquals(deadline.token(8), deadline.token(11))
        assertEquals(DeadlineUrgency.APPROACHING, deadline.urgency(12))
        assertEquals(DeadlineUrgency.CRITICAL, deadline.urgency(14))
        assertNull(deadline.urgency(15))
        assertNotEquals(deadline.token(12), deadline.token(14))
    }

    @Test fun findsActiveAndParkedOffersButIgnoresSignedAndLegacyNegotiations() {
        val film = Production(FilmPlan("Active", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200), false, 42)
        val offer = RightsOffer("Platform", RightsCategory.OTT, 80, theatricalWindowDays = 14)
        val deal = RightsNegotiation(offer, expiresDay = 15)
        val parked = ProductionSlot("park", film.copy(plan = film.plan.copy(title = "Parked")), ottOffers = listOf(deal))
        val state = Save(gameDay = 14, pending = film, ottOffers = listOf(deal, RightsNegotiation(offer)),
            slots = ProductionSlots(listOf(parked)))
        val notices = state.simulationDeadlines()
        assertEquals(2, notices.size)
        assertEquals(setOf(null, "park"), notices.map { it.slotId }.toSet())
        assertEquals(listOf("park"), state.copy(ottDeal = offer).simulationDeadlines().map { it.slotId })
        assertTrue(state.copy(gameDay = 15).simulationDeadlines().isEmpty())
        assertTrue(RightsNegotiation(offer).isOpenOn(1000))
        assertFalse(deal.isOpenOn(15))
        assertEquals(15, deal.counter(90, 50).expiresDay)
    }

    @Test fun libraryWindowRejectsActionsAfterTheFinalDayAndTracksOfferRounds() {
        val film = FilmResult("Library release", 75, 150, 0, 80, 60, 0, actualReleaseDay = 10, ottSold = false)
        assertNull(PostReleaseStreaming.openRound(film, 16))
        assertEquals(0, PostReleaseStreaming.openRound(film, 17))
        assertEquals(1, PostReleaseStreaming.openRound(film, 31))
        assertEquals(5, PostReleaseStreaming.openRound(film, 100))
        assertNull(PostReleaseStreaming.openRound(film, 101))
        assertNull(PostReleaseStreaming.openRound(film.copy(ottSold = true), 100))
    }
}
