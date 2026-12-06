package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BeginnerProfitabilityMatrixTest {
    private enum class Strategy(val budget: Int) {
        LEAN(250), GUIDED(300), TARGETED(375), PREMIUM(550),
    }

    private data class Outcome(
        val difficulty: EconomicDifficulty,
        val strategy: Strategy,
        val film: FilmResult,
    )

    @Test fun repeatableFirstFilmMatrixSeparatesCastingSpendingAndReleaseStrategy() {
        val cases = EconomicDifficulty.entries.flatMap { difficulty ->
            Genre.entries.flatMap { genre -> Strategy.entries.map { Triple(difficulty, genre, it) } }
        }
        val runs = 10_000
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
            val profitable = films.count { it.film.profit > 0 }
            assertTrue("$key must retain losses and profits", profitable in 1 until films.size)
            val profits = films.map { it.film.profit }.sorted()
            val percentile = listOf(10, 50, 90).map { profits[profits.lastIndex * it / 100] }
            println("$key · $profitable/${films.size} profitable · profit P10/P50/P90 ${percentile.joinToString("/")} lakh")
        }
        for (difficulty in EconomicDifficulty.entries) {
            fun successful(strategy: Strategy): Double {
                val films = byStrategy.getValue(difficulty to strategy)
                return films.count { it.film.profit > 0 }.toDouble() / films.size
            }
            assertTrue(successful(Strategy.GUIDED) > successful(Strategy.LEAN))
            assertTrue(successful(Strategy.GUIDED) > successful(Strategy.PREMIUM))
        }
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

    private fun makeFilm(difficulty: EconomicDifficulty, genre: Genre, seed: Int, strategy: Strategy): Outcome {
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
                    Strategy.GUIDED -> checkNotNull(event.affordableFirstFilmChoice(600))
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
        val rights = OttValuation.openOffers(studio.copy(pending = movie, crafts = crew.assignments,
            stage = 3, gameDay = forecast.day, releaseDay = forecast.day))
            .filterNot { it.offer.directStreaming }.maxBy { it.offer.guaranteedLakh }.offer
        val (next, film) = EmpireEngine.finishWithRights(studio.career, movie, null, crew.assignments,
            RightsBook().accept(rights), forecast)
        assertEquals(studio.career.cash + film.profit, next.cash)
        assertEquals(film.cost, checkNotNull(film.performance).costItems.values.sum())
        return Outcome(difficulty, strategy, film)
    }
}
