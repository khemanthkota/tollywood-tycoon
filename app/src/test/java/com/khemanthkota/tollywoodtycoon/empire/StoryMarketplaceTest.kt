package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryMarketplaceTest {
    @Test fun balancedCatalogRotatesOnTheCalendarAndIncludesEveryStory() {
        val first = StoryMarketplace.slate(0)
        val second = StoryMarketplace.slate(14)
        val third = StoryMarketplace.slate(28)
        assertEquals(30, StoryScript.entries.size)
        assertEquals(10, first.size)
        assertEquals(first, StoryMarketplace.slate(13))
        assertEquals(14, StoryMarketplace.nextRotation(13))
        assertEquals(28, StoryMarketplace.nextRotation(14))
        assertTrue(first.intersect(second.toSet()).isEmpty())
        assertTrue(second.intersect(third.toSet()).isEmpty())
        (listOf(first, second, third)).forEach { slice ->
            assertTrue(Genre.entries.all { genre -> slice.count { it.genre == genre } == 2 })
        }
        assertEquals(StoryScript.entries.toSet(), (first + second + third).toSet())
        assertEquals(first, StoryMarketplace.slate(42))
        assertEquals(StoryScript.LAST_CONVOY, StoryScript.fromSave("LAST_CONVOY"))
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
            catalog, Genre.ACTION, StoryProductionScope.STANDARD, "  squall  "
        ))
        assertTrue(StoryMarketplace.matching(catalog, Genre.ROMANCE, StoryProductionScope.AMBITIOUS, "").isEmpty())
        val lean = StoryMarketplace.matching(catalog, null, StoryProductionScope.LEAN, "")
        assertTrue(lean.all { it.scope == StoryProductionScope.LEAN })
        assertEquals(lean.sortedBy { it.fee }, lean)
    }

    @Test fun newStoryScopeChangesCrewQuotesAndNewStoriesUseSupportingRoles() {
        val plan = FilmPlan("Test", Genre.THRILLER, Talent.NEWCOMER, Director.DEBUT, 200)
        val lean = Production(plan, false, 1, script = StoryScript.LAST_RECEIPT)
        val ambitious = lean.copy(script = StoryScript.THIRTEENTH_CAMERA)
        assertTrue(CraftQuoteMarket.forProduction(0, ambitious).storyComplexity > CraftQuoteMarket.forProduction(0, lean).storyComplexity)
        assertTrue(supportingCharacter(SupportingRole.ANTAGONIST, plan.genre, ambitious.script) != null)
    }
}
