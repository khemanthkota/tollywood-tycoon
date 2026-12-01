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
        val outcomes = buildList {
            for (difficulty in EconomicDifficulty.entries) {
                for (genre in Genre.entries) {
                    for (seed in 1..32) {
                        for (strategy in Strategy.entries) {
                            add(makeFilm(difficulty, genre, seed, strategy))
                        }
                    }
                }
            }
        }
        assertEquals(1_920, outcomes.size)
        val byStrategy = outcomes.groupBy { it.difficulty to it.strategy }
        for ((key, films) in byStrategy) {
            val profitable = films.count { it.film.profit > 0 }
            assertTrue("$key must retain losses and profits", profitable in 1 until films.size)
            val median = films.map { it.film.profit }.sorted()[films.size / 2]
            println("$key · $profitable/${films.size} profitable · median profit ₹${median}L")
        }
        for (difficulty in EconomicDifficulty.entries) {
            fun successful(strategy: Strategy) = byStrategy.getValue(difficulty to strategy).count { it.film.profit > 0 }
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
