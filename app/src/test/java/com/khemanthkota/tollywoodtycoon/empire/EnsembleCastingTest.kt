package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnsembleCastingTest {
    private val plan = FilmPlan("Convoy", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 150)
    private val actor = Talent.VIHAN_RAYAPUDI
    private val role = SupportingRole.SUPPORTING
    private val member = SupportingCastMember(role, actor, role.feeFor(actor.fee))

    @Test fun storyRolesFavorDifferentSpecialties() {
        val action = supportingCharacter(role, Genre.ACTION, StoryScript.LAST_CONVOY)
        val drama = supportingCharacter(SupportingRole.CO_LEAD, Genre.ACTION, StoryScript.LAST_CONVOY)
        assertEquals(CharacterSuitability.STRONG, action.suitability(actor))
        assertEquals(CharacterSuitability.WORKABLE, drama.suitability(actor))
        assertEquals(CharacterSuitability.AGAINST_TYPE, action.suitability(Talent.NAVEEN_CHERUVU))
        assertTrue(action.description != drama.description)
    }

    @Test fun feesAreCommittedAndQualityAndAppealUseTheSupportingRole() {
        val career = Career(seed = 42)
        val enhanced = plan.copy(budget = plan.budget + member.feeLakh, supportingCast = listOf(member))
        assertEquals(plan.minimumCost + member.feeLakh, enhanced.minimumCost)
        assertEquals(plan.castAppeal + role.audienceAppeal(actor), enhanced.castAppeal)

        fun release(film: FilmPlan) = EmpireEngine.finish(career, EmpireEngine.start(career, film, script = StoryScript.LAST_CONVOY)).second
        val soloFilm = release(plan)
        val ensembleFilm = release(enhanced)
        assertEquals(soloFilm.cost + member.feeLakh, ensembleFilm.cost)
        assertEquals(soloFilm.quality + 3, ensembleFilm.quality)
        assertTrue(ensembleFilm.gross > soloFilm.gross)
        assertEquals(listOf(member), ensembleFilm.supportingCast)
    }

    @Test fun competingBidsAreAppliedAtTheSupportingRoleRate() {
        val rival = RivalStudio("Test rival", 10_000, Genre.ACTION, 100)
        val career = Career(seed = 42, rivals = listOf(rival))
        val bid = StudioEvents.rivalBid(career.rivals, actor, 7, career.seed)
        assertEquals(role.feeFor(maxOf(actor.fee, bid)), quoteSupportingCast(role, actor, career, 7).feeLakh)
        assertEquals(member, quoteSupportingCast(role, actor, career.copy(rivals = emptyList()), 7))
    }

    @Test fun duplicateLockedAndAlreadyBookedPerformersAreRejected() {
        assertTrue(runCatching { plan.copy(cast = actor, supportingCast = listOf(member)) }.isFailure)
        assertTrue(runCatching { plan.copy(supportingCast = listOf(member, member)) }.isFailure)
        val locked = Talent.AMAR_KORLAKUNTA
        assertTrue(runCatching {
            EmpireEngine.start(
                Career(),
                plan.copy(budget = 250, supportingCast = listOf(SupportingCastMember(role, locked, role.feeFor(locked.fee))))
            )
        }.isFailure)
        val active = ProductionSlot("A", Production(plan.copy(supportingCast = listOf(member)), false, 42), stage = 1)
        assertEquals(active, ProductionSlots(listOf(active)).bookedProduction(actor))
        assertNull(ProductionSlots(listOf(active.copy(stage = 3))).bookedProduction(actor))
    }
}
