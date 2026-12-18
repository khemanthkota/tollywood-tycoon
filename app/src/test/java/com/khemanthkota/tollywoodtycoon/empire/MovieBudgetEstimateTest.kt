package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Test

class MovieBudgetEstimateTest {
    @Test fun reportedOverrunCountsPaidRightsOnlyInTheTotal() {
        // 225K CC base includes 60K CC core operations. Crew accounts for the other 242K CC.
        val estimate = MovieBudgetEstimate(base = 225, crew = 242, decisions = 0, reserve = 0, paidRights = 18)
        assertEquals(467L, estimate.remaining)
        assertEquals(485L, estimate.total)
        assertEquals(265L, estimate.total - 220)
        assertEquals(-23L, estimate.crewLimit(target = 220, availableForCrew = 400))
        assertEquals(242L, estimate.crewLimit(target = 485, availableForCrew = 400))
        assertEquals(100L, estimate.crewLimit(target = 485, availableForCrew = 100))
    }
}
