package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CraftQuoteTest {
    @Test fun newQuotesChangeWithTheWeekAndProductionScale() {
        val role = FilmCraft.EDITING
        val source = CraftInvestment.OUTSOURCED
        val baseline = CraftQuoteMarket(0, ProductionScale.INDEPENDENT).fee(role, source)
        assertEquals(baseline, CraftQuoteMarket(6, ProductionScale.INDEPENDENT).fee(role, source))
        assertTrue((1..10).any { CraftQuoteMarket(it * 7, ProductionScale.INDEPENDENT).fee(role, source) != baseline })
        assertTrue(CraftQuoteMarket(0, ProductionScale.EPIC).fee(role, source) > baseline)
        assertTrue(CraftQuoteMarket(0, ProductionScale.INDEPENDENT).fee(role, CraftInvestment.FREELANCE) < baseline)
    }

    @Test fun durationAndStoryChangeUnacceptedOffersAndAProviderCanBeUnavailable() {
        val role = FilmCraft.WRITING
        val source = CraftInvestment.FREELANCE
        val weeks = (0..100).map { CraftQuoteMarket(it * 7, ProductionScale.INDEPENDENT) }
        val available = weeks.first { it.quote(role, source) != null }
        val unavailable = weeks.first { it.quote(role, source) == null }
        val quote = checkNotNull(available.quote(role, source))
        assertTrue(checkNotNull(quote.supplier).isNotBlank())
        assertTrue(available.copy(plannedDays = 120).fee(role, source) > quote.fee)
        assertTrue(available.copy(storyComplexity = 3).fee(role, source) > quote.fee)
        assertNull(CraftSourcingPlan(emptyMap()).assign(CraftStage.PRE_PRODUCTION, listOf(role), source, 100, unavailable))
        val accepted = checkNotNull(CraftSourcingPlan(emptyMap()).assign(CraftStage.PRE_PRODUCTION, listOf(role), source, 100, available))
        assertEquals(quote, accepted.quote(role, source, unavailable))
        assertEquals(accepted, accepted.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, 100, unavailable))
    }

    @Test fun productionQuotesUseItsStoryAndRecordedScheduleDelays() {
        val plan = FilmPlan("Convoy", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 250)
        val original = EmpireEngine.start(Career(), plan)
        val adaptation = original.copy(script = StoryScript.LAST_CONVOY)
        val delayed = adaptation.copy(eventLedger = EventLedger(decisions = listOf(
            EventDecision("delay", "wait", 10, 0, 0, 20),
        )))
        val baseMarket = CraftQuoteMarket.forProduction(0, original)
        val scriptMarket = CraftQuoteMarket.forProduction(0, adaptation)
        val delayedMarket = CraftQuoteMarket.forProduction(0, delayed)
        assertTrue(scriptMarket.storyComplexity > baseMarket.storyComplexity)
        assertEquals(scriptMarket.plannedDays + 20, delayedMarket.plannedDays)
        assertTrue(delayedMarket.fee(FilmCraft.EDITING, CraftInvestment.OUTSOURCED) >
            scriptMarket.fee(FilmCraft.EDITING, CraftInvestment.OUTSOURCED))
    }

    @Test fun bookedQuotesStayLockedWhenTheMarketMoves() {
        val role = FilmCraft.CINEMATOGRAPHY
        val source = CraftInvestment.OUTSOURCED
        val weeks = (0..20).map { CraftQuoteMarket(it * 7, ProductionScale.COMMERCIAL) }
        val market = weeks.first { it.quote(role, source) != null }
        val late = weeks.last { it.quote(role, CraftInvestment.FREELANCE) != null }
        val start = CraftSourcingPlan(emptyMap())
        val price = market.fee(role, source)
        assertNull(start.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, price.toLong() - 1, market))
        val plan = checkNotNull(start.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, price.toLong(), market))
        assertEquals(price, plan.quote(role, source, late)?.fee)
        assertEquals(market.quote(role, source)?.supplier, plan.quote(role, source, late)?.supplier)
        assertEquals(plan, plan.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, 100, late))
        val restored = plan.copy(
            fees = CraftQuotePersistence.decode(CraftQuotePersistence.encode(plan.fees)),
            suppliers = CraftQuotePersistence.decodeSuppliers(CraftQuotePersistence.encodeSuppliers(plan.suppliers)),
        )
        assertEquals(price, restored.cost)
        assertEquals(plan, restored)

        val changed = checkNotNull(restored.assign(CraftStage.PRE_PRODUCTION, listOf(role), CraftInvestment.FREELANCE, 100, late))
        assertEquals(late.fee(role, CraftInvestment.FREELANCE), changed.cost)
        val cleared = checkNotNull(changed.assign(CraftStage.PRE_PRODUCTION, listOf(role), null, 0, late))
        assertEquals(start, cleared)
    }

    @Test fun autoPlanningFillsOnlyOpenRolesWithoutASecondBudgetAllowance() {
        val initial = CraftSourcingPlan(
            mapOf(FilmCraft.WRITING to CraftInvestment.PREMIUM, FilmCraft.EDITING to CraftInvestment.OUTSOURCED),
            mapOf(FilmCraft.EDITING to 20),
        )
        val market = CraftQuoteMarket(36, ProductionScale.INDEPENDENT)
        val auto = initial.autoPlan(CraftStage.SHOOTING, 90, 360, market)
        assertTrue(auto.assignments.size > initial.assignments.size)
        assertTrue(auto.cost <= 60)
        assertTrue(auto.assignments.entries.containsAll(initial.assignments.entries))
        assertEquals(20, auto.fees[FilmCraft.EDITING])
        assertEquals(setOf(FilmCraft.WRITING), auto.assignments.keys.filter { it.stage == CraftStage.PRE_PRODUCTION }.toSet())
        val repeated = auto.autoPlan(CraftStage.SHOOTING, 90, 360, market)
        assertTrue(repeated.cost <= 60)
        val constrained = initial.autoPlan(CraftStage.SHOOTING, initial.cost.toLong() - 1, 360, market)
        assertEquals(initial, constrained)
    }

    @Test fun quotedFeesSettleExactlyOnceAndLegacyPlansKeepBasePrices() {
        assertTrue(CraftQuotePersistence.decode(null).isEmpty())
        assertEquals(
            mapOf(FilmCraft.DIRECTION to 17),
            CraftQuotePersistence.decode(JSONObject().put("DIRECTION", 17).put("WRITING", -1).put("UNKNOWN", 5)),
        )
        val craft = mapOf(FilmCraft.DIRECTION to CraftInvestment.OUTSOURCED)
        val career = Career(seed = 42)
        val baseline = EmpireEngine.start(career, FilmPlan("Quoted crew", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200))
        val production = baseline.copy(craftFees = mapOf(FilmCraft.DIRECTION to 21))
        assertEquals(215L, ProductionSlot("legacy", baseline, crafts = craft).commitment().total)
        assertEquals(221L, ProductionSlot("booked", production, crafts = craft).commitment().total)
        assertEquals(221, EmpireEngine.finish(career, production, crafts = craft).second.cost)
    }
}
