package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrityProfilesTest {
    @Test fun availabilityUsesTheActualRosterAndCurrentBookings() {
        val original = Save(career = Career(seed = 42))
        val market = original.generationalRoster()
        val actor = Talent.NEWCOMER
        val director = Director.DEBUT
        val profile = actor.profile()
        assertEquals("Available to book", original.celebrityAvailability(profile, market))

        val plan = FilmPlan("Booked Project", Genre.DRAMA, actor, director, 150)
        val production = Production(plan, false, 42)
        val active = original.copy(pending = production, stage = 1)
        assertEquals("Booked for Booked Project", active.celebrityAvailability(profile, market))
        assertEquals("Booked for Booked Project", active.celebrityAvailability(director.profile(), market))
        assertEquals("Available to book", active.copy(stage = 3).celebrityAvailability(profile, market))

        val parked = original.copy(slots = ProductionSlots(listOf(ProductionSlot("parked", production, stage = 1))))
        assertEquals("Booked for Booked Project", parked.celebrityAvailability(director.profile(), market))
        val locked = market.performers.first { it.requiredFilms > 0 }
        assertEquals("Available after ${locked.requiredFilms} released films", original.celebrityAvailability(locked.profile(), market))
        val future = Talent.entries.first { it.debutYear > 0 }
        assertEquals("Debuts in ${2026 + future.debutYear}", original.celebrityAvailability(future.profile(), market))
    }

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
