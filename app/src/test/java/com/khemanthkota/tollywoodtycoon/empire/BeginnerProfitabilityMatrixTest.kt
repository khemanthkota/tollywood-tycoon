package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BeginnerProfitabilityMatrixTest {
    private enum class Strategy(val budget: Int) {
        LEAN(250), GUIDED(300), TARGETED(375), PREMIUM(550),
    }

    private enum class IncidentPolicy { GUIDED, VISIBLE_COST_AND_DELAY }

    private data class Outcome(
        val difficulty: EconomicDifficulty,
        val strategy: Strategy,
        val profit: Int,
        val cost: Int,
        val quality: Int,
        val genre: Genre,
    )

    @Test fun repeatableFirstFilmMatrixSeparatesCastingSpendingAndReleaseStrategy() {
        val cases = EconomicDifficulty.entries.flatMap { difficulty ->
            Genre.entries.flatMap { genre -> Strategy.entries.map { Triple(difficulty, genre, it) } }
        }
        val runs = 100_000
        val outcomes = ArrayList<Outcome>(runs)
        val failures = mutableMapOf<String, Int>()
        var firstFailure: String? = null
        cases.forEachIndexed { index, (difficulty, genre, strategy) ->
            val extraSeed = (index + 1) * (runs % cases.size) / cases.size -
                index * (runs % cases.size) / cases.size
            for (seed in 1..(runs / cases.size + extraSeed)) {
                runCatching { makeFilm(difficulty, genre, seed, strategy) }
                    .onSuccess(outcomes::add)
                    .onFailure { error ->
                        if (error is VirtualMachineError || error is LinkageError) throw error
                        val type = error.javaClass.simpleName
                        failures[type] = failures.getOrDefault(type, 0) + 1
                        if (firstFailure == null) firstFailure = "$difficulty/$genre/$strategy seed $seed: $error"
                    }
            }
        }
        assertEquals("Failures $failures. First failure: $firstFailure", runs, outcomes.size)
        val byStrategy = outcomes.groupBy { it.difficulty to it.strategy }
        for ((key, films) in byStrategy) {
            val profitable = films.count { it.profit > 0 }
            assertTrue("$key must retain losses and profits", profitable in 1 until films.size)
            val profits = films.map { it.profit }.sorted()
            val percentile = listOf(10, 50, 90).map { profits[profits.lastIndex * it / 100] }
            println("$key · $profitable/${films.size} profitable · profit P10/P50/P90 ${percentile.joinToString("/")} lakh")
            val roi = films.map { 100.0 * it.profit / it.cost.coerceAtLeast(1) }.sorted()
            val roiPercentiles = listOf(10, 50, 90).map { roi[roi.lastIndex * it / 100] }
            println("$key ROI mean=${roi.average()} P10/P50/P90=$roiPercentiles; losses=${roi.count { it < 0 }}; severe losses=${roi.count { it <= -30 }}; high quality losses=${films.count { it.quality >= 75 && it.profit < 0 }}")

        }
        for ((key, films) in outcomes.groupBy { Triple(it.difficulty, it.genre, it.strategy) }) {
            val roi = films.map { 100.0 * it.profit / it.cost.coerceAtLeast(1) }.sorted()
            println("Genre matrix $key n=${films.size} meanROI=${roi.average()} medianROI=${roi[roi.size / 2]} profitable=${films.count { it.profit > 0 }} severeLoss=${roi.count { it <= -30 }}")
        }
        for (difficulty in EconomicDifficulty.entries) {
            fun successful(strategy: Strategy): Double {
                val films = byStrategy.getValue(difficulty to strategy)
                return films.count { it.profit > 0 }.toDouble() / films.size
            }
            assertTrue(successful(Strategy.GUIDED) > successful(Strategy.LEAN))
            assertTrue(successful(Strategy.GUIDED) > successful(Strategy.PREMIUM))
        }
    }

    @Test fun compareGuidedAndPlayerVisibleDecisionsWithActualTheatricalReceipts() {
        val seeds = 1..24
        for (difficulty in EconomicDifficulty.entries) {
            for (policy in IncidentPolicy.entries) {
                val withOngoingCollections = mutableListOf<Int>()
                val withoutOtt = mutableListOf<Int>()
                val projection = mutableListOf<Int>()
                for (genre in Genre.entries) {
                    for (seed in seeds) {
                        val prepared = prepare(difficulty, genre, seed, Strategy.GUIDED, policy)
                        val projected = projectFilm(prepared)
                        val settled = collectFilm(prepared.save)
                        assertEquals(projected.cost, settled.cost)
                        projection += projected.profit
                        withOngoingCollections += settled.profit
                        // Hold all production and release choices fixed while varying the contract.
                        withoutOtt += collectFilm(prepared.save.copy(ottDeal = null)).profit
                    }
                }
                fun summary(profits: List<Int>): String =
                    "${profits.count { it > 0 }}/${profits.size} · median ${profits.sorted()[profits.size / 2]} lakh"
                println("$difficulty $policy: projected ${summary(projection)} | collected ${summary(withOngoingCollections)} | theatrical only ${summary(withoutOtt)}")
                assertTrue(withoutOtt.zip(withOngoingCollections).all { (theatrical, withContract) -> withContract >= theatrical })
                assertTrue(withOngoingCollections.any { it > 0 })
                assertTrue(withOngoingCollections.any { it <= 0 })
            }
        }
    }

    private fun collectFilm(prepared: Save): FilmResult {
        val opening = checkNotNull(prepared.settlePremiere(checkNotNull(prepared.pending)))
        assertEquals(prepared.career.cash.toLong() + opening.cashMovements.sumOf { it.second }, opening.save.career.cash.toLong())
        var studio = opening.save
        while (studio.history.single().exhibition?.complete == false || studio.streamingPayments.isNotEmpty()) {
            val day = checkNotNull(studio.settleStudioDay(studio.gameDay + 1))
            assertEquals(studio.career.cash.toLong() + day.cashMovements.sumOf { it.second }, day.save.career.cash.toLong())
            studio = day.save
        }
        return studio.history.single()
    }

    @Test fun firstFilmSuggestionNeverExceedsIncidentAllowanceOrAvailableCash() {
        val event = ProductionEvent("test", EventStage.PREPRODUCTION, "A surprise", listOf(
            EventChoice("wait", "Wait", 0, -5, 3),
            EventChoice("local", "Use the local crew", 8, 2, 0),
            EventChoice("premium", "Hire a prestige crew", 30, 8, 1),
        ))
        assertEquals("local", event.affordableFirstFilmChoice(100)?.id)
        assertEquals("wait", event.affordableFirstFilmChoice(7)?.id)
    }

    private data class PreparedFilm(val save: Save, val forecast: ReleaseForecast)

    private fun makeFilm(difficulty: EconomicDifficulty, genre: Genre, seed: Int, strategy: Strategy): Outcome =
        projectFilm(prepare(difficulty, genre, seed, strategy)).let { Outcome(difficulty, strategy, it.profit, it.cost, it.quality, genre) }

    private fun prepare(
        difficulty: EconomicDifficulty,
        genre: Genre,
        seed: Int,
        strategy: Strategy,
        incidentPolicy: IncidentPolicy = IncidentPolicy.GUIDED,
    ): PreparedFilm {
        val studio = newStudioSave(seed, difficulty)
        val cast = when (strategy) {
            Strategy.LEAN, Strategy.GUIDED -> Talent.SARATH_VELLANKI
            Strategy.TARGETED -> Talent.MADHAV_KARAMSETTI.takeIf { genre == Genre.THRILLER } ?: Talent.VIHAN_RAYAPUDI
            Strategy.PREMIUM -> Talent.STAR
        }
        val director = when (strategy) {
            Strategy.LEAN, Strategy.GUIDED -> Director.DEBUT
            Strategy.TARGETED -> Director.GIRI_RAMANENI.takeIf { genre in setOf(Genre.COMEDY, Genre.THRILLER) } ?: Director.DEBUT
            Strategy.PREMIUM -> Director.EXPERIENCED
        }
        val plan = FilmPlan("First Feature", genre, cast, director, strategy.budget,
            otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
        var movie = Production(plan, false, seed)
        val market = studio.resourceMarket(movie)
        var crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION, 600, plan.budget, market)
        val upgrades = when (strategy) {
            Strategy.LEAN, Strategy.GUIDED -> emptyList()
            Strategy.TARGETED -> productionCraftNeeds(movie).filter { it !in contractedTalentCrafts && it !in market.exemptions }
            Strategy.PREMIUM -> FilmCraft.entries.filter { it !in contractedTalentCrafts && it !in market.exemptions }
        }
        for (role in upgrades) {
            val source = if (strategy == Strategy.TARGETED) crew.recommend(CraftStage.PRE_PRODUCTION, role, 600, market)
                else CraftInvestment.OUTSOURCED
            if (source != null) crew = crew.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, 600, market) ?: crew
        }
        assertTrue(crew.completeWithin(600))
        movie = movie.copy(craftFees = crew.fees, craftSuppliers = crew.suppliers)
        for (stage in 0..3) {
            var day = listOf(15, 60, 80, 93)[stage] + movie.eventLedger.delayDays
            while (!ProductionEventSchedule.complete(stage, movie)) {
                val event = checkNotNull(ProductionEventSchedule.due(stage, movie, day, day, releaseDay = day))
                val choice = when (strategy) {
                    Strategy.LEAN -> event.choices.minBy { it.cost }
                    Strategy.GUIDED -> when (incidentPolicy) {
                        IncidentPolicy.GUIDED -> checkNotNull(event.affordableFirstFilmChoice(600))
                        // The player can see both costs and schedule impact, even when quality is hidden.
                        IncidentPolicy.VISIBLE_COST_AND_DELAY -> event.choices.filter { it.cost <= 10 }
                            .minWith(compareBy<EventChoice> { it.delay }.thenBy { it.cost })
                    }
                    Strategy.TARGETED -> event.choices.maxBy { it.quality * 4 - it.cost - it.delay * 3 }
                    Strategy.PREMIUM -> event.choices.maxBy { it.quality }
                }
                movie = movie.copy(eventLedger = movie.eventLedger.queue(event).resolve(event, choice.id, day, 600))
                day += choice.delay
            }
        }
        val earliest = 93 + movie.eventLedger.delayDays
        val calendar = ReleaseSeasonPlanner.around(earliest, "Telugu", 0)
        val dates = when (strategy) {
            Strategy.LEAN, Strategy.PREMIUM -> earliest..earliest
            Strategy.GUIDED, Strategy.TARGETED -> earliest..earliest + 7
        }
        val forecast = dates.map {
            calendar.forecast(it, "Telugu", movie.releaseAppeal(), 100, genre = genre)
        }.maxBy { it.occupancy * it.availableScreens }
        val ready = studio.copy(pending = movie, crafts = crew.assignments,
            stage = 3, gameDay = forecast.day, releaseDay = forecast.day)
        val rights = OttValuation.openOffers(ready)
            .filterNot { it.offer.directStreaming }.maxBy { it.offer.guaranteedLakh }.offer
        return PreparedFilm(ready.copy(ottDeal = rights), forecast)
    }

    private fun projectFilm(prepared: PreparedFilm): FilmResult {
        val studio = prepared.save
        val (next, film) = EmpireEngine.finishWithRights(studio.career, checkNotNull(studio.pending), null, studio.crafts,
            RightsBook().accept(checkNotNull(studio.ottDeal)), prepared.forecast)
        assertEquals(studio.career.cash + film.profit, next.cash)
        assertEquals(film.cost, checkNotNull(film.performance).costItems.values.sum())
        return film
    }
}
