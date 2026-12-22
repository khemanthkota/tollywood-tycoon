package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class MarketIntelligenceTest {
    @Test fun openingComparisonSeparatesPrivateScreensAndOccupancyFromDemand() {
        val earlier = ReleaseForecast(1, emptyList(), emptyList(), 1.5, 40, .60, studioScreens = 4)
        val later = earlier.copy(day = 2, availableScreens = 70, occupancy = .55)
        val baseline = earlier.opportunity()
        assertEquals(36, baseline.publicScreens)
        assertEquals(4, baseline.privateScreens)
        assertEquals(60, baseline.occupancyPercent)
        assertEquals(24.0, baseline.capacityScore, .0001)
        assertEquals("+30 screens · -5 pts occupancy", later.opportunity().comparisonTo(baseline))
        assertEquals(listOf(later, earlier), recommendedReleaseDates(listOf(earlier, later)))
    }

    @Test fun rivalPerformanceUsesOnlySettledCareerRecordsWithin90Days() {
        val credit = RivalFilmCredit(10, "Studio A", "Earlier", Genre.DRAMA, 100, 200, 15, 70,
            FilmCredits(Talent.NEWCOMER, null, Director.DEBUT))
        val recent = credit.copy(day = 91, title = "Latest", profit = -25)
        val records = listOf(credit, recent, credit.copy(day = 100, studio = "Other"),
            credit.copy(day = 110), credit.copy(day = -1))
        val result = rivalRecordedPerformance("Studio A", 100, records)
        assertEquals(1, result.releases)
        assertEquals(-25L, result.netResult)
        assertEquals(recent, result.latest)
        assertEquals(0, rivalRecordedPerformance("Unknown", 100, records).releases)
    }

    @Test fun industryNewsDoesNotDeclareAnOngoingTheatricalReleaseAFailure() {
        val film = FilmResult("First release", 75, 0, 0, 0, 100, 0, actualReleaseDay = 31,
            exhibition = ExhibitionRun(400, 180))
        val headline = IndustryNews.headlines(31, Career(), listOf(film)).single { it.startsWith("Box office:") }
        assertTrue(headline.contains("Collections ongoing"))
    }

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
