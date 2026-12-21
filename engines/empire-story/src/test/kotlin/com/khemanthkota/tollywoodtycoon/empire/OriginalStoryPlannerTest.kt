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
}
