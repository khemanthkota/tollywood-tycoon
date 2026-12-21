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
            val guaranteed = rights.copy(bonusLakh = 0)
            val (settled, projection) = EmpireEngine.finishWithRights(greenlit.career, movie, response, greenlit.crafts,
                RightsBook().accept(guaranteed), forecast)
            val bonus = TheatricalOttBonus(guaranteed.buyer, (projection.gross / 2).coerceAtLeast(1), 25, forecast.day + 56)
            val opening = ExhibitionRun.open(projection.copy(actualReleaseDay = forecast.day), forecast, bonus)
            val guarantee = StreamingPayment.from(opening.title, guaranteed, forecast.day, opening.gross)
            var released = save.copy(
                career = settled.copy(cash = save.career.cash + opening.profit - guarantee.amount),
                gameDay = forecast.day, history = save.history + opening, streamingPayments = listOf(guarantee)
            )
            released = requireNotNull(released.manageDistribution(released.history.lastIndex, DistributionAction.PROMOTE, released.career.cash.toLong()))
            var film = released.history.last()
            var cash = released.career.cash
            var payments = released.streamingPayments
            for (collectionDay in forecast.day + 1..forecast.day + 56) {
                val collected = film.exhibition!!.collect(film, collectionDay, forecast.availableScreens)
                cash += collected.revenue - film.revenue
                val recognition = collected.recognizeTheatricalOttBonus()
                recognition.payment?.let { payments += it }
                film = recognition.film
                val settlement = settleStreaming(payments, collectionDay)
                cash += settlement.received
                payments = settlement.remaining
            }
            assertTrue(payments.isEmpty())
            assertEquals(film.cost, film.performance!!.costItems.values.sum())
            assertEquals(save.career.cash + film.profit, cash)
            assertEquals(guarantee.amount + 25, film.rights)
            netFilmIncome += film.profit
            castSeen += listOf(actor, actress)
            save = released.copy(
                career = settled.copy(cash = cash),
                history = released.history.dropLast(1) + film,
                streamingPayments = payments,
            )
        }
        assertEquals(13, save.history.size)
        assertEquals(cashAtStart + netFilmIncome, save.career.cash.toLong())
        assertTrue(castSeen.size >= 12)
    }
}
