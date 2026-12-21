package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AudienceTrendsTest {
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

    @Test fun dateForecastAffectsTheatricalGrossAndHonorsSignedGuarantee() {
        val calendar = ReleaseMarketCalendar()
        val plan = FilmPlan("Audience Test", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 180)
        val production = Production(plan, false, 42)
        val career = Career(seed = 82)
        val dates = (0..210 step 7)
        val cold = dates.minBy { AudienceTrends.multiplier(plan.genre, it) }
        val hot = dates.maxBy { AudienceTrends.multiplier(plan.genre, it) }
        val coldForecast = calendar.forecast(cold, "Telugu", plan.cast.appeal, 100, genre = plan.genre)
        val hotForecast = calendar.forecast(hot, "Telugu", plan.cast.appeal, 100, genre = plan.genre)
        assertEquals(AudienceTrends.multiplier(plan.genre, hot), hotForecast.genreTrend, 0.0)
        assertTrue(hotForecast.occupancy > coldForecast.occupancy)
        assertEquals(coldForecast.availableScreens, hotForecast.availableScreens)

        val signed = RightsBook().accept(RightsOffer("Streaming Studio", RightsCategory.OTT, 120))
        val coldFilm = EmpireEngine.finishWithRights(career, production, null, emptyMap(), signed, coldForecast).second
        val hotFilm = EmpireEngine.finishWithRights(career, production, null, emptyMap(), signed, hotForecast).second
        assertTrue(hotFilm.gross > coldFilm.gross)
        assertEquals(coldFilm.quality, hotFilm.quality)
        assertEquals(120, hotFilm.rights)
        assertEquals(coldFilm.rights, hotFilm.rights)

        val noGenreForecast = calendar.forecast(hot, "Telugu", plan.cast.appeal, 100)
        assertEquals(1.0, noGenreForecast.genreTrend, 0.0)
    }
}
