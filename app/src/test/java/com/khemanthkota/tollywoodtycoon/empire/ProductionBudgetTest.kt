package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionBudgetTest {
    @Test fun exactBudgetIsAffordable() {
        assertEquals(0L, productionFundsAvailable(300, 200, 40, 30, 30))
    }
    @Test fun payrollCannotBeSpentOnCraft() {
        assertEquals(-10L, productionFundsAvailable(300, 200, 40, 40, 30))
    }
    @Test fun equipmentResponseMustRespectPayroll() {
        assertEquals(-20L, productionFundsAvailable(300, 200, 40, 30, 50))
    }
    @Test fun greenlightReservesPayrollAndContingency() {
        assertEquals(-1L, productionFundsAvailable(300, 231, 40, contingency = 30))
    }
    @Test fun largeCostsDoNotOverflow() {
        assertEquals(-4294967294L, productionFundsAvailable(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE))
    }

    @Test fun identicalQuotesAndDecisionsOnlyChargeActualLineItemsUnderNewBudgeting() {
        val studio = Career(cash = 1_500)
        val plan = FilmPlan("Budget check", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250,
            otherLead = Talent.SRAVYA_GUMMADI)
        val assignments = mapOf(FilmCraft.EDITING to CraftInvestment.FREELANCE)
        val event = EventDecision("event", "choice", 12, 82, 0, 12)
        val movie = Production(plan, false, 42, eventLedger = EventLedger(decisions = listOf(event)),
            craftFees = mapOf(FilmCraft.EDITING to 228))
        val (_, legacy) = EmpireEngine.finish(studio, movie, crafts = assignments)
        val (updated, current) = EmpireEngine.finish(studio, movie.copy(plan = plan.copy(itemizedBudget = true)),
            crafts = assignments)
        assertEquals(560, legacy.cost)
        assertEquals(plan.minimumCost + 228 + 82, current.cost)
        assertEquals(current.cost, current.performance!!.costItems.values.sum())
        assertEquals(studio.cash + current.revenue - current.cost, updated.cash)
        assertEquals(250, current.performance!!.approvedBudget)
    }

    @Test fun autoPlanCreditsSignedDirectorAndActorsAndReplacementOverwritesQuote() {
        val save = newStudioSave(42)
        val plan = FilmPlan("Mixed crew", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 400,
            otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
        val movie = Production(plan, false, 42)
        val market = save.resourceMarket(movie)
        val empty = CraftSourcingPlan(emptyMap())
        val funded = empty.autoPlan(CraftStage.PRE_PRODUCTION, 1_000, plan.budget, market)
        for (role in contractedTalentCrafts) {
            assertEquals(CraftInvestment.CONTRACTED_TALENT, funded.assignments[role])
            assertEquals(0, funded.fees[role])
            assertNull(funded.assign(CraftStage.PRE_PRODUCTION, listOf(role), CraftInvestment.OUTSOURCED, 1_000, market))
        }
        assertTrue(funded.completeWithin(1_000))
        val role = FilmCraft.EDITING
        val replaced = requireNotNull(funded.assign(CraftStage.PRE_PRODUCTION, listOf(role), CraftInvestment.OUTSOURCED, 1_000, market))
        assertEquals(funded.cost - funded.fees.getValue(role) + replaced.fees.getValue(role), replaced.cost)
        assertTrue(FilmCraft.entries.map { market.quoteQuality(it, CraftInvestment.FREELANCE) }.distinct().size > 1)
    }
}
