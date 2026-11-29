package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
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

    @Test fun libraryRoundTripsAndMissingOrUnknownScriptsKeepOldSavesReadable() {
        val library = StoryLibrary(setOf(StoryScript.LAST_CONVOY, StoryScript.RETURN_TICKET))
        assertEquals(library, StoryLibraryPersistence.decode(StoryLibraryPersistence.encode(library)))
        assertEquals(StoryLibrary(), StoryLibraryPersistence.decode(null))
        assertEquals(
            StoryLibrary(setOf(StoryScript.RETURN_TICKET)),
            StoryLibraryPersistence.decode(JSONArray(listOf("RETIRED_SCRIPT", "RETURN_TICKET", "RETURN_TICKET"))),
        )
        assertNull(StoryScript.fromSave(""))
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
}
