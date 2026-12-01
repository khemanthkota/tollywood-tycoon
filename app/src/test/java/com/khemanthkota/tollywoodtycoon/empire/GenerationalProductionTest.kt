package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerationalProductionTest {
    @Test fun oneStudioGreenlightsAndSettlesThirteenFilmsOverOneHundredTwentyYears() {
        var save = newStudioSave(198)
        val castSeen = mutableSetOf<Talent>()
        val cashAtStart = save.career.cash.toLong()
        var netFilmIncome = 0L
        for (year in 0..120 step 10) {
            val day = year * 366
            save = save.copy(gameDay = day)
            val roster = save.generationalRoster()
            fun lead(role: LeadRole) = roster.performers.filter {
                it.role == role && save.talentRoster.isAvailable(it, save.career.completed)
            }.sortedWith(compareByDescending<Talent> { it.debutYear }.thenBy { it.fee }).first()
            val actor = lead(LeadRole.ACTOR)
            val actress = lead(LeadRole.ACTRESS)
            val director = roster.directors.filter { it.requiredFilms <= save.career.completed }.minBy { it.fee }
            val genre = Genre.entries[(year / 10) % Genre.entries.size]
            val plan = FilmPlan("Generation $year", genre, actor, director, 325, otherLead = actress,
                itemizedBudget = true)
            val premise = "A filmmaker revisits a closed cinema."
            val draft = EmpireEngine.start(save.career, plan, startDay = day, endDay = day + 90, originalPremise = premise)
            val market = save.resourceMarket(draft)
            val sourcing = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,
                (save.career.cash - plan.chargeableBase).toLong(), plan.budget, market)
            val greenlit = requireNotNull(save.greenlight(plan, null, premise, day + 90, sourcing)) { "Year $year" }
            var movie = requireNotNull(greenlit.pending)
            for (stage in 0..3) {
                var decisionDay = day + listOf(15, 60, 80, 93)[stage] + movie.eventLedger.delayDays
                while (!ProductionEventSchedule.complete(stage, movie)) {
                    val event = requireNotNull(ProductionEventSchedule.due(stage, movie, decisionDay, decisionDay, decisionDay))
                    val allowance = greenlit.career.cash - plan.chargeableBase - sourcing.cost - movie.eventLedger.totalCost - 15
                    val choice = requireNotNull(event.affordableFirstFilmChoice(allowance))
                    movie = movie.copy(eventLedger = movie.eventLedger.queue(event).resolve(event, choice.id, decisionDay, allowance))
                    decisionDay += choice.delay
                }
            }
            val earliest = day + 93 + movie.eventLedger.delayDays
            val calendar = ReleaseSeasonPlanner.around(earliest, "Telugu", 0)
            val forecast = (earliest..earliest + 21).map {
                calendar.forecast(it, "Telugu", movie.releaseAppeal(), 100, genre = genre)
            }.maxBy { it.occupancy * it.availableScreens }
            val rights = OttValuation.openOffers(greenlit.copy(pending = movie, stage = 3, gameDay = forecast.day,
                releaseDay = forecast.day)).filterNot { it.offer.directStreaming }.maxBy { it.offer.guaranteedLakh }.offer
            val response = Response.REPAIR.takeIf { movie.event }
            val (settled, film) = EmpireEngine.finishWithRights(greenlit.career, movie, response, greenlit.crafts,
                RightsBook().accept(rights), forecast)
            assertEquals(film.cost, film.performance!!.costItems.values.sum())
            assertEquals(save.career.cash + film.revenue - film.cost, settled.cash)
            netFilmIncome += film.profit
            castSeen += listOf(actor, actress)
            save = save.copy(career = settled, history = save.history + film.copy(actualReleaseDay = forecast.day))
        }
        assertEquals(13, save.history.size)
        assertEquals(cashAtStart + netFilmIncome, save.career.cash.toLong())
        assertTrue(castSeen.size >= 12)
    }
}
