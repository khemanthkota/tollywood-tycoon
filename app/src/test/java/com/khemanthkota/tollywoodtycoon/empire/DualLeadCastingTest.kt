package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DualLeadCastingTest {
    private val actor = Talent.NEWCOMER
    private val actress = Talent.SRAVYA_GUMMADI
    private val solo = FilmPlan("Harbor duet", Genre.ROMANCE, actor, Director.DEBUT, 150)

    @Test fun twoLeadsUseTheirOwnBudgetAndCarryActualCreditsIntoRelease() {
        val plan = solo.copy(
            otherLead = actress, otherLeadPremiumLakh = 7, chemistryTest = true,
            budget = solo.budget + actress.fee + 7 + CHEMISTRY_TEST_COST
        )
        assertEquals(actor.fee, plan.primaryLeadFee)
        assertEquals(actress.fee + 7, plan.otherLeadFee)
        assertEquals(solo.minimumCost + actress.fee + 7 + CHEMISTRY_TEST_COST, plan.minimumCost)
        assertEquals(solo.castAppeal + actress.appeal / 4, plan.castAppeal)

        val career = Career(seed = 42)
        val production = EmpireEngine.start(career, plan, script = StoryScript.RETURN_TICKET)
        val film = EmpireEngine.finish(career, production).second
        val soloFilm = EmpireEngine.finish(career, EmpireEngine.start(career, solo, script = StoryScript.RETURN_TICKET)).second
        assertEquals(plan.budget, film.cost)
        assertTrue(film.quality > soloFilm.quality)
        assertEquals(FilmCredits(actor, actress, Director.DEBUT, plan.primaryLeadFee, plan.otherLeadFee), film.credits)
        assertEquals(FilmCredits(actor, null, Director.DEBUT, solo.primaryLeadFee), soloFilm.credits)
    }

    @Test fun posterCreditsRetainStoryAndHybridTreatment() {
        val career = Career(seed = 42, completed = 3)
        val plan = solo.copy(hybrid = HybridFilm(StoryGenre.ROMANCE, StoryGenre.SCI_FI))
        val economy = AssetEconomy(emptyList(), mapOf("player" to career.cash))
        val production = EmpireEngine.start(career, plan, economy, script = StoryScript.RETURN_TICKET)
        val film = EmpireEngine.finish(career, production, Response.REPAIR.takeIf { production.event }).second
        assertEquals(StoryGenre.SCI_FI, film.posterGenre)
        assertEquals(StoryScript.RETURN_TICKET, film.posterStory)
        assertEquals(Talent.NEWCOMER, film.credits?.leadActor)
    }

    @Test fun eitherLeadCanCauseAConflictAndOnlyDifferentLeadRolesCanPair() {
        val plan = solo.copy(otherLead = actress)
        val occupied = ProductionSlot("duet", Production(plan, false, 42))
        assertEquals(occupied, ProductionSlots(listOf(occupied)).bookedProduction(actor))
        assertEquals(occupied, ProductionSlots(listOf(occupied)).bookedProduction(actress))
        assertTrue(runCatching { solo.copy(otherLead = Talent.VIHAN_RAYAPUDI) }.isFailure)
        val duplicate = SupportingRole.CO_LEAD
        assertTrue(runCatching {
            plan.copy(supportingCast = listOf(SupportingCastMember(duplicate, actress, duplicate.feeFor(actress.fee))))
        }.isFailure)
    }
}
