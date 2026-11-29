package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductionQualityBalanceTest {
    private fun ledger(vararg adjustments: Int) = EventLedger(
        decisions = adjustments.mapIndexed { index, quality ->
            EventDecision("event-$index", "choice", index, cost = 2, quality = quality, delay = 1)
        }
    )

    @Test fun earlyGainsCountInFullAndAccumulatedGainsTaper() {
        assertEquals(0, ledger().balancedQualityDelta)
        assertEquals(10, ledger(5, 5).balancedQualityDelta)
        assertEquals(17, ledger(5, 5, 5, 5, 5).balancedQualityDelta)
        assertTrue(ledger(*IntArray(100) { 5 }).balancedQualityDelta in 18..24)
    }

    @Test fun penaltiesRemainMeaningfulAfterManyPositiveChoices() {
        val successful = ledger(5, 5, 5, 5, 5)
        val mixed = ledger(5, -4, 5, 5, 5, 5)
        assertEquals(successful.balancedQualityDelta - 4, mixed.balancedQualityDelta)
        assertEquals(-7, ledger(-4, -3).balancedQualityDelta)
        assertEquals(21, mixed.qualityDelta)
    }

    @Test fun qualityForecastAndUnsignedValuationUseTheSameEffectiveGain() {
        val plan = FilmPlan("Festival Road", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 150)
        val production = Production(plan, event = false, seed = 42)
        val career = Career(seed = 42)
        val baseFilm = EmpireEngine.finish(career, production).second
        val improved = production.copy(eventLedger = ledger(5, 5, 5, 5, 5))
        val improvedFilm = EmpireEngine.finish(career, improved).second

        val gain = improved.eventLedger.balancedQualityDelta
        assertEquals(gain, improvedFilm.quality - baseFilm.quality)
        assertEquals(gain, improved.releaseAppeal() - production.releaseAppeal())
        assertEquals(100 + gain * 2, improved.eventLedger.ottQualityFactor())
        assertEquals(baseFilm.cost + 10, improvedFilm.cost)
        assertEquals(baseFilm.delay + 5, improvedFilm.delay)
        assertEquals(improved.eventLedger.decisions, improvedFilm.productionDecisions)
    }
}
