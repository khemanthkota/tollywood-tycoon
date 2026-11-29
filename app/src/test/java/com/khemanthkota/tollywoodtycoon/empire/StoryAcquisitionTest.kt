package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryAcquisitionTest {
    @Test fun purchaseIsAtomicAndCannotSpendReservedFundsOrChargeTwice() {
        val script = StoryScript.LAST_CONVOY
        val initial = Save(career = Career(cash = 200))
        assertNull(initial.acquireStory(script, script.fee.toLong() - 1))

        val acquired = checkNotNull(initial.acquireStory(script, script.fee.toLong()))
        assertEquals(setOf(script), acquired.storyLibrary.owned)
        assertEquals(168, acquired.career.cash)
        assertEquals(-32L, acquired.accounts.taxableProfit)
        assertNull(acquired.acquireStory(script, acquired.career.cash.toLong()))
        assertNull(initial.copy(career = Career(cash = 20)).acquireStory(script, 1000L))
    }

    @Test fun roleSuitabilityAffectsReleasedFilmWithoutChargingRightsAgain() {
        val career = Career(seed = 42)
        val script = StoryScript.THIRD_FLOOR
        fun changeFor(talent: Talent): Int {
            val plan = FilmPlan(script.title, script.genre, talent, Director.DEBUT, 480)
            val original = EmpireEngine.start(career, plan)
            val adaptation = EmpireEngine.start(career, plan, script = script)
            assertEquals(script, adaptation.script)
            val originalFilm = EmpireEngine.finish(career, original).second
            val adaptedFilm = EmpireEngine.finish(career, adaptation).second
            assertEquals(originalFilm.cost, adaptedFilm.cost)
            return adaptedFilm.quality - originalFilm.quality
        }
        assertEquals(CharacterSuitability.STRONG, script.suitability(Talent.ESTABLISHED))
        assertEquals(CharacterSuitability.AGAINST_TYPE, script.suitability(Talent.STAR))
        assertTrue(changeFor(Talent.ESTABLISHED) > 0)
        assertTrue(changeFor(Talent.STAR) < 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun scriptCannotBeGreenlitInAnUnrelatedGenre() {
        val plan = FilmPlan("Wrong genre", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
        EmpireEngine.start(Career(), plan, script = StoryScript.LAST_CONVOY)
    }

    @Test fun originalPremiseRemainsOnTheGreenlitProduction() {
        val plan = FilmPlan("New script", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 200)
        val premise = "A retired mechanic rescues a crew during a blackout."
        assertEquals(premise, EmpireEngine.start(Career(), plan, originalPremise = premise).originalPremise)
        assertTrue(runCatching { EmpireEngine.start(Career(), plan, originalPremise = " ") }.isFailure)
        assertTrue(runCatching {
            EmpireEngine.start(Career(), plan, script = StoryScript.LAST_CONVOY, originalPremise = premise)
        }.isFailure)
    }
}
