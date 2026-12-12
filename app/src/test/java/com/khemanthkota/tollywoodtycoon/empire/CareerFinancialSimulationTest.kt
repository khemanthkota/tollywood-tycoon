package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

// Component-level pilot: projected film profits and actual calendar accounting.
// Not a full Save lifecycle or deferred receipts simulation.
class CareerFinancialSimulationTest {
    @Test fun distressedStudioAssetAuctionPreservesSecuredDebtAccounting() {
        val asset = StudioAsset("camera", "digital4k", "studio", 40)
        val initial = AssetEconomy(listOf(asset), mapOf("studio" to 0, "buyer" to 100))
        val financed = initial.mortgage("camera", "studio", 20)
        assertEquals(20, financed.balances.getValue("studio"))
        val distressed = financed.copy(balances = financed.balances + ("studio" to 0))
        val auction = distressed.repossess("camera")
        assertTrue(auction.assets.single().auction)
        val eligibility = AssetEligibility(0, emptySet())
        val industry = IndustryTechnology(2026, setOf("digital4k"))
        val settled = auction.settleAuction("camera", "buyer", 30, eligibility, industry)
        assertEquals(10, settled.balances.getValue("studio"))
        assertEquals(70, settled.balances.getValue("buyer"))
        assertEquals(0, settled.assets.single().debt)
        assertEquals("buyer", settled.assets.single().owner)
        assertFalse(settled.assets.single().auction)
        assertEquals(20, auction.balances.values.sum() - settled.balances.values.sum())
        assertTrue(runCatching { settled.settleAuction("camera", "buyer", 30, eligibility, industry) }.isFailure)
    }

    @Test fun distressedLoanCanResumePaymentWithoutErasingPrincipal() {
        val loan = StudioLoan("distress", 120, 120, 1200, 12)
        val missed = FinanceLedger(0, listOf(loan)).month()
        assertEquals(120, missed.loans.single().outstanding)
        assertTrue(missed.overdue > 0)
        val resumed = missed.copy(cash = 100).month()
        assertTrue(resumed.loans.single().outstanding < 120)
        assertTrue(resumed.cash in 0..99)
        assertTrue(resumed.overdue >= missed.overdue)
    }

    @Test fun independentCareerAccountingPilot() {
        for (difficulty in EconomicDifficulty.entries) for (seed in 1463..1467) {
            var career = Career.newStudio(seed, difficulty)
            var accounts = BusinessAccounts()
            var loans = emptyList<StudioLoan>()
            var overdue = 0
            var payments = emptyList<StreamingPayment>()
            val opening = career.cash.toLong()
            var ledger = 0L
            var releases = 0
            var profitable = 0
            var waits = 0
            for (day in 1..25 * 365) {
                val streaming = settleStreaming(payments, day)
                payments = streaming.remaining
                career = career.copy(cash = Math.addExact(career.cash, streaming.received))
                ledger += streaming.received
                accounts = accounts.record(streaming.received.toLong())
                assertEquals(0, settleStreaming(payments, day).received)
                if (day == 1 && career.cash >= 200) {
                    val borrowed = FinanceLedger(career.cash, loans, overdue).borrow("pilot-$seed", 100, 12, 60, difficulty)
                    ledger += borrowed.cash.toLong() - career.cash
                    career = career.copy(cash = borrowed.cash)
                    loans = borrowed.loans
                }
                if (BusinessCalendar.monthBoundary(day)) {
                    val paid = FinanceLedger(career.cash, loans, overdue).month()
                    ledger += paid.cash.toLong() - career.cash
                    career = career.copy(cash = paid.cash)
                    loans = paid.loans
                    overdue = paid.overdue
                }
                if (day % 90 == 0) {
                    val genre = Genre.entries[(day / 90) % Genre.entries.size]
                    val plan = FilmPlan("Pilot $day", genre, Talent.NEWCOMER, Director.DEBUT, 240,
                        otherLead = Talent.SRAVYA_GUMMADI)
                    if (career.cash >= plan.budget + 100 && plan.budget >= plan.minimumCost) {
                        val film = EmpireEngine.start(career, plan, originalPremise = "A crew reopens a cinema.")
                        val (next, result) = EmpireEngine.finishWithRights(career, film,
                            Response.COMPROMISE.takeIf { film.event }, emptyMap(), RightsBook())
                        assertEquals(result.revenue - result.cost, result.profit)
                        assertEquals(career.cash.toLong() + result.profit, next.cash.toLong())
                        ledger += result.profit
                        accounts = accounts.record(result.profit.toLong())
                        career = next
                        releases++
                        val offer = PostReleaseStreaming.offers(result, day, day + 7, false).firstOrNull()
                        if (offer != null) payments = payments + PostReleaseStreaming.payment(result, offer, day, day + 7)
                        if (result.profit > 0) profitable++
                    } else waits++
                }
                val closed = BusinessCalendar.closeDay(day, career.cash, accounts, 10)
                ledger -= closed.arrearsPaid + closed.payrollPaid + closed.facilityPaid + closed.taxPaid
                career = career.copy(cash = closed.cash)
                accounts = closed.accounts
                assertEquals(opening + ledger, career.cash.toLong())
                assertTrue(career.cash >= 0)
                assertTrue(accounts.arrears >= 0)
                if (day % 365 == 0 && day / 365 in setOf(1, 5, 10, 25)) {
                    println("seed=$seed difficulty=$difficulty year=${day / 365} releases=$releases profitable=$profitable waits=$waits cash=${career.cash} arrears=${accounts.arrears} debt=${loans.sumOf { it.outstanding }} overdue=$overdue pendingOTT=${payments.sumOf { it.amount }}")
                }
            }
        }
    }
    @Test fun advanceAndPremiereUseOneLedgerAcrossTwentyFiveYears() {
        auditCareer(1463)
    }

