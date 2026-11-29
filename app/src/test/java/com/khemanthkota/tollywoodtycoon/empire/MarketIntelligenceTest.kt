package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class MarketIntelligenceTest {
    @Test fun firstDayHasEveryGenreAndAForecastForTheProductionSchedule() {
        val duration = ProductionEventSchedule.baseDuration
        val signals = MarketIntelligence.genreSignals(0, duration, EmpireMarket.initialRivals)
        assertEquals(80, duration)
        assertEquals(Genre.entries, signals.map { it.genre })
        assertTrue(signals.all { it.demandToday in 88..112 && it.demandAtPremiere in 88..112 })
        assertTrue(signals.any { it.demandToday != it.demandAtPremiere })
        signals.forEach { signal ->
            val forecast = ReleaseMarketCalendar().forecast(duration, "Telugu", 30, 100, genre = signal.genre)
            assertEquals((forecast.genreTrend * 100).roundToInt(), signal.demandAtPremiere)
        }
    }

    @Test fun rivalFocusUsesCurrentStudioGenres() {
        val rivals = listOf(
            RivalStudio("Studio A", 600, Genre.DRAMA, 20),
            RivalStudio("Studio B", 300, Genre.DRAMA, 20),
            RivalStudio("Studio C", 350, Genre.ACTION, 20),
        )
        val signals = MarketIntelligence.genreSignals(0, 80, rivals).associateBy { it.genre }
        assertEquals(2, signals.getValue(Genre.DRAMA).rivalsFocused)
        assertEquals(1, signals.getValue(Genre.ACTION).rivalsFocused)
        assertEquals(0, signals.getValue(Genre.COMEDY).rivalsFocused)
    }
}
