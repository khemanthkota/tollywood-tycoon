package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryMarketplaceTest {
    @Test fun balancedCatalogRotatesOnTheCalendarAndIncludesEveryStory() {
        val rotations = (0 until 100).map { StoryMarketplace.slate(it * StoryMarketplace.ROTATION_DAYS) }
        val first = rotations.first()
        assertEquals(1500, StoryScript.entries.size)
        assertEquals(60, first.size)
        assertEquals(first.take(30), StoryMarketplace.slate(700).take(30))
        assertEquals(first, StoryMarketplace.slate(13))
        assertEquals(14, StoryMarketplace.nextRotation(13))
        assertEquals(28, StoryMarketplace.nextRotation(14))
        assertEquals(1500, rotations.flatten().distinct().size)
        rotations.forEach { slice ->
            assertTrue(Genre.entries.all { genre -> slice.count { it.genre == genre } == 12 })
        }
        assertEquals(StoryScript.entries.toSet(), rotations.flatten().toSet())
        rotations.zipWithNext().forEach { (earlier, later) ->
            Genre.entries.forEach { genre ->
                assertEquals(4, (later - earlier.toSet()).count { it.genre == genre })
            }
        }
        assertEquals(first, StoryMarketplace.slate(1400))
        assertTrue(Genre.entries.all { genre -> StoryScript.entries.count { it.genre == genre } == 300 })
        val expansion = StoryScript.entries.slice(50 until 100)
        assertEquals(50, expansion.map { it.premise }.distinct().size)
        assertEquals(15, expansion.map { it.writer }.distinct().size)
        assertTrue(expansion.all { !it.coLead.isNullOrBlank() })
        val additional = StoryScript.entries.drop(100)
        assertEquals(StoryScript.entries.size - 100, additional.map { it.premise }.distinct().size)
        assertTrue(additional.all { !it.coLead.isNullOrBlank() && it.writer != "Mitra Story Collective" })
        assertEquals(StoryScript.entries.size, StoryScript.entries.map { it.title }.distinct().size)
        assertEquals(StoryScript.entries.size, StoryScript.entries.map { it.premise }.distinct().size)
        assertEquals(StoryScript.LAST_CONVOY, StoryScript.fromSave("LAST_CONVOY"))
    }

    @Test fun catalogueShowsTheNextRealOfferForAnyStory() {
        val day = 17
        StoryScript.entries.forEach { story ->
            val next = requireNotNull(StoryMarketplace.nextOfferDay(story, day))
            assertTrue(next >= day)
            assertTrue(story in StoryMarketplace.slate(next))
            if (next > day) {
                assertEquals(0, next % StoryMarketplace.ROTATION_DAYS)
                assertFalse(story in StoryMarketplace.slate(next - 1))
            }
        }
    }

    @Test fun onlyTheCurrentRotationCanBePurchasedAndOldRightsRemainUsable() {
        val story = StoryScript.NIGHT_FERRY
        val starting = Save(career = Career(cash = 100), gameDay = 0)
        assertNull(starting.copy(gameDay = 14).acquireStory(story, 100))
        val acquired = requireNotNull(starting.acquireStory(story, 100))
        assertEquals(100 - story.fee, acquired.career.cash)
        assertEquals(-story.fee.toLong(), acquired.accounts.taxableProfit)
        val later = acquired.copy(gameDay = 14)
        assertTrue(story in later.storyLibrary.owned)
        assertFalse(story in StoryMarketplace.slate(later.gameDay))
        assertNull(later.acquireStory(story, 100))
        assertNull(starting.acquireStory(story, story.fee.toLong() - 1))
    }

    @Test fun catalogueFiltersByGenreScopeAndSearchText() {
        val catalog = StoryScript.entries
        assertEquals(listOf(StoryScript.NIGHT_FERRY), StoryMarketplace.matching(
            catalog, Genre.ACTION, StoryProductionScope.STANDARD, "  decommissioned bridge  "
        ))
        val ambitious = StoryMarketplace.matching(catalog, Genre.ROMANCE, StoryProductionScope.AMBITIOUS, "")
        assertTrue(ambitious.isNotEmpty())
        assertTrue(ambitious.all { it.detail != null && it.genre == Genre.ROMANCE && it.scope == StoryProductionScope.AMBITIOUS })
        val lean = StoryMarketplace.matching(catalog, null, StoryProductionScope.LEAN, "")
        assertTrue(lean.all { it.scope == StoryProductionScope.LEAN })
        assertEquals(lean.sortedBy { it.fee }, lean)
        val byTitle = StoryMarketplace.matching(catalog, Genre.DRAMA, null, "", StoryMarketOrder.TITLE)
        assertEquals(byTitle.sortedBy { it.title }, byTitle)
        val byWriter = StoryMarketplace.matching(catalog, Genre.DRAMA, null, "", StoryMarketOrder.WRITER)
        assertEquals(byWriter.sortedWith(compareBy<StoryScript> { it.writer }.thenBy { it.title }), byWriter)
        assertEquals(listOf(StoryScript.TIDE_WALL), StoryMarketplace.matching(
            catalog, Genre.ACTION, null, "hospital engineer"
        ))
    }

    @Test fun newStoryScopeChangesCrewQuotesAndNewStoriesUseSupportingRoles() {
        val plan = FilmPlan("Test", Genre.THRILLER, Talent.NEWCOMER, Director.DEBUT, 200)
        val lean = Production(plan, false, 1, script = StoryScript.LAST_RECEIPT)
        val ambitious = lean.copy(script = StoryScript.THIRTEENTH_CAMERA)
        assertTrue(CraftQuoteMarket.forProduction(0, ambitious).storyComplexity > CraftQuoteMarket.forProduction(0, lean).storyComplexity)
        assertTrue(supportingCharacter(SupportingRole.ANTAGONIST, plan.genre, ambitious.script) != null)
    }
    @Test fun rightsReserveForTheCurrentAdaptationAndRemainAvailableAfterRelease() {
        val story = StoryScript.RIVER_HOUSE
        val firstPlan = FilmPlan("First adaptation", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 220)
        val parked = ProductionSlot("first", Production(firstPlan, false, 42, script = story), stage = 1)
        val plan = FilmPlan("Second adaptation", Genre.DRAMA, Talent.VIHAN_RAYAPUDI, Director.SUMAN_PATURI,
            250, otherLead = Talent.KAVYA_PEDDANA)
        val save = Save(career = Career(seed = 42, cash = 700), storyLibrary = StoryLibrary(setOf(story)),
            slots = ProductionSlots(listOf(parked)))
        assertEquals(firstPlan.title, save.activeAdaptation(story))
        assertNull(save.greenlight(plan, story, null, 80))

        val film = FilmResult(firstPlan.title, 70, 150, 80, 170, 220, 0, posterStory = story)
        val afterRelease = save.copy(slots = ProductionSlots(), history = listOf(film))
        assertEquals(mapOf(story to 1), afterRelease.adaptationCounts())
        assertNull(afterRelease.activeAdaptation(story))
        assertEquals(story, afterRelease.greenlight(plan, story, null, 80)?.pending?.script)
    }

    @Test fun customCoLeadReadsDirectlyFromTheAuthoredPitch() {
        val scripted = requireNotNull(supportingCharacter(SupportingRole.CO_LEAD, Genre.ACTION, StoryScript.TIDE_WALL))
        assertEquals("A hospital engineer rerouting water from the basement", scripted.description)
    }

}
