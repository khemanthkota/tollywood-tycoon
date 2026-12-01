package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class GenerationalRosterTest {
    private fun day(year: Int): Int = ChronoUnit.DAYS.between(LocalDate.of(2026, 1, 1),
        LocalDate.of(2026 + year, 1, 1)).toInt()

    @Test fun oneHundredTwentyYearsMaintainPoolSizeAndIntroduceOnePersonAtATime() {
        for (seed in listOf(-20, 0, 149)) {
            val performersSeen = mutableSetOf<Talent>()
            val directorsSeen = mutableSetOf<Director>()
            for (year in 0..120) {
                val roster = GenerationalRoster.onDay(day(year), seed)
                assertEquals(30, roster.performers.count { it.role == LeadRole.ACTOR })
                assertEquals(60, roster.performers.count { it.role == LeadRole.ACTRESS })
                assertEquals(25, roster.directors.size)
                assertEquals(90, roster.performers.toSet().size)
                assertEquals(25, roster.directors.toSet().size)
                assertTrue(roster.performers.all { it.debutYear <= year })
                assertTrue(roster.directors.all { it.debutYear <= year })
                for (role in LeadRole.entries) {
                    assertTrue(roster.performers.any { it.role == role && it.requiredFilms == 0 && !it.requiresScouting })
                }
                assertTrue(roster.directors.any { it.requiredFilms == 0 })
                if (year > 0) {
                    val yesterday = GenerationalRoster.onDay(day(year) - 1, seed)
                    val performers = roster.performers - yesterday.performers.toSet()
                    val directors = roster.directors - yesterday.directors.toSet()
                    assertEquals(Talent.entries.count { it.debutYear == year }, performers.size)
                    assertEquals(Director.entries.count { it.debutYear == year }, directors.size)
                    assertTrue(performers.none { it in performersSeen })
                    assertTrue(directors.none { it in directorsSeen })
                }
                performersSeen.addAll(roster.performers)
                directorsSeen.addAll(roster.directors)
            }
        }
    }

    @Test fun newPerformersStartAtTheirDebutAgeAndOldCreditIdsRemainResolvable() {
        val actor = Talent.AKHIL_PONNURU
        assertTrue(actor !in GenerationalRoster.onDay(day(19), 4).performers)
        assertTrue(actor in GenerationalRoster.onDay(day(20), 4).performers)
        val ageAtDebut = actor.profile().ageAt(day(20))
        assertTrue(ageAtDebut in 22..34)
        assertEquals(ageAtDebut + 1, actor.profile().ageAt(day(21)))
        assertEquals(Talent.NEWCOMER, Talent.valueOf("NEWCOMER"))
        assertEquals(Director.DEBUT, Director.valueOf("DEBUT"))
    }
}
