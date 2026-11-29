package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrityProfilesTest {
    @Test fun individualNamesChangeNeitherLegacyEconomicsNorScoutingRequirements() {
        val lead = Talent.valueOf("NEWCOMER")
        val director = Director.valueOf("DEBUT")
        val plan = FilmPlan("Test film", Genre.DRAMA, lead, director, 150)
        assertEquals(Talent.NEWCOMER, lead.profile().talent)
        assertEquals(115, plan.minimumCost)
        assertEquals(72, lead.profile().skill)
        assertEquals(30, lead.profile().appeal)
        assertEquals(20, director.profile().fee)
        assertEquals(68, director.profile().skill)
        assertEquals(listOf(Talent.NEWCOMER, Talent.ESTABLISHED, Talent.STAR), TalentRoster().available(0).take(3))

        val profiles = Talent.entries.map(Talent::profile) + Director.entries.map(Director::profile)
        assertEquals(profiles.size, profiles.map { it.name }.toSet().size)
        assertTrue(profiles.all { ' ' in it.name && it.biography.isNotBlank() })
    }
}
