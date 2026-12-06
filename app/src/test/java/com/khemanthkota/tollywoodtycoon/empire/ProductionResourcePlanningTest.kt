package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionResourcePlanningTest {
    private val plan = FilmPlan("Workshop", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 200)

    @Test fun stageDefaultsAvoidParkedBookingsAndPreserveOverrides() {
        val movie = Production(plan, false, 4)
        val parked = ProductionSlot("parked", movie, stage = 0,
            crafts = mapOf(FilmCraft.DIRECTION to CraftInvestment.IN_HOUSE))
        val initial = Save(pending = movie, slots = ProductionSlots(listOf(parked)),
            crafts = mapOf(FilmCraft.WRITING to CraftInvestment.BASE_CREW))
        val ready = initial.reserveStageCrew()
        assertEquals(CraftInvestment.BASE_CREW, ready.crafts[FilmCraft.WRITING])
        assertFalse(FilmCraft.DIRECTION in ready.crafts)
        assertEquals(0, EmpireProductionCrafts.assess(ready.crafts, ready.pending!!.craftFees).extraCost)
        val shooting = ready.copy(stage = 1).reserveStageCrew()
        assertTrue(shooting.crafts.any { it.key.stage == CraftStage.SHOOTING && it.value == CraftInvestment.IN_HOUSE })
        assertEquals(shooting, shooting.reserveStageCrew())
        assertTrue(shooting.copy(stage = 2).reserveStageCrew().crafts.keys.any { it.stage == CraftStage.POST_PRODUCTION })
    }

    @Test fun directorRecommendsFeasibleOutsourceForAConflictingStoryCriticalCraft() {
        val role = FilmCraft.STUNTS
        val source = CraftInvestment.OUTSOURCED
        val market = (0..70 step 7).map {
            CraftQuoteMarket(it, ProductionScale.INDEPENDENT, storyComplexity = 2,
                parkedBookings = listOf(role), genreNeeds = setOf(role))
        }.first { it.quote(role, source) != null }
        val plan = CraftSourcingPlan(emptyMap())
        assertEquals(source, plan.recommend(CraftStage.SHOOTING, role, 30, market))
        assertNull(plan.assign(CraftStage.SHOOTING, listOf(role), CraftInvestment.IN_HOUSE, 30, market))
        assertNull(plan.recommend(CraftStage.SHOOTING, role, 0, market))
    }

    @Test fun overlappingCrewCanBeReplacedWithoutChargingOrTrainingTheSameSpecialistTwice() {
        val role = FilmCraft.CINEMATOGRAPHY
        val assignments = mapOf(role to CraftInvestment.IN_HOUSE)
        val movie = Production(plan.copy(title = "Second feature"), false, 4)
        val parked = ProductionSlot("parked", Production(plan, false, 9), stage = 1, crafts = assignments)
        val staff = CraftStaff(mapOf(CraftStaffRole.CAMERA to CraftSpecialist()))
        val studio = Save(pending = movie, stage = 1, slots = ProductionSlots(listOf(parked)),
            crafts = assignments, craftStaff = staff, requiresOwnedCrew = true)
        assertEquals(setOf(role), studio.blockedCrewRoles())
        assertNull(studio.resourceMarket(movie).quote(role, CraftInvestment.IN_HOUSE))

        val initial = CraftSourcingPlan(assignments)
        val replacement = requireNotNull(initial.assign(CraftStage.SHOOTING, listOf(role),
            CraftInvestment.OUTSOURCED, 100, studio.resourceMarket(movie)))
        val revised = movie.copy(craftFees = replacement.fees, craftSuppliers = replacement.suppliers)
        val renewed = studio.copy(pending = revised, crafts = replacement.assignments)
        assertTrue(renewed.blockedCrewRoles().isEmpty())
        assertEquals(parked, renewed.slots.movies.single())
        assertTrue(replacement.cost > 0)
        assertNotNull(replacement.suppliers[role])
        assertEquals(0, staff.qualityBonus(replacement.assignments))
        assertEquals(staff, staff.completeFilm(mapOf(role to CraftInvestment.FREELANCE)))
        assertEquals(1, staff.completeFilm(assignments).specialists.getValue(CraftStaffRole.CAMERA).filmCredits)

        val afterParkedWrap = studio.copy(slots = ProductionSlots(listOf(parked.copy(stage = 2))))
        assertTrue(afterParkedWrap.blockedCrewRoles().isEmpty())
        assertEquals(0, afterParkedWrap.resourceMarket(movie).quote(role, CraftInvestment.IN_HOUSE)?.fee)
    }

    @Test fun monthlyStudioCostsAndPayrollDoNotEnterFilmCost() {
        val asset = StudioAsset("camera", "digital4k", "player", 1200)
        val save = Save(owned = listOf(asset), craftStaff = CraftStaff(mapOf(CraftStaffRole.CAMERA to CraftSpecialist())))
        val costs = (1..365).map(save::monthlyOperatingCosts)
        assertEquals(12L, costs.sumOf { it.utilities })
        assertEquals(12L, costs.sumOf { it.insurance })
        assertEquals(closeStudioFacilities(listOf(asset), 365).upkeep, costs.sumOf { it.maintenance })
        val movie = Production(plan, false, 4)
        val assigned = save.copy(pending = movie).reserveStageCrew()
        val result = EmpireEngine.finish(assigned.career, assigned.pending!!, crafts = assigned.crafts).second
        assertEquals(plan.budget, result.cost)
    }
}
