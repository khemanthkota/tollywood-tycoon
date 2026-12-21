package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class FilmSimulationModuleTest {
    @Test fun qualityBlendRetainsTheOriginalWeightingAndBounds() {
        val base = FilmSimulationRules.underlyingQuality(80.0, 80, 5, 0, 0, 80, 80)
        assertEquals(71, base)
        assertEquals(73, FilmSimulationRules.finalQuality(base, 5, -3))
        assertEquals(100, FilmSimulationRules.finalQuality(base, 50))
        assertEquals(0, FilmSimulationRules.finalQuality(base, -90))
    }

    @Test fun deterministicReleaseAndDirectStreamingKeepGuaranteesAndShares() {
        val career = Career(seed = 42)
        val market = EmpireMarket.round(career.seed, career.rivals)
        val book = RightsBook().accept(RightsOffer("Buyer", RightsCategory.OTT, 80))
        fun calculate(rights: RightsBook, forecast: ReleaseForecast? = null) =
            FilmSimulationRules.release(career, Genre.ACTION, 60, 80, 11, Random(19), market, 1.0, rights, forecast)
        val release = calculate(book)
        assertEquals(release, calculate(book))
        assertEquals(80, release.rights)
        assertTrue(release.gross > 0)
        val direct = calculate(RightsBook().accept(RightsOffer("Buyer", RightsCategory.OTT, 80, directStreaming = true)))
        assertEquals(0, direct.gross)
        assertEquals(80, direct.revenue)
        val blocked = calculate(book, ReleaseForecast(0, emptyList(), emptyList(), 1.0, 0, 0.0))
        assertEquals(0, blocked.gross)
        assertEquals(80, blocked.revenue)
    }

    @Test fun filmResultsUpdateCashCredibilityAudienceAndMasteryOnlyOnce() {
        val career = Career(seed = 42)
        val market = EmpireMarket.round(career.seed, career.rivals)
        val next = FilmSimulationRules.settleCareer(career, Genre.ACTION, 80, 200, 40, 99, market)
        assertEquals(career.cash + 40, next.cash)
        assertEquals(career.completed + 1, next.completed)
        assertEquals(54, next.credibility)
        assertEquals(24, next.audience)
        assertEquals(99, next.seed)
        assertEquals(1, next.genreHits[Genre.ACTION])
        assertEquals(EmpireMarket.settle(career.rivals, market), next.rivals)
        assertEquals(career.cash + 40, FilmSimulationRules.premiereCash(career.cash, 240, 200))
    }
}
