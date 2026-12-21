package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class GenreBlendsModuleTest {
    @Test fun genreChoicesUnlockAndKeepAtMostTwoDistinctAdditions() {
        val choices = listOf(StoryGenre.SCI_FI, StoryGenre.SPORTS, StoryGenre.COMEDY, StoryGenre.SPORTS, StoryGenre.COLLEGE)
        assertNull(genrePlan(StoryGenre.COMEDY, choices, 0, ProductionScale.INDEPENDENT))
        assertEquals(listOf(StoryGenre.COMEDY, StoryGenre.SPORTS, StoryGenre.COLLEGE),
            genrePlan(StoryGenre.COMEDY, choices, 1, ProductionScale.INDEPENDENT)?.genres)
        assertEquals(listOf(StoryGenre.COMEDY, StoryGenre.SCI_FI, StoryGenre.SPORTS),
            genrePlan(StoryGenre.COMEDY, choices, 5, ProductionScale.INDEPENDENT)?.genres)
    }

    @Test fun audienceAdjustmentIsBoundedAndVariesWithGenreTrends() {
        val genre = StoryGenre.COMEDY
        assertEquals(1.0, HybridFilm(genre).audienceAdjustment(0), .0001)
        val blend = HybridFilm(genre, StoryGenre.SPORTS, StoryGenre.HORROR)
        val estimates = (0..365 step 7).map(blend::audienceAdjustment)
        assertTrue(estimates.all { it in .90..1.10 })
        assertTrue(estimates.distinct().size > 1)
    }
}
