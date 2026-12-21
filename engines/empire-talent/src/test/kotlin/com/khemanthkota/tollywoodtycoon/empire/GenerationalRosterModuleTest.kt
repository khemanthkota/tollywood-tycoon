package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class GenerationalRosterModuleTest {
    private fun day(year: Int): Int = ChronoUnit.DAYS.between(LocalDate.of(2026, 1, 1),
        LocalDate.of(2026 + year, 1, 1)).toInt()

    @Test fun oneHundredTwentyYearsMaintainCastingAvailabilityAndOverlapGenerations() {
        for (seed in listOf(-20, 0, 149)) {
            val performersSeen = mutableSetOf<Talent>()
            val directorsSeen = mutableSetOf<Director>()
            var overlapping = false
            var seniorSeen = false
            var specialAppearanceSeen = false
            for (year in 0..120) {
                val roster = GenerationalRoster.onDay(day(year), seed)
                if (year == 0) {
                    assertEquals(30, roster.performers.count { it.role == LeadRole.ACTOR })
                    assertEquals(60, roster.performers.count { it.role == LeadRole.ACTRESS })
                    assertEquals(25, roster.directors.size)
                }
                assertEquals(roster.performers.size, roster.performers.toSet().size)
                assertEquals(roster.directors.size, roster.directors.toSet().size)
                assertTrue(roster.specialAppearances.none { it in roster.performers })
                assertTrue(roster.specialAppearances.all { careerStage(it, day(year), seed, 0) == TalentCareerStage.RETIRED })
                if (roster.specialAppearances.isNotEmpty()) specialAppearanceSeen = true
                if (roster.performers.any { careerStage(it, day(year), seed, 0) == TalentCareerStage.SENIOR }) seniorSeen = true
                if (roster.performers.map { it.debutYear }.distinct().size > 1 &&
                    roster.directors.map { it.debutYear }.distinct().size > 1) overlapping = true
                assertTrue(roster.performers.all { it.debutYear <= year })
                assertTrue(roster.directors.all { it.debutYear <= year })
                for (role in LeadRole.entries) {
                    assertTrue("Seed $seed year $year, $role", roster.performers.count {
                        it.role == role && it.requiredFilms == 0 && !it.requiresScouting
                    } >= if (role == LeadRole.ACTOR) 8 else 12)
                }
                assertTrue("Seed $seed, year $year, directors", roster.directors.count { it.requiredFilms == 0 } >= 6)
                if (year > 0) {
                    val yesterday = GenerationalRoster.onDay(day(year) - 1, seed)
                    val performers = roster.performers - yesterday.performers.toSet()
                    val directors = roster.directors - yesterday.directors.toSet()
                    assertEquals(Talent.entries.count { it.debutYear == year && !it.reserveRecruit }, performers.count { !it.reserveRecruit })
                    assertEquals(Director.entries.count { it.debutYear == year && !it.reserveRecruit }, directors.count { !it.reserveRecruit })
                    assertTrue(performers.none { it in performersSeen })
                    assertTrue(directors.none { it in directorsSeen })
                }
                performersSeen.addAll(roster.performers)
                directorsSeen.addAll(roster.directors)
            }
            assertTrue(overlapping)
            assertTrue(seniorSeen)
            assertTrue(specialAppearanceSeen)
        }
    }

    @Test fun newPerformersStartAtTheirDebutAgeAndOldCreditIdsRemainResolvable() {
        val actor = Talent.AKHIL_PONNURU
        assertTrue(actor !in GenerationalRoster.onDay(day(19), 4).performers)
        assertTrue(actor in GenerationalRoster.onDay(day(20), 4).performers)
        val ageAtDebut = actor.ageAt(day(20))
        assertTrue(ageAtDebut in 22..46)
        assertEquals(ageAtDebut + 1, actor.ageAt(day(21)))
        assertEquals(Talent.NEWCOMER, Talent.valueOf("NEWCOMER"))
        assertEquals(Director.DEBUT, Director.valueOf("DEBUT"))
    }
    @Test fun newEntrantsIncreaseTheMarketWithoutForcingRetirement() {
        val before = GenerationalRoster.onDay(day(10) - 1, 27)
        val after = GenerationalRoster.onDay(day(10), 27)
        assertTrue(after.performers.size > before.performers.size)
        assertTrue(after.performers.containsAll(before.performers))
        assertEquals(before.directors, after.directors)
    }

    @Test fun marketOverlayPreservesEveryoneInTheNativeRoster() {
        val native = GenerationalRoster.onDay(0, 17)
        assertEquals(native, generationalRoster(0, 17, false))
        val expanded = generationalRoster(0, 17, true)
        assertTrue(expanded.performers.containsAll(native.performers))
        assertTrue(expanded.directors.containsAll(native.directors))
        assertEquals(expanded.performers.size, expanded.performers.distinct().size)
        assertEquals(expanded.directors.size, expanded.directors.distinct().size)
        assertEquals(native.specialAppearances, expanded.specialAppearances)
    }
}
