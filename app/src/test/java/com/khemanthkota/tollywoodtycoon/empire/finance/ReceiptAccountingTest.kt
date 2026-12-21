package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptAccountingTest {
    private val script = StoryScript.LAST_RECEIPT
    private val plan = FilmPlan(script.title, script.genre, Talent.NEWCOMER, Director.DEBUT, 477,
        leadPremiumLakh = 35, otherLead = Talent.SRAVYA_GUMMADI, otherLeadPremiumLakh = 23,
        itemizedBudget = true, originalBudget = 220)

    @Test fun equalTotalsUseDistinctChargeableLinesAndAuditTheReportedFigures() {
        val prices = mapOf(
            FilmCraft.WRITING to 20, FilmCraft.PRODUCTION_MANAGEMENT to 31, FilmCraft.CINEMATOGRAPHY to 30,
            FilmCraft.CAMERA_OPERATIONS to 10, FilmCraft.MUSIC to 45, FilmCraft.SINGING to 15,
            FilmCraft.LOCATION to 30, FilmCraft.SET_CONSTRUCTION to 50,
            FilmCraft.PUBLICITY to 5, FilmCraft.DISTRIBUTION to 4,
            FilmCraft.ACTING to 73, FilmCraft.DIRECTION to 41, FilmCraft.EDITING to 20,
        )
        val crafts = prices.keys.associateWith { role ->
            if (role == FilmCraft.EDITING) CraftInvestment.IN_HOUSE else CraftInvestment.OUTSOURCED
        }
        val decision = EventDecision("production-adjustment", "response", 1, 60, 0, 0)
        val movie = Production(plan, false, 42, script = script, craftFees = prices,
            eventLedger = EventLedger(decisions = listOf(decision)))
        val normalized = movie.sourcingPlan(crafts)
        val marketing = releaseCrewCost(crafts, prices)
        assertEquals(159, plan.remuneration)
        assertEquals(9, marketing)
        assertEquals(231, normalized.cost - marketing)
        val budget = MovieBudgetEstimate(plan.chargeableBase, normalized.cost, 0, 0, script.fee)
        assertEquals(459L, budget.remaining)
        assertEquals(477L, budget.total)
        assertEquals(519L, movie.commitment("active", crafts, null).total)

        val result = EmpireEngine.finish(Career(seed = 42), movie, crafts = crafts).second
        assertEquals(519, result.cost)
        val performance = requireNotNull(result.performance)
        assertEquals(result.cost, performance.costItems.values.sum())
        assertEquals(220, performance.originalApprovedBudget)
        assertEquals(477, performance.approvedBudget)
        for (label in listOf("Crew · Acting", "Crew · Direction", "Crew · Editing")) {
            assertFalse(performance.costItems.keys.any { it.startsWith(label) })
        }
        assertEquals(60, performance.costItems["Core production operations"])
        val reported = result.copy(revenue = 532, performance = performance.copy(prepaidStoryRights = 18))
        val pnl = FilmProfitAndLoss.forHistory(listOf(reported), emptyList()).single()
        assertEquals(13L, pnl.recognizedProfit)
        assertEquals(3L, pnl.roiPercent)
        assertEquals(537L, pnl.fullCost)
        assertEquals(-5L, pnl.profitAfterRights)
        assertEquals(-1L, pnl.roiAfterRightsPercent)
        val restoredPerformance = requireNotNull(FilmPerformance.decode(reported.performance!!.encode()))
        assertEquals(reported.performance, restoredPerformance)
    }

    @Test fun acquiredRightsAreAllocatedOnceAcrossReloadAndRepeatRelease() {
        val acquisitionDay = (0..700 step 14).first { StoryMarketplace.isOffered(script, it) }
        val opening = Save(career = Career(cash = 1000), gameDay = acquisitionDay)
        val purchased = requireNotNull(opening.acquireStory(script, 1000))
        assertEquals(18, purchased.unattributedStoryRights(script))
        assertEquals(982, purchased.career.cash)
        assertEquals(-18L, purchased.accounts.taxableProfit)
        val library = StoryLibraryPersistence.decode(StoryLibraryPersistence.encode(purchased.storyLibrary))
        assertEquals(purchased.storyLibrary, library)
        val legacy = StoryLibraryPersistence.decode(JSONArray(listOf(script.name)))
        assertEquals(setOf(script), legacy.owned)
        assertEquals(emptyMap<StoryScript, Int>(), legacy.unallocatedRights)

        fun premiere(state: Save, title: String): PremiereSettlement {
            val movie = Production(plan.copy(title = title), false, 42, script = script)
            var ready = state.copy(pending = movie, stage = 3, stageReadyDay = state.gameDay, releaseDay = state.gameDay)
            repeat(120) {
                val pending = requireNotNull(ready.pending)
                if (ready.productionStageReady(pending) && ready.releaseDay!! <= ready.gameDay) {
                    val released = requireNotNull(ready.settlePremiere(pending))
                    assertEquals(ready.career.cash.toLong() + released.cashMovements.sumOf { it.second },
                        released.save.career.cash.toLong())
                    assertEquals(-released.film.cost.toLong(), released.cashMovements.last().second)
                    assertEquals(ready.accounts.taxableProfit + released.film.profit, released.save.accounts.taxableProfit)
                    assertNull(released.save.settlePremiere(pending))
                    return released
                }
                val event = ProductionEventSchedule.due(ready.stage, pending, ready.gameDay,
                    ready.stageReadyDay, ready.releaseDay)
                ready = if (event == null) requireNotNull(ready.settleStudioDay(ready.gameDay + 1)).save
                else ready.copy(pending = pending.copy(eventLedger = pending.eventLedger.queue(event)))
                    .resolveProductionEvent(event, event.choices.filter { it.cost == 0 }.minBy { it.delay }, 0)
            }
            error("The release window remained blocked for $title.")
        }

        val first = premiere(purchased.copy(storyLibrary = library), "A first adaptation")
        assertEquals(18, first.film.performance?.prepaidStoryRights)
        assertEquals(0, first.save.unattributedStoryRights(script))
        val second = premiere(first.save, "A second adaptation")
        assertEquals(0, second.film.performance?.prepaidStoryRights)
        val sold = requireNotNull(second.save.sellStory(script))
        val boughtAgain = requireNotNull(sold.copy(gameDay = acquisitionDay + 700).acquireStory(script, 1000))
        assertEquals(18, boughtAgain.unattributedStoryRights(script))
    }
}
