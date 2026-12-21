package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class StoryMarketModuleTest {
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


}
