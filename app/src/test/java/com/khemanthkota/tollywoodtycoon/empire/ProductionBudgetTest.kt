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
            otherLead = Talent.SRAVYA_GUMMADI, leadPremiumLakh = 15, otherLeadPremiumLakh = 24)
        val assignments = mapOf(FilmCraft.EDITING to CraftInvestment.FREELANCE)
        val event = EventDecision("event", "choice", 12, 82, 0, 12)
        val movie = Production(plan, false, 42, eventLedger = EventLedger(decisions = listOf(event)),
            craftFees = mapOf(FilmCraft.EDITING to 228))
        val (_, legacy) = EmpireEngine.finish(studio, movie, crafts = assignments)
        val (updated, current) = EmpireEngine.finish(studio, movie.copy(plan = plan.copy(itemizedBudget = true)),
            crafts = assignments)
        assertEquals(560, legacy.cost)
        assertEquals(140, plan.remuneration)
        assertEquals(510, current.cost)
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

    @Test fun parkedFilmsDoNotDuplicateStudioPayrollLoansOrOperatingBills() {
        val base = newStudioSave(42).copy(
            managers = listOf(StudioManager("floor", Department.PRODUCTION, 75, 85, 5)),
            loans = listOf(StudioLoan("loan", 100, 70, 1200, 7)),
        )
        val plan = FilmPlan("Parked film", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250)
        val first = ProductionSlot("first", Production(plan, false, 1))
        val second = ProductionSlot("second", Production(plan.copy(title = "Other film"), false, 2))
        val parked = base.copy(slots = ProductionSlots(listOf(first, second)))
        val before = base.productionReserves()
        val after = parked.productionReserves()
        assertEquals(500L, after.parkedFilms)
        assertEquals(before.payroll, after.payroll)
        assertEquals(before.loans, after.loans)
        assertEquals(before.operating, after.operating)
        assertEquals(before.cash - 500, after.cash)
        assertEquals(500L, after.requiredAfterSettlement - before.requiredAfterSettlement)
    }

    @Test fun supplierLoyaltyChangesOnlyNewQuotesAndSettledInvoiceNamesActualCrew() {
        val role = FilmCraft.EDITING
        val source = CraftInvestment.OUTSOURCED
        val plan = FilmPlan("Vendor invoice", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 300, itemizedBudget = true)
        val production = Production(plan, false, 42)
        val market = (0..70 step 7).map { CraftQuoteMarket.forProduction(it, production) }
            .first { it.quote(role, source) != null }
        val originalQuote = requireNotNull(market.quote(role, source))
        val name = requireNotNull(originalQuote.supplier)
        val booked = requireNotNull(CraftSourcingPlan(emptyMap()).assign(CraftStage.PRE_PRODUCTION, listOf(role), source, 500, market))
        val loyalMarket = market.copy(supplierRelationships = StudioRelationships().change(name, 50))
        assertTrue(requireNotNull(loyalMarket.quote(role, source)).fee < originalQuote.fee)
        assertEquals(originalQuote, booked.quote(role, source, loyalMarket))

        val movie = production.copy(craftFees = booked.fees, craftSuppliers = booked.suppliers)
        val film = EmpireEngine.finish(Career(), movie, crafts = booked.assignments).second
        val invoice = requireNotNull(film.performance).costItems
        assertEquals(originalQuote.fee, invoice["Crew · Editing · $name"])
        assertEquals(film.cost, invoice.values.sum())
        assertEquals(film.cost - plan.chargeableBase, originalQuote.fee)
    }

    @Test fun lowBudgetStrategyCanWinOrLoseAcrossDifficultyLevels() {
        for (difficulty in EconomicDifficulty.entries) {
            val results = Genre.entries.flatMap { genre ->
                (1..16).map { seed ->
                    val studio = newStudioSave(seed, difficulty)
                    val plan = FilmPlan("Small production", genre, Talent.NEWCOMER, Director.DEBUT, 250,
                        otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
                    val movie = Production(plan, false, seed)
                    val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,
                        600, plan.budget, studio.resourceMarket(movie))
                    assertTrue(crew.completeWithin(600))
                    val rights = RightsBook().accept(RightsOffer("Test platform", RightsCategory.OTT, 115))
                    val (next, result) = EmpireEngine.finishWithRights(studio.career,
                        movie.copy(craftFees = crew.fees), null, crew.assignments, rights)
                    assertEquals(studio.career.cash + result.profit, next.cash)
                    assertEquals(result.cost, result.performance!!.costItems.values.sum())
                    result.profit
                }
            }
            val profits = results.count { it > 0 }
            println("${difficulty.name}: $profits/${results.size} profitable runs")
            assertTrue("$difficulty should allow profitable and unprofitable runs", profits in 1 until results.size)
        }
    }
}
