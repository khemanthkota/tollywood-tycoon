package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CraftSourcingTest {
    @Test fun preproductionCanPlanEveryRoleAndCompletedStagesStayLocked() {
        val allRoles = CraftStage.entries.flatMap { EmpireProductionCrafts.departments(it).values.flatten() }
        assertEquals(29, allRoles.size)
        assertEquals(FilmCraft.entries.toSet(), allRoles.toSet())
        val futureRole = listOf(FilmCraft.DISTRIBUTION)
        val plan = checkNotNull(EmpireProductionCrafts.source(emptyMap(), CraftStage.PRE_PRODUCTION,
            futureRole, CraftInvestment.OUTSOURCED, 15))
        assertEquals(CraftInvestment.OUTSOURCED, plan[FilmCraft.DISTRIBUTION])
        assertNull(EmpireProductionCrafts.source(plan, CraftStage.SHOOTING,
            listOf(FilmCraft.WRITING), CraftInvestment.IN_HOUSE, 15))
    }

    @Test fun inHouseCapacityIsSharedAcrossStagesAndCanBeReassignedBeforeLock() {
        val internal = CraftInvestment.IN_HOUSE
        val plan = checkNotNull(EmpireProductionCrafts.source(emptyMap(), CraftStage.PRE_PRODUCTION,
            listOf(FilmCraft.ART_DIRECTION, FilmCraft.LOCATION), internal, 0))
        assertEquals(2, EmpireProductionCrafts.inHouseUsed(plan, Department.PRODUCTION))
        assertNull(EmpireProductionCrafts.source(plan, CraftStage.PRE_PRODUCTION,
            listOf(FilmCraft.STUNTS), internal, 0))
        val cleared = checkNotNull(EmpireProductionCrafts.source(plan, CraftStage.PRE_PRODUCTION,
            listOf(FilmCraft.LOCATION), null, 0))
        val updated = checkNotNull(EmpireProductionCrafts.source(cleared, CraftStage.PRE_PRODUCTION,
            listOf(FilmCraft.STUNTS), internal, 0))
        assertEquals(0, EmpireProductionCrafts.assess(updated).extraCost)
        assertEquals(2, EmpireProductionCrafts.inHouseUsed(updated, Department.PRODUCTION))
    }

    @Test fun departmentPurchaseIsAtomicAndSettlesThroughTheExistingLedger() {
        val roles = listOf(FilmCraft.WRITING, FilmCraft.DIRECTION)
        val plans = listOf(
            checkNotNull(EmpireProductionCrafts.source(emptyMap(), CraftStage.PRE_PRODUCTION, roles, CraftInvestment.IN_HOUSE, 0)),
            checkNotNull(EmpireProductionCrafts.source(emptyMap(), CraftStage.PRE_PRODUCTION, roles, CraftInvestment.FREELANCE, 10)),
            checkNotNull(EmpireProductionCrafts.source(emptyMap(), CraftStage.PRE_PRODUCTION, roles, CraftInvestment.OUTSOURCED, 30)),
        )
        assertNull(EmpireProductionCrafts.source(emptyMap(), CraftStage.PRE_PRODUCTION, roles, CraftInvestment.OUTSOURCED, 29))
        val assessments = plans.map(EmpireProductionCrafts::assess)
        assertEquals(listOf(0, 10, 30), assessments.map { it.extraCost })
        assertTrue(assessments.zipWithNext().all { (a, b) -> a.quality < b.quality })

        val career = Career(seed = 42)
        val production = EmpireEngine.start(career, FilmPlan("Studio Craft", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200))
        val slot = ProductionSlot("craft", production, crafts = plans.last())
        assertEquals(230L, slot.commitment().total)
        val film = EmpireEngine.finish(career, production, crafts = plans.last()).second
        assertEquals(230, film.cost)
    }

    @Test fun additionalRolesAffectQualityOnlyWhenAssigned() {
        val assessment = EmpireProductionCrafts.assess(emptyMap())
        assertEquals(CraftAssessment(0, 70), assessment)
        val newRoles = FilmCraft.entries.filter { it.requiresAssignment }
        assertEquals(5, newRoles.size)
        val outsourced = newRoles.associateWith { CraftInvestment.OUTSOURCED }
        val updated = EmpireProductionCrafts.assess(outsourced)
        assertEquals(75, updated.extraCost)
        assertTrue(updated.quality > assessment.quality)
    }

    @Test fun legacyAssignmentsAndManagerSpendingLimitKeepTheirTerms() {
        assertEquals(50, CraftInvestment.valueOf("BASIC").quality)
        assertEquals(70, CraftInvestment.valueOf("STANDARD").quality)
        assertEquals(90, CraftInvestment.valueOf("PREMIUM").quality)
        val craft = FilmCraft.WRITING
        val experienced = StudioManager("Creative", Department.CREATIVE, 80, 75, 5)
        val policy = ManagerPolicy(Delegation.AUTOMATIC, 10)
        val assisted = EmpireManagers.recommend(experienced, policy, listOf(craft), cash = 10)
        assertEquals(mapOf(craft to CraftInvestment.STANDARD), assisted.choices)
        assertEquals(5, assisted.cost)
    }
}
