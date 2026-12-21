package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionGreenlightTest {
    @Test fun approvalPreservesParkedFilmsAndRejectsConflictsAndMissingRights() {
        val parkedPlan = FilmPlan("On set", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
        val parked = ProductionSlot("parked", Production(parkedPlan, false, 42), stage = 1, stageReadyDay = 30)
        val current = Save(career = Career(seed = 42, cash = 600), slots = ProductionSlots(listOf(parked)))
        val plan = FilmPlan("Second film", Genre.DRAMA, Talent.VIHAN_RAYAPUDI, Director.SUMAN_PATURI,
            250, otherLead = Talent.KAVYA_PEDDANA)
        val premise = "A stage manager protects the crew."
        assertNull(current.greenlight(plan.copy(cast = Talent.NEWCOMER), null, premise, 80))
        assertNull(current.greenlight(plan.copy(director = Director.DEBUT), null, premise, 80))
        assertNull(current.greenlight(plan.copy(budget = 401), null, premise, 80))
        assertNull(current.greenlight(plan, null, null, 80))
        assertNull(current.greenlight(plan, StoryScript.RIVER_HOUSE, null, 80))

        val updated = requireNotNull(current.greenlight(plan, null, premise, 80))
        assertEquals(plan, updated.pending?.plan)
        assertEquals(premise, updated.pending?.originalPremise)
        assertEquals(current.career.cash, updated.career.cash)
        assertEquals(parked, updated.slots.movies.single())
        assertNull(updated.greenlight(plan, null, premise, 80))
    }
}
