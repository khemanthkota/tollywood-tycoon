package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedRosterTest {
    @Test fun originalRosterEntriesRetainTheirIdsAndCategories() {
        assertEquals(50, Talent.entries.take(100).count { it.role == LeadRole.ACTOR })
        assertEquals(50, Talent.entries.take(100).count { it.role == LeadRole.ACTRESS })
        assertEquals(50, Director.entries.take(50).count { it.debutYear == 0 })
        val names = Talent.entries.map { it.displayName } + Director.entries.map { it.displayName }
        assertEquals(names.size, names.toSet().size)
        assertTrue(Talent.entries.map { it.fee }.toSet().size > 50)
        assertTrue(Director.entries.map { it.skill }.toSet().size > 20)
        assertEquals(0, Talent.valueOf("NEWCOMER").ordinal)
        assertEquals(6, Talent.valueOf("KIRAN_TELAGAM").ordinal)
        assertEquals(2, Director.valueOf("PREMIUM").ordinal)
    }

    @Test fun realCastAndDirectorsUnlockAtTheirGatesAndCanProduceAFilm() {
        val roster = TalentRoster()
        val talent = Talent.AMAR_KORLAKUNTA
        val director = Director.KIRAN_SUDDALA
        val plan = FilmPlan("Gate test", Genre.ACTION, talent, director, 250)
        assertFalse(talent in roster.available(0))
        assertFalse(director in Director.available(0))
        assertTrue(runCatching { EmpireEngine.start(Career(), plan) }.isFailure)

        assertTrue(talent in roster.available(1))
        assertTrue(director in Director.available(1))
        val career = Career(completed = 1, seed = 42)
        val film = EmpireEngine.start(career, plan)
        assertEquals(talent, film.plan.cast)
        assertEquals(director, film.plan.director)
        assertEquals(250, EmpireEngine.finish(career, film).second.cost)
    }

    @Test fun expandedStoryFitUsesSpecialtiesWithoutChangingExistingCastFit() {
        val script = StoryScript.LAST_CONVOY
        assertEquals(CharacterSuitability.STRONG, script.suitability(Talent.STAR))
        assertEquals(CharacterSuitability.WORKABLE, script.suitability(Talent.NEWCOMER))
        assertEquals(CharacterSuitability.AGAINST_TYPE, script.suitability(Talent.ESTABLISHED))
        assertEquals(CharacterSuitability.STRONG, script.suitability(Talent.AMAR_KORLAKUNTA))
        assertEquals(CharacterSuitability.WORKABLE, script.suitability(Talent.SARATH_VELLANKI))
        assertEquals(CharacterSuitability.AGAINST_TYPE, script.suitability(Talent.TARUN_VUDATA))
    }

    @Test fun parkedProductionHoldsItsCastAndDirectorUntilProductionWraps() {
        val plan = FilmPlan("First film", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 200)
        val production = EmpireEngine.start(Career(), plan)
        val filming = ProductionSlot("first", production, stage = 1, stageReadyDay = 20)
        val parked = ProductionSlots(listOf(filming))
        assertEquals(filming, parked.bookedProduction(Talent.NEWCOMER))
        assertEquals(filming, parked.bookedProduction(Director.DEBUT))
        assertNull(parked.bookedProduction(Talent.STAR))
        assertNull(parked.bookedProduction(Director.PREMIUM))
        val wrapped = ProductionSlots(listOf(filming.copy(stage = 3)))
        assertNull(wrapped.bookedProduction(Talent.NEWCOMER))
        assertNull(wrapped.bookedProduction(Director.DEBUT))
    }
}
