package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class OriginalStoryPlannerTest {
    @Test fun premiseAndScopeDriveActualWorkloadInsteadOfRandomness() {
        val simple = OriginalStoryPlanner.generate("Two siblings rebuild their family home.", Genre.DRAMA)
        val large = OriginalStoryPlanner.generate("A superhero battles aliens in space while a crowd flees a stadium.", Genre.DRAMA)
        assertEquals(StoryProductionScope.LEAN, simple.scope)
        assertEquals(StoryProductionScope.AMBITIOUS, large.scope)
        assertTrue(large.days[1] > simple.days[1])
        assertTrue(large.locations > simple.locations)
        assertTrue(large.background > simple.background)
        assertTrue(large.roles.size > simple.roles.size)
        assertTrue(large.work[7] > simple.work[7])
        assertTrue(FilmCraft.VISUAL_EFFECTS in large.needs)
        assertTrue(FilmCraft.STUNTS in large.needs)
        assertFalse(FilmCraft.VISUAL_EFFECTS in simple.needs)
        assertEquals(large, OriginalStoryPlanner.generate("A superhero battles aliens in space while a crowd flees a stadium.", Genre.DRAMA))
        val lean = OriginalStoryPlanner.generate("A superhero battles aliens in space while a crowd flees a stadium.", Genre.DRAMA, StoryProductionScope.LEAN)
        assertTrue(lean.days[1] < large.days[1])
        assertTrue(FilmCraft.VISUAL_EFFECTS in lean.needs)
        assertTrue(FilmCraft.WRITING in lean.needs)
    }
    @Test fun locationAndMusicSignalsDriveRequirements() {
        val brief = OriginalStoryPlanner.generate("A singer rehearses for a wedding concert and travels by train.", Genre.ROMANCE)
        assertTrue(FilmCraft.SINGING in brief.needs)
        assertTrue(FilmCraft.CHOREOGRAPHY in brief.needs)
        assertTrue(FilmCraft.TRANSPORTATION in brief.needs)
        assertTrue(brief.background > 10)
        assertTrue(brief.signals.contains("Music and performance"))
    }
    @Test fun allGenresAndScopesKeepWorkloadBoundedAndBlendNeedsMonotonic() {
        val text = "Two friends reunite at home."
        val scopes = StoryProductionScope.entries.sortedBy { it.quoteWeight }
        for (genre in Genre.entries) {
            val base = scopes.map { OriginalStoryPlanner.generate(text, genre, it) }
            val blend = scopes.map { OriginalStoryPlanner.generate(text, genre, it, OriginalStoryFeature.entries.toSet()) }
            for ((plain, expanded) in base.zip(blend)) {
                assertTrue(expanded.needs.containsAll(plain.needs))
                assertTrue(expanded.work[3] > plain.work[3])
                assertTrue(expanded.work[6] > plain.work[6])
                assertTrue(expanded.days.sum() > plain.days.sum())
                assertTrue(FilmCraft.VISUAL_EFFECTS in expanded.needs)
                assertTrue(FilmCraft.TRANSPORTATION in expanded.needs)
            }
            for ((leaner, larger) in blend.zipWithNext()) {
                assertTrue(larger.days.sum() > leaner.days.sum())
                assertTrue(larger.work[7] > leaner.work[7])
                assertTrue(larger.background > leaner.background)
                assertEquals(leaner.needs, larger.needs)
            }
        }
        assertTrue(OriginalStoryPlanner.generate(text, Genre.ACTION).work[2] > 0)
        assertTrue(OriginalStoryPlanner.generate(text, Genre.ROMANCE).work[5] > 0)
    }
}
