package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerationalProductionTest {
    @Test fun oneStudioGreenlightsAndSettlesFundedProductionsAcrossThirteenDecades() {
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
            val (settled, film) = EmpireEngine.finish(greenlit.career, requireNotNull(greenlit.pending), crafts = greenlit.crafts)
            assertEquals(film.cost, film.performance!!.costItems.values.sum())
            assertEquals(save.career.cash + film.revenue - film.cost, settled.cash)
            netFilmIncome += film.profit
            castSeen += listOf(actor, actress)
            save = save.copy(career = settled, history = save.history + film.copy(actualReleaseDay = day + 90))
        }
        assertEquals(13, save.history.size)
        assertEquals(cashAtStart + netFilmIncome, save.career.cash.toLong())
        assertTrue(castSeen.size >= 12)
    }
}
