package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnsembleCastingTest {
    private val plan = FilmPlan("Convoy", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 150)
    private val actor = Talent.VIHAN_RAYAPUDI
    private val role = SupportingRole.SUPPORTING
    private val member = SupportingCastMember(role, actor, role.feeFor(actor.fee))

    @Test fun storyRolesFavorDifferentSpecialties() {
        val action = requireNotNull(supportingCharacter(role, Genre.ACTION, StoryScript.LAST_CONVOY))
        val drama = requireNotNull(supportingCharacter(SupportingRole.CO_LEAD, Genre.ACTION, StoryScript.LAST_CONVOY))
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

    @Test fun antagonistRoleRequiresAnApplicableStory() {
        val role = SupportingRole.ANTAGONIST
        assertNotNull(supportingCharacter(role, Genre.ACTION, StoryScript.LAST_CONVOY))
        assertNull(supportingCharacter(role, Genre.ROMANCE, StoryScript.RETURN_TICKET))
        val cast = SupportingCastMember(role, actor, role.feeFor(actor.fee))
        val romance = plan.copy(genre = Genre.ROMANCE, supportingCast = listOf(cast))
        assertTrue(runCatching { EmpireEngine.start(Career(), romance, script = StoryScript.RETURN_TICKET) }.isFailure)
    }

    @Test fun screenTestChargesOnceAndAddsRehearsalQuality() {
        val role = SupportingRole.CO_LEAD
        val costar = Talent.MADHAV_KARAMSETTI
        val cast = SupportingCastMember(role, costar, role.feeFor(costar.fee))
        val pair = plan.copy(genre = Genre.THRILLER, budget = 220, supportingCast = listOf(cast), leadPremiumLakh = 8)
        val tested = pair.copy(chemistryTest = true, budget = pair.budget + CHEMISTRY_TEST_COST)
        val story = StoryScript.SIGNAL_ROOM
        assertEquals(PairChemistry.STRONG, castChemistry(pair.cast, costar, pair.genre, story))
        assertEquals(PairChemistry.STRAINED, castChemistry(pair.cast, Talent.NAVEEN_CHERUVU, pair.genre, story))
        assertEquals(pair.cast.fee + 8 + cast.feeLakh + pair.directorFee, tested.remuneration)
        assertEquals(pair.minimumCost + CHEMISTRY_TEST_COST, tested.minimumCost)
        val career = Career(seed = 42)
        fun release(film: FilmPlan) = EmpireEngine.finish(career, EmpireEngine.start(career, film, script = story)).second
        assertEquals(release(pair).quality + 1, release(tested).quality)
        assertEquals(release(pair).cost + CHEMISTRY_TEST_COST, release(tested).cost)
    }

    @Test fun directorRecommendationWeighsFitAndRemainsAffordable() {
        val story = requireNotNull(supportingCharacter(role, Genre.ACTION, StoryScript.LAST_CONVOY))
        val weaker = Talent.SARATH_VELLANKI
        val cheap = SupportingCastMember(role, weaker, role.feeFor(weaker.fee))
        assertEquals(member, directorCastingRecommendation(story, Director.DEBUT, listOf(cheap, member), member.feeLakh))
        assertEquals(cheap, directorCastingRecommendation(story, Director.DEBUT, listOf(cheap, member), cheap.feeLakh))
        assertNull(directorCastingRecommendation(story, Director.DEBUT, listOf(cheap, member), cheap.feeLakh - 1))
    }
}
