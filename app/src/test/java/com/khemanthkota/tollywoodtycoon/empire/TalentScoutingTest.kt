package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TalentScoutingTest {
    @Test fun scoutingUnlocksTheOfferedActorWithoutRemovingExistingCast() {
        val roster = TalentRoster()
        val candidate = checkNotNull(roster.prospect(seed = 42, day = 0))
        assertEquals(candidate, roster.prospect(seed = 42, day = 27))
        assertEquals(listOf(Talent.NEWCOMER, Talent.ESTABLISHED, Talent.STAR), roster.available(0).take(3))
        assertFalse(candidate in roster.available(0))

        val updated = checkNotNull(roster.discover(candidate, seed = 42, day = 0, availableCash = 12))
        assertTrue(candidate in updated.available(0))
        assertTrue(updated.available(0).containsAll(roster.available(0)))
        assertEquals(28, updated.nextScoutingDay)

        val plan = FilmPlan("Scouted lead", Genre.ACTION, candidate, Director.DEBUT, 200)
        assertEquals(candidate, EmpireEngine.start(Career(), plan).plan.cast)
    }

    @Test fun rejectedAndRepeatedActionsCannotUnlockAnActor() {
        val roster = TalentRoster()
        val candidate = checkNotNull(roster.prospect(seed = 42, day = 0))
        val other = Talent.entries.first { it.requiresScouting && it != candidate }
        assertNull(roster.discover(candidate, seed = 42, day = 0, availableCash = 11))
        assertNull(roster.discover(other, seed = 42, day = 0, availableCash = 100))

        val updated = checkNotNull(roster.discover(candidate, seed = 42, day = 0, availableCash = 12))
        val next = checkNotNull(updated.prospect(seed = 42, day = 27))
        assertNull(updated.discover(next, seed = 42, day = 27, availableCash = 100))
        assertNull(updated.discover(candidate, seed = 42, day = 28, availableCash = 100))
        assertNotNull(updated.discover(checkNotNull(updated.prospect(42, 28)), 42, 28, 100))
    }

    @Test fun slateExhaustsAfterEveryProspectIsScouted() {
        var roster = TalentRoster()
        val prospectCount = GenerationalRoster.onDay(0, seed = 7).performers.count { it.requiresScouting }
        repeat(prospectCount) { session ->
            val day = session * TalentRoster.SCOUT_INTERVAL
            val prospect = checkNotNull(roster.prospect(seed = 7, day, completedFilms = 16))
            roster = checkNotNull(roster.discover(prospect, seed = 7, day, availableCash = 12, completedFilms = 16))
        }
        assertEquals(prospectCount, roster.discovered.size)
        assertNull(roster.prospect(seed = 7, day = 150, completedFilms = 16))
    }
}
