package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmpireStudioDialogueTest {
    private val movie = Production(
        FilmPlan("Monsoon Run", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 350),
        event = false,
        seed = 42,
        script = StoryScript.LAST_CONVOY,
    )

    @Test fun crewAdviceUsesRelevantDepartmentAndActualStory() {
        val market = CraftQuoteMarket(0, ProductionScale.INDEPENDENT, genreNeeds = setOf(FilmCraft.CINEMATOGRAPHY))
        val note = movie.crewDialogue(listOf(FilmCraft.CINEMATOGRAPHY), market, CraftInvestment.FREELANCE)
        assertEquals("Camera department", note.speaker)
        assertEquals("${Director.DEBUT.displayName} · Director",
            movie.crewDialogue(listOf(FilmCraft.DIRECTION), market, null).speaker)
        assertTrue(note.line.contains(StoryScript.LAST_CONVOY.title))
        assertTrue(note.line.contains("freelance"))
        assertFalse(movie.crewDialogue(listOf(FilmCraft.CINEMATOGRAPHY), market, null).line.contains("freelance"))
    }

    @Test fun crewReactionRequiresAChangeAndReportsTheQuoteDelta() {
        val role = FilmCraft.CINEMATOGRAPHY
        val before = CraftSourcingPlan(mapOf(role to CraftInvestment.OUTSOURCED), mapOf(role to 14))
        val after = CraftSourcingPlan(mapOf(role to CraftInvestment.FREELANCE), mapOf(role to 6))
        assertNull(movie.crewReaction(before, before.copy()))
        assertEquals(listOf(role), after.changedJobsSince(before))
        assertTrue(movie.crewReaction(before, after)?.line.orEmpty().contains("down by 8K CC"))
    }

    @Test fun eventBeatsUseRelevantCharactersAndReactionsReadTheStoredDecision() {
        assertNull(movie.eventReaction(EconomicDifficulty.ACCESSIBLE))
        assertTrue(EmpireEventCatalog.all.all { event ->
            movie.eventDialogue(event).let { it.speaker.isNotBlank() && it.line.isNotBlank() }
        })
        val camera = requireNotNull(EmpireEventCatalog.find("shoot_1"))
        assertEquals("Camera department", movie.eventDialogue(camera).speaker)
        val performer = requireNotNull(EmpireEventCatalog.find("shoot_17"))
        assertTrue(movie.eventDialogue(performer).speaker.contains(Talent.NEWCOMER.displayName))

        val choices = EventLedger().queue(camera).resolve(camera, "adapt", 18, availableCash = 100)
        val updated = movie.copy(eventLedger = choices)
        val easy = requireNotNull(updated.eventReaction(EconomicDifficulty.ACCESSIBLE))
        assertEquals(camera.choices.single { it.id == "adapt" }.label, easy.decision)
        assertEquals(listOf("3K CC committed", "2 days added", "Quality +1"), easy.effects)
        assertEquals(listOf("3K CC committed", "2 days added"), updated.eventReaction(EconomicDifficulty.EXPERT)?.effects)
    }
}
