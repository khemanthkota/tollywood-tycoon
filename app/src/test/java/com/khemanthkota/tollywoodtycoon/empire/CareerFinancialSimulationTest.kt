package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerFinancialSimulationTest {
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
                        "${completedRuns.count { it.profit > 0 }} profitable, median ${CineCredits.lakh(profits[profits.size / 2])}, " +
                        "cash ${CineCredits.lakh(studio.career.cash)}, $fundingWaits funding waits, $positiveCashFlow cash-positive premieres")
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

    @Test fun bridgeLoanAndHeldFilmRemainProtectedAcrossMonthCloseAndRelease() {
        val plan = FilmPlan("Release", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250,
            otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
        val production = Production(plan, false, 42)
        val parked = ProductionSlot("next", production.copy(plan = plan.copy(title = "Held")))
        val commitments = 2 * plan.chargeableBase
        val lowCash = Save(
            career = Career(cash = commitments - 20, credibility = 50, seed = 42),
            pending = production, stage = 3, gameDay = 30, stageReadyDay = 31, releaseDay = 31,
            slots = ProductionSlots(listOf(parked)), theaters = listOf(StudioTheater("leased", TheaterAcquisition.LEASE, 0)),
        )
        assertNull(lowCash.copy(career = lowCash.career.copy(credibility = 39)).bridgeLoan("denied"))
        val loan = checkNotNull(lowCash.bridgeLoan("bridge"))
        assertEquals(20, loan.loans.single().principal)
        val financed = lowCash.copy(career = lowCash.career.copy(cash = loan.cash), loans = loan.loans)
        assertNull(financed.bridgeLoan("bridge"))
        assertEquals(0L, financed.productionFundingGap())
        val ready = finishReleaseEvents(financed)
        val released = checkNotNull(ready.settlePremiere(checkNotNull(ready.pending)))
        assertEquals(parked.commitment().total, released.save.parkedCommitments())
        assertTrue(released.save.career.cash.toLong() >= released.save.parkedCommitments())
        assertTrue(released.save.accounts.arrears > 0)
        assertNull(released.save.settlePremiere(production))
        assertNull(released.save.settleStudioDay(31))
    }

    @Test fun streamingGuaranteeAndBonusArePostedOnContractDate() {
        val plan = FilmPlan("Release", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250,
            otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
        val contract = RightsOffer("Network", RightsCategory.OTT, guaranteedLakh = 180,
            bonusLakh = 43, grossThresholdLakh = 1, theatricalWindowDays = 28)
        val inProduction = Save(
            career = Career(cash = 1000, seed = 42),
            pending = Production(plan, false, 42), stage = 3, gameDay = 30, stageReadyDay = 31,
            releaseDay = 31, ottDeal = contract,
        )
        val ready = finishReleaseEvents(inProduction)
        val premiere = checkNotNull(ready.settlePremiere(checkNotNull(ready.pending)))
        val due = premiere.film.actualReleaseDay + 28
        var studio = premiere.save
        var posted = 0L
        while (studio.gameDay <= due) {
            val daily = checkNotNull(studio.settleStudioDay(studio.gameDay + 1))
            val collected = daily.cashMovements.single { it.first == "Streaming payments collected" }.second
            assertEquals(if (daily.save.gameDay == due) 223L else 0L, collected)
            posted += collected
            studio = daily.save
        }
        assertEquals(223L, posted)
        assertEquals(223, studio.history.single().rights)
        assertTrue(studio.streamingPayments.isEmpty())
        assertNull(studio.settleStudioDay(due))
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

    private fun finishReleaseEvents(financed: Save): Save {
        var studio = checkNotNull(financed.settleStudioDay(31)).save
        while (true) {
            val film = checkNotNull(studio.pending)
            val event = ProductionEventSchedule.due(studio.stage, film, studio.gameDay, studio.stageReadyDay, studio.releaseDay)
                ?: break
            val choice = event.choices.filter { it.cost == 0 }.minBy { it.delay }
            studio = studio.copy(pending = film.copy(eventLedger = film.eventLedger.queue(event)))
                .resolveProductionEvent(event, choice, 0)
            while (studio.gameDay < maxOf(studio.stageReadyDay, studio.releaseDay ?: 0) && !studio.hasBlockingProductionEvent()) {
                studio = checkNotNull(studio.settleStudioDay(studio.gameDay + 1)).save
            }
        }
        return studio
    }
}