    @Test fun independentCareerSeedPilot() {
        for (seed in 1464..1467) auditCareer(seed)
    }

    private fun auditCareer(seed: Int) {
        val years = setOf(1, 5, 10, 25)
        for (difficulty in EconomicDifficulty.entries) {
            var studio = newStudioSave(seed = seed, difficulty = difficulty)
            var nextProduction = 0
            var fundingWaits = 0
            var premiered = 0
            var positiveCashFlow = 0
            var releaseCountAtLastCheckpoint = 0
            var netLedger = 0L
            val openingBalance = studio.career.cash
            while (true) {
                if (studio.gameDay % 365 == 0 && studio.gameDay / 365 in years) {
                    assertTrue("No releases since the prior checkpoint ($difficulty, day ${studio.gameDay})",
                        premiered > releaseCountAtLastCheckpoint)
                    val completedRuns = studio.history.filter { it.exhibition?.complete != false }
                    val profits = completedRuns.map { it.profit }.sorted()
                    println("$difficulty year ${studio.gameDay / 365}: $premiered releases, " +
                        "${completedRuns.count { it.profit > 0 }} profitable, median ₹${profits[profits.size / 2]}L, " +
                        "cash ₹${studio.career.cash}L, $fundingWaits funding waits, $positiveCashFlow cash-positive premieres")
                    val roi = completedRuns.map { 100.0 * it.profit / it.cost.coerceAtLeast(1) }
                    var streak = 0
                    var longestLossStreak = 0
                    for (film in completedRuns) {
                        streak = if (film.profit < 0) streak + 1 else 0
                        longestLossStreak = maxOf(longestLossStreak, streak)
                    }
                    println("Career audit seed=$seed $difficulty year=${studio.gameDay / 365} meanROI=${roi.average()} longestLossStreak=$longestLossStreak severeLosses=${roi.count { it <= -30 }} cashChange=${studio.career.cash.toLong() - openingBalance} outstandingDebt=${studio.loans.sumOf { it.outstanding.toLong() }} arrears=${studio.accounts.arrears}")
                    assertEquals(openingBalance + netLedger, studio.career.cash.toLong())
                    releaseCountAtLastCheckpoint = premiered
                }
                if (studio.gameDay == 25 * 365) break

                val before = studio
                while (true) {
                    val film = studio.pending ?: break
                    val event = ProductionEventSchedule.due(studio.stage, film, studio.gameDay,
                        studio.stageReadyDay, studio.releaseDay)
                    if (event != null) {
                        val freeCash = (studio.career.cash.toLong() - studio.activeCommitment() - studio.parkedCommitments())
                            .coerceIn(0, 30).toInt()
                        val choice = event.choices.filter { it.cost <= freeCash }.maxBy { it.quality * 4 - it.cost }
                        studio = studio.copy(pending = film.copy(eventLedger = film.eventLedger.queue(event)))
                            .resolveProductionEvent(event, choice, freeCash)
                        continue
                    }
                    if (studio.stage == 3 && studio.releaseDay == null) {
                        val calendar = ReleaseSeasonPlanner.around(studio.gameDay, "Telugu", 0)
                        val forecast = (studio.gameDay..studio.gameDay + 7).map {
                            calendar.forecast(it, "Telugu", film.releaseAppeal(), 100, genre = film.plan.genre)
                        }
                        studio = studio.copy(releaseDay = recommendedReleaseDates(forecast).first().day)
                        val deal = OttValuation.openOffers(studio).map { it.offer }
                            .filterNot { it.directStreaming }.maxByOrNull { it.guaranteedLakh }
                        studio = studio.copy(ottDeal = deal)
                        continue
                    }
                    if (!studio.productionStageReady(film)) break
                    if (studio.stage < 3) {
                        val response = if (studio.stage == 1 && film.event) Response.COMPROMISE else studio.response
                        studio = checkNotNull(studio.completeProductionStage(film, response))
                        continue
                    }
                    if (checkNotNull(studio.releaseDay) > studio.gameDay) break
                    val premiere = checkNotNull(studio.settlePremiere(film))
                    assertEquals(premiere.film.cost, premiere.film.performance!!.costItems.values.sum())
                    assertEquals(studio.career.cash.toLong() + premiere.cashMovements.sumOf { it.second },
                        premiere.save.career.cash.toLong())
                    assertNull(premiere.save.settlePremiere(film))
                    premiered++
                    if (premiere.save.career.cash > studio.career.cash) positiveCashFlow++
                    netLedger += premiere.cashMovements.sumOf { it.second }
                    studio = premiere.save
                    nextProduction = studio.gameDay + 12
                }
                if (studio.pending == null && studio.gameDay >= nextProduction) {
                    val greenlit = startAffordableFilm(studio, premiered)
                    if (greenlit == null) {
                        fundingWaits++
                        nextProduction = studio.gameDay + 14
                    } else {
                        assertEquals(studio.career.cash, greenlit.career.cash)
                        studio = greenlit
                    }
                }
                assertEquals("Only settlement can move cash", openingBalance + netLedger, studio.career.cash.toLong())
                assertTrue("Production became underfunded at ${studio.gameDay}", studio.productionFundingGap() == 0L)
                val daily = checkNotNull(studio.settleStudioDay(studio.gameDay + 1)) {
                    "Clock blocked at ${studio.gameDay} (was ${before.stage}, now ${studio.stage})"
                }
                assertEquals(studio.career.cash.toLong() + daily.cashMovements.sumOf { it.second },
                    daily.save.career.cash.toLong())
                assertNull("Applying an already posted date must be a no-op", daily.save.settleStudioDay(daily.save.gameDay))
                netLedger += daily.cashMovements.sumOf { it.second }
                studio = daily.save
            }
            assertEquals(premiered, studio.history.size)
            assertTrue(studio.history.any { it.profit > 0 })
        }
    }

    private fun startAffordableFilm(studio: Save, index: Int): Save? {
        val generation = studio.generationalRoster()
        val cast = generation.performers.filter { studio.talentRoster.isAvailable(it, studio.career.completed) }
        val actor = cast.filter { it.role == LeadRole.ACTOR }.minBy { it.fee - it.skill }
        val actress = cast.filter { it.role == LeadRole.ACTRESS }.minBy { it.fee - it.skill }
        val director = generation.directors.filter { it.requiredFilms <= studio.career.completed }.minBy { it.fee - it.skill }
        val plan = FilmPlan("Studio production ${index + 1}", Genre.entries[index % Genre.entries.size],
            actor, director, 240, otherLead = actress, itemizedBudget = true)
        val draft = Production(plan, false, studio.career.seed)
        val end = studio.gameDay + ProductionEventSchedule.baseDuration
        val budget = studio.productionReserves().let { it.cash.toLong() - it.payroll - plan.chargeableBase }
        if (budget < 0) return null
        val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION, budget, plan.budget,
            studio.resourceMarket(draft))
        return studio.greenlight(plan, null, "A crew races to reopen a neighborhood cinema.", end, crew)
    }

}
