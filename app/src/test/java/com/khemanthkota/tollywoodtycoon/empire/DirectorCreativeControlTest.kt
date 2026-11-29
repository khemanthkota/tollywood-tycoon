package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectorCreativeControlTest {
    @Test fun directorTermsChangeBudgetEligibilityAndFinishedQuality() {
        val career = Career(seed = 42)
        val shared = FilmPlan("Festival Road", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 115)
        val director = shared.copy(creativeControl = DirectorCreativeControl.DIRECTOR)
        val producer = shared.copy(creativeControl = DirectorCreativeControl.PRODUCER)

        assertEquals(115, shared.minimumCost)
        assertEquals(111, producer.minimumCost)
        assertEquals(119, director.minimumCost)
        assertTrue(runCatching { EmpireEngine.start(career, director) }.isFailure)

        fun release(plan: FilmPlan) = EmpireEngine.finish(career, EmpireEngine.start(career, plan)).second
        val baseline = release(shared)
        val lean = release(producer.copy(budget = 111))
        val directorCut = release(director.copy(budget = 119))
        assertEquals(baseline.quality - 5, lean.quality)
        assertEquals(baseline.quality + 3, directorCut.quality)
        assertEquals(111, lean.cost)
        assertEquals(119, directorCut.cost)
    }

    @Test fun directorTermsChangeTheCalendarAndDueDaysForPreproductionOnly() {
        val plan = FilmPlan("Festival Road", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
        val stage = 0
        val greenlightDay = 20
        DirectorCreativeControl.entries.forEach { control ->
            val production = Production(plan.copy(creativeControl = control), event = false, seed = 42)
            val days = ProductionEventSchedule.plannedStageDuration(stage, control)
            val target = EmpireEventFrequency.target(EventStage.PREPRODUCTION, plan.budget, production.seed)
            val deadline = greenlightDay + days
            val firstEventDay = deadline - days * target / (target + 1)
            assertEquals(15 + control.preproductionDaysAdjustment, days)
            assertEquals(45, ProductionEventSchedule.plannedStageDuration(1, control))
            assertEquals(20, ProductionEventSchedule.plannedStageDuration(2, control))
            assertNull(ProductionEventSchedule.due(stage, production, firstEventDay - 1, deadline))
            assertNotNull(ProductionEventSchedule.due(stage, production, firstEventDay, deadline))
        }
    }

    @Test fun greaterFreedomCanPraiseStrengthsOrExposeGenreMismatch() {
        val director = Director.DEBUT
        assertTrue(DirectorCreativeControl.DIRECTOR.qualityAdjustment(director, Genre.DRAMA) > 0)
        assertTrue(DirectorCreativeControl.DIRECTOR.qualityAdjustment(director, Genre.ACTION) < 0)
        assertTrue(DirectorCreativeControl.PRODUCER.qualityAdjustment(director, Genre.ACTION) > 0)
        assertTrue(DirectorCreativeControl.PRODUCER.qualityAdjustment(director, Genre.DRAMA) < 0)
    }

    @Test fun olderAndUnknownSettingsUseSharedApproval() {
        assertEquals(DirectorCreativeControl.SHARED, DirectorCreativeControl.fromSave(""))
        assertEquals(DirectorCreativeControl.SHARED, DirectorCreativeControl.fromSave("UNKNOWN"))
        DirectorCreativeControl.entries.forEach { control ->
            assertEquals(control, DirectorCreativeControl.fromSave(control.name))
        }
    }
}
