package com.khemanthkota.tollywoodtycoon.empire
import org.junit.Assert.*
import org.junit.Test
class ReleaseMarketCalendarModuleTest {
    @Test fun festivalWeekendBoostsDemand() {
        val calendar = ReleaseMarketCalendar(listOf(MarketHoliday(5,"Festival","Telugu",.5)))
        assertTrue(calendar.forecast(5,"Telugu",50,100).occupancy > calendar.forecast(1,"Telugu",50,100).occupancy)
    }
    @Test fun competitionConsumesScreens() {
        val calendar = ReleaseMarketCalendar(releases=listOf(AnnouncedRelease("r","Rival",5,"Telugu",90,100)))
        val forecast = calendar.forecast(5,"Telugu",50,100)
        assertEquals(0,forecast.availableScreens)
        assertEquals(0.0,forecast.occupancy,0.0001)
    }
    @Test fun weakMoviesLoseAudienceFaster() {
        val calendar = ReleaseMarketCalendar()
        assertTrue(calendar.dailyAudience(.9,30,6) < calendar.dailyAudience(.9,90,6))
    }

    @Test fun highDemandDatesStayDistinctBelowCapacity() {
        val calendar = ReleaseMarketCalendar(
            holidays = listOf(MarketHoliday(5, "Festival", "Telugu", .65))
        )
        val weekday = calendar.forecast(1, "Telugu", 100, 100)
        val weekend = calendar.forecast(6, "Telugu", 100, 100)
        val festival = calendar.forecast(5, "Telugu", 100, 100)
        assertTrue(weekday.occupancy < weekend.occupancy)
        assertTrue(weekend.occupancy < festival.occupancy)
        assertTrue(festival.occupancy < 1.0)
        assertEquals(.45, calendar.forecast(1, "Telugu", 50, 100).occupancy, .0001)
    }

    @Test fun recommendationsSkipUnavailableDatesAndFavorEarlierTies() {
        val date = ReleaseForecast(1, emptyList(), emptyList(), 1.0, 100, .7)
        val ranked = recommendedReleaseDates(listOf(
            date.copy(day = 3), date.copy(day = 4, availableScreens = 0),
            date.copy(day = 6, availableScreens = 90, occupancy = .8), date, date.copy(day = 2)
        ))
        assertEquals(listOf(6, 1, 2), ranked.map { it.day })
    }

    @Test fun realCalendarWeekendsAndYearBoundaryUseOneMarket() {
        val market = ReleaseSeasonPlanner.around(365, "Telugu", 0)
        assertTrue(market.releases.any { it.day < 365 })
        assertTrue(market.releases.any { it.day >= 730 })
        assertEquals(1.0, market.forecast(0, "Telugu", 50, 100).demandMultiplier, .0001)
        assertEquals(1.35, market.forecast(2, "Telugu", 50, 100).demandMultiplier, .0001)
    }
}
