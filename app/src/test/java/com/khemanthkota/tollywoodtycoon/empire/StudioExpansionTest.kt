package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudioExpansionTest {
    @Test fun expansionRespectsReputationFilmCountReservationsAndExistingOffices() {
        val home = setOf(StudioMarket.TELUGU)
        val emerging = Career(completed = 3, credibility = 55)
        assertNull(home.openOffice(StudioMarket.TAMIL, emerging.copy(completed = 2), 140))
        assertNull(home.openOffice(StudioMarket.TAMIL, emerging.copy(credibility = 54), 140))
        assertNull(home.openOffice(StudioMarket.TAMIL, emerging, 139))
        val expanded = requireNotNull(home.openOffice(StudioMarket.TAMIL, emerging, 140))
        assertEquals(home + StudioMarket.TAMIL, expanded)
        assertNull(expanded.openOffice(StudioMarket.TAMIL, emerging, 140))
        assertNull(expanded.openOffice(StudioMarket.HINDI, emerging, 240))
    }

    @Test fun newMarketUsesRegionalForecastAndPersistsInFilmResult() {
        val market = StudioMarket.HINDI
        val day = 14
        val home = ReleaseSeasonPlanner.year(0, StudioMarket.TELUGU.label, 0).forecast(day, StudioMarket.TELUGU.label, 40, 100)
        val regional = ReleaseSeasonPlanner.year(0, market.label, 0).forecast(day, market.label, 40, market.publicScreens)
        assertNotEquals(home.holidays, regional.holidays)
        val plan = FilmPlan("Regional release", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 150, market = market)
        val result = EmpireEngine.finish(Career(), Production(plan, false, 42)).second
        assertEquals(market, result.market)
        assertEquals(StudioMarket.TELUGU, StudioMarket.fromSave(""))
    }
}
