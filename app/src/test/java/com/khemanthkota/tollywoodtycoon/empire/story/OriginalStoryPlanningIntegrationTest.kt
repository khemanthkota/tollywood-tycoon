package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class OriginalStoryPlanningIntegrationTest {
    private val simplePremise = "Two siblings rebuild their family home."
    private val expensivePremise = "A superhero battles aliens in space while a crowd flees a stadium."
    private fun movie(text: String, pricing: Int = 1_000_000): Production {
        val brief = OriginalStoryPlanner.generate(text, Genre.DRAMA)
        val plan = FilmPlan("Original", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 2000,
            otherLead = Talent.ESTABLISHED, itemizedBudget = true, pricing = pricing).scoped(null, brief)
        return Production(plan, false, 17, originalPremise = text, originalBrief = brief)
    }

    @Test fun originalWorkloadChangesSupplierQuotesCrewAndCastWithoutRightsFee() {
        val small = movie(simplePremise)
        val large = movie(expensivePremise)
        val studio = newMarketStudio(42)
        val smallMarket = studio.resourceMarket(small)
        val largeMarket = studio.resourceMarket(large)
        assertTrue(large.duration(1) > small.duration(1))
        assertTrue(large.plan.coreOperationsCost > small.plan.coreOperationsCost)
        assertTrue(requireNotNull(large.plan.ensemble).fee > requireNotNull(small.plan.ensemble).fee)
        assertTrue(large.plan.minimumCost > small.plan.minimumCost)
        assertNotNull(smallMarket.packages)
        assertNotNull(largeMarket.packages)
        assertTrue(largeMarket.fee(FilmCraft.CINEMATOGRAPHY, CraftInvestment.FREELANCE) >
            smallMarket.fee(FilmCraft.CINEMATOGRAPHY, CraftInvestment.FREELANCE))
        assertTrue(FilmCraft.VISUAL_EFFECTS in smallMarket.exemptions)
        assertFalse(FilmCraft.VISUAL_EFFECTS in largeMarket.exemptions)
        assertEquals(0, studio.unattributedStoryRights(large.script))
        assertEquals("Opponent driving the action",
            supportingCharacter(SupportingRole.ANTAGONIST, large.plan.genre, null, large.originalBrief)?.description)
        assertNotNull(studio.resourceMarket(movie(expensivePremise, 0)).packages)
        assertTrue(requireNotNull(movie(expensivePremise, 0).plan.ensemble).fee > 0)
    }

    @Test fun currentBriefIsLockedAndLegacyProductionRemainsLegacy() {
        val studio = newMarketStudio(42).copy(requiresOwnedCrew = false, career = Career(cash = 10000, seed = 42))
        val movie = movie(simplePremise)
        val plan = movie.plan
        val brief = requireNotNull(movie.originalBrief)
        val day = studio.gameDay + brief.days.sum()
        assertNull(studio.greenlight(plan, null, expensivePremise, day, originalBrief = brief))
        assertNull(studio.greenlight(plan.copy(ensemble = null), null, simplePremise, day, originalBrief = brief))
        val approved = requireNotNull(studio.greenlight(plan, null, simplePremise, day, originalBrief = brief))
        assertEquals(brief, approved.pending?.originalBrief)
        assertEquals(studio.career.cash, approved.career.cash)
        assertEquals(studio.gameDay + requireNotNull(approved.pending).duration(0), approved.stageReadyDay)
        val legacy = movie.copy(originalBrief = null, plan = plan.copy(ensemble = null, operationsQuote = null))
        val parked = ProductionSlot("old", legacy, stage = 1)
        val state = approved.copy(slots = ProductionSlots(listOf(parked)))
        val decoded = CareerSaveCodec.decode(CareerSaveCodec.encode(state, CashJournal())).save
        assertEquals(approved.pending, decoded.pending)
        assertEquals(parked, decoded.slots.movies.single())
        assertNull(decoded.slots.movies.single().production.originalBrief)
        assertEquals(legacy.duration(1), decoded.slots.movies.single().production.duration(1))
    }
    @Test fun unlockedExtraGenresChangeRealQuotesAndAreValidatedAtGreenlight() {
        val plain = movie(simplePremise)
        val hybrid = requireNotNull(genrePlan(StoryGenre.DRAMA, listOf(StoryGenre.SCI_FI, StoryGenre.SPORTS), 5, ProductionScale.INDEPENDENT))
        val locked = genrePlan(StoryGenre.DRAMA, listOf(StoryGenre.SCI_FI, StoryGenre.SPORTS), 0, ProductionScale.INDEPENDENT)
        assertTrue(locked.originalStoryFeatures().isEmpty())
        val brief = OriginalStoryPlanner.generate(simplePremise, Genre.DRAMA, features = hybrid.originalStoryFeatures())
        val plan = plain.plan.copy(hybrid = hybrid, operationsQuote = null, ensemble = null).scoped(null, brief)
        val combined = plain.copy(plan = plan, originalBrief = brief)
        val studio = newMarketStudio(42).copy(requiresOwnedCrew = false, career = Career(cash = 10000, seed = 42))
        assertTrue(combined.duration(1) > plain.duration(1))
        assertTrue(plan.coreOperationsCost > plain.plan.coreOperationsCost)
        assertTrue(plan.minimumCost > plain.plan.minimumCost)
        assertFalse(FilmCraft.VISUAL_EFFECTS in studio.resourceMarket(combined).exemptions)
        assertNull(studio.greenlight(plan, null, simplePremise, studio.gameDay + brief.days.sum(),
            originalBrief = plain.originalBrief))
        assertEquals(brief, decodeOriginalBrief(encodeOriginalBrief(brief)))
    }
}
