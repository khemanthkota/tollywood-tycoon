package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EarlyCareerEconomyTest {
    @Test fun firstFilmProfitabilityByBudgetAndStreamingStrategy() = simulate(includeRivalBids = false)

    @Test fun rivalBidsChangeWhichFirstFilmBudgetsCanGreenlight() = simulate(includeRivalBids = true)

    private fun simulate(includeRivalBids: Boolean) {
        for (budget in listOf(165, 200, 275)) {
            val outcomes = mutableMapOf<String, MutableList<FilmResult>>()
            var rejected = 0
            for (genre in Genre.entries) {
                for (seed in 0 until 24) {
                    val career = Career.newStudio(seed)
                    val actor = Talent.NEWCOMER
                    val actress = Talent.SRAVYA_GUMMADI
                    fun premium(talent: Talent): Int = if (includeRivalBids) {
                        (StudioEvents.rivalBid(career.rivals, talent, 0, seed) - talent.fee).coerceAtLeast(0)
                    } else 0
                    val plan = FilmPlan("First film", genre, actor, Director.DEBUT, budget,
                        leadPremiumLakh = premium(actor), otherLead = actress, otherLeadPremiumLakh = premium(actress))
                    if (budget < plan.minimumCost) {
                        rejected++
                        continue
                    }
                    val original = EmpireEngine.start(career, plan, originalPremise = "A crew races to open a cinema.")
                    val film = completeEvents(original, career)
                    val appeal = film.releaseAppeal()
                    val earliest = ProductionEventSchedule.baseDuration + film.eventLedger.delayDays
                    val calendar = ReleaseSeasonPlanner.around(earliest, "Telugu", 0)
                    val forecasts = (earliest..earliest + 7).map { calendar.forecast(it, "Telugu", appeal, 100, genre = genre) }
                    val best = recommendedReleaseDates(forecasts).firstOrNull() ?: forecasts.first()
                    val release = Save(career = career, pending = film, stage = 3, gameDay = earliest, releaseDay = best.day)
                    val offers = OttValuation.openOffers(release).map { it.offer }
                    val streaming = offers.filterNot { it.directStreaming }.maxBy { it.guaranteedLakh }
                    val response = Response.REPAIR.takeIf { film.event }
                    val scenarios = mapOf(
                        "Earliest date, theatrical only" to (forecasts.first() to RightsBook()),
                        "Best week, theatrical only" to (best to RightsBook()),
                        "Best week, theatrical plus OTT" to (best to RightsBook().accept(streaming)),
                    )
                    scenarios.forEach { (name, scenario) ->
                        val (forecast, rights) = scenario
                        val result = EmpireEngine.finishWithRights(career, film, response, emptyMap(), rights, forecast).second
                        assertEquals(result.revenue - result.cost, result.profit)
                        outcomes.getOrPut(name) { mutableListOf() }.add(result)
                    }
                }
            }
            if (includeRivalBids) println("Bids · ${CineCredits.lakh(budget)} · $rejected/120 budgets blocked by minimum")
            outcomes.forEach { (name, films) ->
                val profitable = films.count { it.profit > 0 }
                assertEquals(120 - rejected, films.size)
                assertTrue(films.all { it.cost <= EconomicDifficulty.STANDARD.openingCash })
                println("${if (includeRivalBids) "With bids" else "First film"} ${CineCredits.lakh(budget)} · $name · $profitable/${films.size} profitable · mean P/L ${CineCredits.lakh(films.map { it.profit }.average().toInt())}")
            }
        }
    }

    private fun completeEvents(original: Production, career: Career): Production {
        var film = original
        var deadline = 0
        for (stage in 0..3) {
            deadline += ProductionEventSchedule.plannedStageDuration(stage, film.plan.creativeControl)
            while (!ProductionEventSchedule.complete(stage, film)) {
                val event = requireNotNull(ProductionEventSchedule.due(stage, film, deadline, deadline, deadline))
                val choice = event.choices.filter { it.cost == 0 }.maxBy { it.quality }
                film = film.copy(eventLedger = film.eventLedger.queue(event)
                    .resolve(event, choice.id, deadline, career.cash - film.plan.budget))
                deadline += choice.delay
            }
        }
        return film
    }
}
