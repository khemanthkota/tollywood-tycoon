package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductionStrategyBalanceTest {
    @Test fun repeatableBudgetAndCastingMatrixProducesVariedCommercialOutcomes() {
        val results = buildList {
            for (genre in Genre.entries) {
                val story = StoryMarketplace.slate(0).first { it.genre == genre }
                for (careerSeed in 0 until 32) {
                    val career = Career(seed = careerSeed, cash = 2_000, completed = 30)
                    for (budget in listOf(425, 550, 800)) {
                        for (cast in listOf(Talent.NEWCOMER, Talent.STAR)) {
                            val plan = FilmPlan("Strategy", genre, cast, Director.DEBUT, budget,
                                otherLead = Talent.SRAVYA_GUMMADI)
                            val production = EmpireEngine.start(career, plan, script = story)
                            val response = Response.REPAIR.takeIf { production.event }
                            val result = EmpireEngine.finish(career, production, response).second
                            assertEquals(budget + (response?.cost ?: 0), result.cost)
                            assertTrue(result.quality in 0..100)
                            add(result)
                        }
                    }
                }
            }
        }
        val perfect = results.count { it.quality == 100 }
        val profitable = results.count { it.profit > 0 }
        assertEquals(960, results.size)
        assertTrue("Perfect ratings: $perfect/${results.size}", perfect < results.size / 10)
        assertTrue("Profitable films: $profitable/${results.size}", profitable in 1 until results.size)
        assertTrue(results.any { it.quality >= 75 && it.profit < 0 })
        assertTrue(results.any { it.quality < 75 && it.profit > 0 })
        println("Balance matrix: ${results.size} films, $perfect perfect ratings, $profitable profitable")
    }
}
