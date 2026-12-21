package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BeginnerGuidanceTest {
    @Test fun underfundedPremiereNamesTheCashShortfallAndRecovery() {
        val movie = Production(FilmPlan("Debut", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250), false, 42)
        val studio = Save(career = Career(cash = 220), pending = movie, stage = 3, gameDay = 100, stageReadyDay = 110)
        val message = beginnerNextAction("Produce", studio)
        assertTrue(message.contains("30K CC"))
        assertTrue(message.contains("financing or asset sales"))
    }

    @Test fun premiereWaitingUsesTheBookedDateWhenTheStageIsReady() {
        assertEquals(100, nextProductionClockDay(3, gameDay = 90, stageReadyDay = 85, releaseDay = 100))
        assertEquals(100, nextProductionClockDay(3, gameDay = 90, stageReadyDay = 100, releaseDay = 95))
        assertNull(nextProductionClockDay(3, gameDay = 100, stageReadyDay = 85, releaseDay = 100))
        assertNull(nextProductionClockDay(3, gameDay = 100, stageReadyDay = 105, releaseDay = null))
        assertEquals(105, nextProductionClockDay(2, gameDay = 100, stageReadyDay = 105, releaseDay = null))
    }

    @Test fun pausedDeadlinesTakePriorityEvenFromASeparateTab() {
        val deadline = SimulationDeadline("test", "a streaming offer", 34, DeadlineDestination.OTT)
        val message = beginnerNextAction("Market", Save(gameDay = 33), pausedDeadline = deadline)
        assertTrue(message.contains("paused for a streaming offer"))
        assertTrue(message.contains("Review the deadline"))
    }

    @Test fun eachSupportedClockSpeedHasDistinctHelp() {
        assertEquals(simulationSpeeds.size, simulationSpeeds.map(::clockOptionHelp).toSet().size)
    }
}
