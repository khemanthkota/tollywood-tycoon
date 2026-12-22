package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

/**
 * Original-premise economic acceptance and ledger audit. This is not a profit target:
 * an unaffordable quote is a valid outcome and must not become an approved film.
 */
class OriginalStoryEconomyAuditTest {
    private val quiet = "Two friends repair a family home."
    private val spectacle = "A superhero battles aliens in space while a crowd flees a stadium."
    private val premises = listOf(quiet, spectacle)

    private fun draft(studio: Save, genre: Genre, premise: String, scope: StoryProductionScope): Production {
        val roster = studio.generationalRoster()
        val available = roster.performers.filter { studio.talentRoster.isAvailable(it, studio.career.completed) }
        val actor = available.filter { it.role == LeadRole.ACTOR }.minBy { it.fee }
        val actress = available.filter { it.role == LeadRole.ACTRESS }.minBy { it.fee }
        val director = roster.directors.filter { it.requiredFilms <= studio.career.completed }.minBy { it.fee }
        val brief = OriginalStoryPlanner.generate(premise, genre, scope)
        val plan = FilmPlan("Original audit", genre, actor, director, 2000, otherLead = actress,
            itemizedBudget = true, pricing = Prices.basis(studio.gameDay), indexTerms = true).scoped(null, brief)
        return Production(plan, false, studio.career.seed, originalPremise = premise, originalBrief = brief)
    }

