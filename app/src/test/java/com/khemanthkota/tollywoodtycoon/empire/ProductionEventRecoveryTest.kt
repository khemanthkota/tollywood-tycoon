package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionEventRecoveryTest {
    private val event = ProductionEvent("test-incident", EventStage.PREPRODUCTION, "Incident",
        listOf(EventChoice("adapt", "Adapt", 5, 1, 0)))

    @Test fun pendingIncidentPreventsSchedulingAnotherEvent() {
        val movie = Production(FilmPlan("Regression", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 150), false, 42)
            .copy(eventLedger = EventLedger().queue(event))
        for (stage in 0..3) {
            assertNull(ProductionEventSchedule.due(stage, movie, 100, 100, 100))
        }
        assertEquals(event.id, movie.eventLedger.pendingId)
    }

    @Test fun insufficientFundsCannotChangeLedger() {
        val ledger = EventLedger().queue(event)
        try {
            ledger.resolve(event, "adapt", 1, 4)
            fail("Unaffordable decision accepted")
        } catch (_: IllegalArgumentException) {
            assertEquals(event.id, ledger.pendingId)
            assertTrue(ledger.decisions.isEmpty())
        }
    }

    @Test fun decisionCannotBeChargedTwice() {
        val resolved = EventLedger().queue(event).resolve(event, "adapt", 1, 5)
        try {
            resolved.resolve(event, "adapt", 1, 5)
            fail("Duplicate decision accepted")
        } catch (_: IllegalArgumentException) {
            assertEquals(5, resolved.totalCost)
            assertEquals(1, resolved.decisions.size)
        }
    }
}
