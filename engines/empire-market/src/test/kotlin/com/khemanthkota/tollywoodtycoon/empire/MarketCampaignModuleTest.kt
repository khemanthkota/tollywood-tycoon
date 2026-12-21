package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class MarketCampaignModuleTest {
    @Test fun campaignSpendingAndDelayPreserveExistingCosts() {
        val initial = ReleaseCampaign(100)
        val promoted = initial.promote(100, 100)
        assertEquals(100, promoted.marketingLakh)
        assertTrue(promoted.demandBoost > initial.demandBoost)
        assertTrue(promoted.demandBoost < 1.35)
        val delayed = promoted.postpone(110, 3, 30)
        assertEquals(30L, delayed.postponementLakh)
        assertEquals(20, delayed.wastedMarketingLakh)
        assertTrue(delayed.demandBoost < promoted.demandBoost)
    }

    @Test fun rivalRoundIsDeterministicAndCashSettlementMatchesProfit() {
        val rivals = EmpireMarket.initialRivals
        val round = EmpireMarket.round(42, rivals)
        assertEquals(round, EmpireMarket.round(42, rivals))
        assertEquals(Genre.entries.toSet(), round.demand.keys)
        assertTrue(round.demand.values.all { it in .75..1.35 })
        val settled = EmpireMarket.settle(rivals, round)
        assertEquals(rivals.sumOf { it.cash } + round.rivals.sumOf { it.profit }, settled.sumOf { it.cash })
        assertTrue(Genre.entries.all { round.multiplier(it) in .5..1.5 })
    }

    @Test fun posterRulesPreserveGenreAndSettingPriority() {
        assertEquals(EmpirePosterBackdrop.ORBIT, posterBackdrop(StoryGenre.SCI_FI, "A market", Genre.COMEDY))
        assertEquals(EmpirePosterBackdrop.PERIOD, posterBackdrop(StoryGenre.HISTORICAL, "A river", Genre.DRAMA))
        assertEquals(EmpirePosterBackdrop.MARKET, posterBackdrop(null, "Village market", Genre.DRAMA))
        assertEquals(EmpirePosterBackdrop.COUNTRYSIDE, posterBackdrop(null, "A forest", Genre.COMEDY))
        assertEquals(EmpirePosterBackdrop.MARKET, posterBackdrop(null, "", Genre.COMEDY))
        assertEquals(EmpirePosterBackdrop.CITY, posterBackdrop(null, "", Genre.DRAMA))
    }
}
