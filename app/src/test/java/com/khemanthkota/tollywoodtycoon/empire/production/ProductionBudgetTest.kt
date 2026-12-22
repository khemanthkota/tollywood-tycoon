package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionBudgetTest {
    @Test fun managerRecruitmentRetainsNewBillReserveAndRejectsDuplicates() {
        val save = newStudioSave(42).copy(career = Career(cash = 1000, completed = 5, seed = 42))
        val extra = save.managerHiringReserve(Department.CREATIVE)
        assertTrue(extra > 0)
        val minimum = save.studioCashPlan().bills + MANAGER_HIRE_COST + extra
        val exact = save.copy(career = save.career.copy(cash = minimum.toInt()))
        assertNull(exact.copy(career = exact.career.copy(cash = minimum.toInt() - 1)).hireManager(Department.CREATIVE))
        val hired = requireNotNull(exact.hireManager(Department.CREATIVE))
        assertEquals(0L, hired.studioCashPlan().spendable)
        assertNull(hired.hireManager(Department.CREATIVE))
        assertNull(hired.trainManager(Department.CREATIVE.name))
        val dismissed = requireNotNull(hired.dismissManager(Department.CREATIVE.name))
        assertTrue(dismissed.managers.isEmpty())
        assertEquals(hired.career.cash, dismissed.career.cash)
    }

    @Test fun agreementStateDistinguishesExpiryFromUsage() {
        val agreement = TalentContract("a", Talent.NEWCOMER.name, "player", ContractType.MULTI_FILM, 3, 20, 10, expiresDay = 360)
        assertEquals(TalentAgreementState.ACTIVE, agreement.agreementState(359))
        assertEquals(TalentAgreementState.EXPIRED, agreement.agreementState(360))
        assertEquals(TalentAgreementState.COMPLETED, agreement.copy(remainingFilms = 0).agreementState(360))
    }

    @Test fun exactBudgetIsAffordable() {
        assertEquals(0L, productionFundsAvailable(300, 200, 40, 30, 30))
    }
    @Test fun payrollCannotBeSpentOnCraft() {
        assertEquals(-10L, productionFundsAvailable(300, 200, 40, 40, 30))
    }
    @Test fun discretionarySpendingForecastIncludesPayroll() {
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
    }

    @Test fun expiredTalentAgreementCanRenewWithoutSpendingReservedBills() {
        val talent = Talent.NEWCOMER
        val career = Career(cash = 500, completed = 5, seed = 42)
        val base = Save(career = career)
        val signed = requireNotNull(base.signMultiFilmAgreement(talent, "first"))
        val signingFee = talent.fee / 2
        assertEquals(career.cash - signingFee, signed.career.cash)
        assertEquals(talent.fee * 80 / 100, signed.contracts.single().fee)
        assertNull(signed.signMultiFilmAgreement(talent, "another"))

        val expired = signed.copy(gameDay = signed.contracts.single().expiresDay)
        val renewed = requireNotNull(expired.signMultiFilmAgreement(talent, "renewed"))
        assertEquals(listOf("first", "renewed"), renewed.contracts.map { it.id })
        assertEquals(signed.career.cash - signingFee, renewed.career.cash)
        val withBills = expired.copy(career = career.copy(cash = signingFee),
            accounts = BusinessAccounts(arrears = 1))
        assertNull(withBills.signMultiFilmAgreement(talent, "unfunded"))
    }

    @Test fun yearEndReserveIncludesFullBankPaymentBonusTaxAndPriorBills() {
        val save = newStudioSave(42).copy(
            gameDay = 364,
            career = Career(cash = 200, seed = 42),
            accounts = BusinessAccounts(taxableProfit = 101, arrears = 6),
            managers = listOf(StudioManager("floor", Department.PRODUCTION, 75, 85, 20)),
            loans = listOf(StudioLoan("bank", 130, 130, 1200, 1)),
            overdue = 5,
        )
        val reserves = save.productionReserves()
        assertEquals(43, reserves.payroll)
        assertEquals(137L, reserves.loans)
        // One lakh in utilities, 14 in annual taxes, and 6 previously unpaid.
        assertEquals(21L, reserves.operating)
        assertEquals(137L, save.copy(career = save.career.copy(cash = 42)).productionReserves().loans)
        assertEquals(0, save.copy(career = save.career.copy(cash = 42)).productionReserves().cash)
    }

    @Test fun monthlyTheaterBillsAndPayrollProtectBothFilmsWithoutBlockingPremiere() {
        val plan = FilmPlan("Premiere", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250)
        val active = Production(plan, false, 42)
        val parked = ProductionSlot("parked", active.copy(plan = plan.copy(title = "Next film")))
        val save = newStudioSave(42).copy(
            pending = active, slots = ProductionSlots(listOf(parked)), stage = 3, gameDay = 30,
            career = Career(cash = 515, seed = 42),
            managers = listOf(StudioManager("floor", Department.PRODUCTION, 75, 85, 20)),
            theaters = listOf(StudioTheater("lease", TheaterAcquisition.LEASE, 1)),
        )
        val commitment = save.activeCommitment() + save.parkedCommitments()
        val bills = save.monthlyTheaterBills(31)
        assertEquals(18L, bills)
        val forecast = save.copy(streamingPayments = listOf(
            StreamingPayment("Earlier film", "Buyer A", 31, 18),
            StreamingPayment("Another film", "Buyer B", 32, 40),
        ))
        assertEquals(-9L, forecast.projectedCashAtPremiere(31, save.activeCommitment()))
        assertEquals(31L, forecast.projectedCashAtPremiere(32, save.activeCommitment()))
        val closed = BusinessCalendar.closeDay(31, save.career.cash, save.accounts, 20, commitment, bills)
        val updated = save.copy(career = save.career.copy(cash = closed.cash), gameDay = 31, accounts = closed.accounts)

        assertEquals(500, closed.cash)
        assertEquals(26L, closed.accounts.arrears)
        assertTrue(updated.productionReserves().cash - updated.productionReserves().payroll < active.plan.chargeableBase)
        assertEquals(0L, updated.productionFundingGap())
        assertEquals(1L, updated.copy(career = updated.career.copy(cash = 499)).productionFundingGap())
    }

    @Test fun activeReleaseCanRecoverThroughSeveralSmallerSupplierSavings() {
        val plan = FilmPlan("Release", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250,
            otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
        val releaseJobs = listOf(FilmCraft.PUBLICITY, FilmCraft.DISTRIBUTION)
        val movie = Production(plan, false, 42, craftFees = releaseJobs.associateWith { 40 })
        val sourcing = CraftSourcingPlan(releaseJobs.associateWith { CraftInvestment.OUTSOURCED }, movie.craftFees)
        val studio = newStudioSave(42).copy(pending = movie, stage = 3)
        val market = (0..31).asSequence().map { studio.copy(gameDay = it).resourceMarket(movie) }
            .first { quote -> releaseJobs.all { quote.quote(it, CraftInvestment.FREELANCE) != null } }
        val draftMarket = studio.copy(pending = null, gameDay = market.day).resourceMarket(movie)
        val available = 23L

        assertNull(sourcing.assign(CraftStage.RELEASE, listOf(FilmCraft.PUBLICITY), CraftInvestment.FREELANCE, available, draftMarket))
        val reduced = requireNotNull(sourcing.assign(CraftStage.RELEASE, listOf(FilmCraft.PUBLICITY),
            CraftInvestment.FREELANCE, available, market))
        assertTrue(reduced.cost > available && reduced.cost < sourcing.cost)
        assertNull(reduced.assign(CraftStage.RELEASE, listOf(FilmCraft.PUBLICITY), CraftInvestment.OUTSOURCED, available, market))
        val funded = requireNotNull(reduced.assign(CraftStage.RELEASE, listOf(FilmCraft.DISTRIBUTION),
            CraftInvestment.FREELANCE, available, market))
        assertTrue(funded.cost <= available)
    }

    @Test fun bridgeAccountsForPlayerFacilityMortgageDebtDuringEveryProductionStage() {
        val production = Production(FilmPlan("Release", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250), false, 42)
        val facility = StudioAsset("camera", "digital4k", "player", 50, debt = 25)
        val save = newStudioSave(42).copy(
            pending = production, career = Career(cash = 230, credibility = 50, seed = 42), owned = listOf(facility),
        )
        for (stage in 0..3) {
            val atStage = save.copy(stage = stage)
            // 31K CC of underwriting less 25K CC remaining mortgage principal.
            assertEquals(6, requireNotNull(atStage.bridgeLoan("bridge")).loans.single().principal)
            assertEquals(20, requireNotNull(atStage.copy(owned = listOf(facility.copy(owner = "rival")))
                .bridgeLoan("bridge")).loans.single().principal)
            assertNull(atStage.copy(owned = listOf(facility.copy(value = 80, debt = 31))).bridgeLoan("unfunded"))
        }
    }

    @Test fun firstFilmCanGetAnUnderwrittenLoanWhenEveryRupeeIsCommitted() {
        val plan = FilmPlan("Premiere", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250)
        val save = newStudioSave(42).copy(
            pending = Production(plan, false, 42), stage = 3,
            career = Career(cash = 230, completed = 0, credibility = 50, seed = 42),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FinanceLedger(0).borrow("cash-backed", 20, 12, 50)
        }
        val funded = requireNotNull(save.bridgeLoan("bridge"))
        assertEquals(250, funded.cash)
        assertEquals(20, funded.loans.single().outstanding)
        val updated = save.copy(career = save.career.copy(cash = funded.cash), loans = funded.loans)
        assertEquals(0L, updated.productionFundingGap())
        assertNull(updated.bridgeLoan("second"))
        assertNull(save.copy(overdue = 1).bridgeLoan("delinquent"))
        assertNull(save.copy(career = save.career.copy(credibility = 39)).bridgeLoan("low credibility"))
        assertNull(updated.copy(career = save.career).bridgeLoan("bridge"))
    }

    @Test fun includedCrewCannotSettleStaleSupplierFeesForAnyCraft() {
        val plan = FilmPlan("No repeat charges", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250,
            otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
        val production = Production(plan, false, 42, craftFees = FilmCraft.entries.associateWith { 12 })
        val assignments = FilmCraft.entries.associateWith { role ->
            if (role in contractedTalentCrafts) CraftInvestment.CONTRACTED_TALENT
            else if (role == FilmCraft.EDITING) CraftInvestment.FREELANCE
            else CraftInvestment.IN_HOUSE
        }
        assertEquals(12, EmpireProductionCrafts.assess(assignments, production.craftFees).extraCost)
        assertEquals(0, releaseCrewCost(assignments, production.craftFees))
        val (_, film) = EmpireEngine.finish(Career(), production, crafts = assignments)
        val invoice = requireNotNull(film.performance).costItems
        assertEquals(listOf("Crew · Editing · Freelance"), invoice.keys.filter { it.startsWith("Crew · ") })
        assertEquals(plan.chargeableBase + 12, film.cost)
        assertEquals(film.cost, invoice.values.sum())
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
