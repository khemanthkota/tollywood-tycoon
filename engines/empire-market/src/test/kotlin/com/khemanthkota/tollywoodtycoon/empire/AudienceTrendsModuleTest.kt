package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AudienceTrendsModuleTest {
    @Test fun calendarTrendsVaryByGenreAndEvolveWithoutAbruptJumps() {
        for (genre in Genre.entries) {
            val values = (0..365).map { AudienceTrends.multiplier(genre, it) }
            assertTrue(values.all { it in 0.88..1.12 })
            assertTrue(values.distinct().size > 10)
            assertTrue(values.zipWithNext().all { (a, b) -> abs(a - b) < 0.009 })
            assertEquals(values[200], AudienceTrends.multiplier(genre, 200), 0.0)
        }
        assertTrue(Genre.entries.map { AudienceTrends.multiplier(it, 200) }.distinct().size > 1)
    }

}
