package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class EmpireSimulationEngineTest {
    private val base=EmpireSimulationSpec("QA sandbox",
        Talent.entries.filter { it.role==LeadRole.ACTOR }.maxBy { it.requiredFilms },
        Talent.entries.filter { it.role==LeadRole.ACTRESS }.maxBy { it.requiredFilms },
        Director.entries.maxBy { it.requiredFilms },Genre.ACTION,StoryScript.LAST_CONVOY,
        targetBudget=0,repetitions=2,seed=41)
    @Test fun unrestrictedRosterAndBudgetTargetDoNotBlockRuns() {
        val report=EmpireSimulationEngine.run(base)
        assertEquals(2,report.samples.size)
        assertEquals(0,report.withinTarget)
        report.samples.forEach {
            assertEquals(28,it.dailyGross.size)
            assertEquals(it.gross,it.dailyGross.sum())
            assertEquals(it.studioShare.toLong()+it.rights-it.cost,it.profit)
            assertTrue(it.quality in 0..100)
        }
        assertEquals(report,EmpireSimulationEngine.run(base))
    }
    @Test fun conditionsChangeCostsAndAvailabilityWithoutTouchingCareer() {
        val noScreens=EmpireSimulationEngine.run(base.copy(availableScreens=0,repetitions=1)).samples.single()
        assertEquals(0,noScreens.gross)
        assertEquals(0,noScreens.studioShare)
        val extra=EmpireSimulationEngine.run(base.copy(availableScreens=0,repetitions=1,extraExpense=75)).samples.single()
        assertEquals(noScreens.cost+75,extra.cost)
        assertEquals(noScreens.profit-75,extra.profit)
        val streaming=EmpireSimulationEngine.run(base.copy(directStreaming=true,rightsFee=300,additionalDelay=12,repetitions=1)).samples.single()
        assertEquals(300,streaming.rights)
        assertEquals(0,streaming.gross)
        assertEquals(base.releaseDay+12,streaming.releaseDay)
        assertTrue(streaming.dailyGross.isEmpty())
    }
}
