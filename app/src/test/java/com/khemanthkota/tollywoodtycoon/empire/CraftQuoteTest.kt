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

    @Test fun bookedQuotesStayLockedWhenTheMarketMoves() {
        val role = FilmCraft.CINEMATOGRAPHY
        val source = CraftInvestment.OUTSOURCED
        val market = CraftQuoteMarket(0, ProductionScale.COMMERCIAL)
        val late = CraftQuoteMarket(35, ProductionScale.COMMERCIAL)
        val start = CraftSourcingPlan(emptyMap())
        val price = market.fee(role, source)
        assertNull(start.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, price.toLong() - 1, market))
        val plan = checkNotNull(start.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, price.toLong(), market))
        assertEquals(price, plan.fee(role, source, late))
        assertEquals(plan, plan.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, 100, late))
        val restored = plan.copy(fees = CraftQuotePersistence.decode(CraftQuotePersistence.encode(plan.fees)))
        assertEquals(price, restored.cost)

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