    @Test fun quoteMatrixAcrossGenresScopesDifficultiesAndDatesReconcilesEveryInvoice() {
        var cases = 0
        var complete = 0
        var funded = 0
        for (difficulty in EconomicDifficulty.entries) for (genre in Genre.entries) {
            for (scope in StoryProductionScope.entries) for (premise in premises) {
                for (day in listOf(0, 7, 365 * 5)) {
                    val studio = newMarketStudio(42, difficulty).copy(gameDay = day)
                    val raw = draft(studio, genre, premise, scope)
                    val plan = raw.plan
                    val brief = requireNotNull(raw.originalBrief)
                    val market = studio.resourceMarket(raw)
                    val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,
                        Long.MAX_VALUE, plan.budget, market)
                    val movie = raw.copy(craftFees = crew.fees, craftSuppliers = crew.suppliers)
                    val invoice = movie.costInvoice(crew.assignments, null)
                    val expected = plan.minimumCost + crew.cost
                    assertEquals(expected, invoice.values.sum())
                    assertEquals(crew.cost, movie.crewCost(crew.assignments))
                    assertEquals(crew.cost, crew.fees.values.sum())
                    assertTrue(crew.fees.values.all { it >= 0 })
                    assertTrue(contractedTalentCrafts.all { (crew.fees[it] ?: 0) == 0 })
                    assertTrue(brief.needs.none { crew.assignments[it] == CraftInvestment.EXEMPT })
                    assertEquals(0, studio.unattributedStoryRights(movie.script))
                    val estimate = MovieBudgetEstimate(plan.minimumCost, crew.cost, 0, 0, 0, plan.bufferFor(0))
                    assertEquals(expected.toLong(), estimate.committed)
                    val reserves = studio.productionReserves()
                    val budget = productionFundsAvailable(reserves.cash, plan.chargeableBase, reserves.payroll,
                        contingency = Response.entries.minOf { it.cost })
                    val isComplete = crew.completeWithin(Long.MAX_VALUE)
                    if (isComplete) complete++
                    if (isComplete && crew.cost <= budget && plan.budget >= plan.minimumCost) funded++
                    val poor = studio.copy(career = studio.career.copy(cash = 0))
                    assertNull(poor.greenlight(plan, null, premise, day + brief.days.sum(), crew, brief))
                    println("OriginalQuote difficulty=$difficulty genre=$genre scope=$scope complex=${premise == spectacle} day=$day " +
                        "minimum=${plan.minimumCost} crew=${crew.cost} complete=$isComplete cashLimit=$budget")
                    cases++
                }
            }
        }
        assertEquals(EconomicDifficulty.entries.size * Genre.entries.size * StoryProductionScope.entries.size * 6, cases)
        assertTrue("At least one complete supplier slate is needed", complete > 0)
        assertTrue("At least one opening-capital scenario must be feasible", funded > 0)
        println("OriginalQuote audit cases=$cases complete=$complete affordable=$funded")
    }

    @Test fun originalMoviesAdvanceThroughRealStagesAndSettleCashExactlyOnce() {
        var releases = 0
        for (difficulty in EconomicDifficulty.entries) for (scope in StoryProductionScope.entries) {
            val premise = if (scope == StoryProductionScope.LEAN) quiet else spectacle
            var approved: Save? = null
            // Funded fixture isolates ledger correctness from opening-capital affordability.
            for (day in 0..56 step 7) {
                val fixture = newMarketStudio(42 + scope.ordinal, difficulty)
                val studio = fixture.copy(gameDay = day, career = fixture.career.copy(cash = 20000))
                val movie = draft(studio, Genre.DRAMA, premise, scope)
                val brief = requireNotNull(movie.originalBrief)
                val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,
                    Long.MAX_VALUE, movie.plan.budget, studio.resourceMarket(movie))
                if (!crew.completeWithin(Long.MAX_VALUE)) continue
                approved = studio.greenlight(movie.plan, null, premise, day + brief.days.sum(), crew, brief)
                if (approved != null) {
                    assertEquals(studio.career.cash, approved.career.cash)
                    break
                }
            }
            var studio = checkNotNull(approved) { "No complete funded quote for $difficulty/$scope" }
            val opening = studio.career.cash.toLong()
            val lockedBrief = requireNotNull(studio.pending?.originalBrief)
            var ledger = 0L
            val startDay = studio.gameDay
            var transitions = 0
            while (studio.pending != null) {
                check(studio.gameDay - startDay < 365 && transitions++ < 1000) { "Production stalled: $difficulty/$scope" }
                val movie = requireNotNull(studio.pending)
                assertEquals(lockedBrief, movie.originalBrief)
                val event = ProductionEventSchedule.due(studio.stage, movie, studio.gameDay,
                    studio.stageReadyDay, studio.releaseDay)
                if (event != null) {
                    val free = (studio.career.cash.toLong() - studio.activeCommitment() - studio.parkedCommitments())
                        .coerceIn(0, 30).toInt()
                    val choice = event.choices.filter { it.cost <= free }.minBy { it.cost }
                    studio = studio.copy(pending = movie.copy(eventLedger = movie.eventLedger.queue(event)))
                        .resolveProductionEvent(event, choice, free)
                } else if (studio.stage == 3 && studio.releaseDay == null) {
                    studio = studio.copy(releaseDay = maxOf(studio.gameDay, studio.stageReadyDay))
                } else if (studio.productionStageReady(movie) && studio.stage < 3) {
                    val response = if (studio.stage == 1 && movie.event) Response.COMPROMISE else studio.response
                    studio = checkNotNull(studio.completeProductionStage(movie, response))
                    // Reload one representative transition using the real save codec.
                    if (studio.stage == 2) {
                        val restored = CareerSaveCodec.decode(CareerSaveCodec.encode(studio, CashJournal())).save
                        assertEquals(studio.pending, restored.pending)
                        assertEquals(studio.crafts, restored.crafts)
                        studio = restored
                    }
                } else if (studio.stage == 3 && studio.productionStageReady(movie) &&
                    (studio.releaseDay ?: Int.MAX_VALUE) <= studio.gameDay) {
                    val premiere = checkNotNull(studio.settlePremiere(movie))
                    val film = premiere.film
                    assertEquals(film.cost, requireNotNull(film.performance).costItems.values.sum())
                    assertEquals(0, film.performance!!.prepaidStoryRights)
                    assertEquals(premise, film.posterPremise)
                    assertEquals(film.revenue - film.cost, film.profit)
                    assertEquals(-film.cost.toLong(), premiere.cashMovements.single { it.first.startsWith("Production expenses") }.second)
                    ledger += premiere.cashMovements.sumOf { it.second }
                    assertNull(premiere.save.settlePremiere(movie))
                    studio = premiere.save
                    releases++
                } else {
                    val daily = checkNotNull(studio.settleStudioDay(studio.gameDay + 1))
                    ledger += daily.cashMovements.sumOf { it.second }
                    assertNull(daily.save.settleStudioDay(daily.save.gameDay))
                    studio = daily.save
                }
                assertEquals(opening + ledger, studio.career.cash.toLong())
                assertEquals(0L, studio.productionFundingGap())
            }
            val premiereDay = studio.gameDay
            while (studio.history.single().exhibition?.complete == false || studio.streamingPayments.isNotEmpty()) {
                check(studio.gameDay - premiereDay < 365) { "Exhibition did not complete" }
                val daily = checkNotNull(studio.settleStudioDay(studio.gameDay + 1))
                ledger += daily.cashMovements.sumOf { it.second }
                studio = daily.save
                assertEquals(opening + ledger, studio.career.cash.toLong())
            }
            val result = studio.history.single()
            assertEquals(result.revenue - result.cost, result.profit)
            println("OriginalRelease difficulty=$difficulty scope=$scope cost=${result.cost} revenue=${result.revenue} profit=${result.profit} days=${studio.gameDay-startDay}")
        }
        assertEquals(EconomicDifficulty.entries.size * StoryProductionScope.entries.size, releases)
    }
}
