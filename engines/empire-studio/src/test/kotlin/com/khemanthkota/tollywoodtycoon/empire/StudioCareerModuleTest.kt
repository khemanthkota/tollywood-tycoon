package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class StudioCareerModuleTest {
    @Test fun careerUnlocksAndStartingCashStayUnchanged() {
        for (difficulty in EconomicDifficulty.entries) {
            val career = Career.newStudio(27, difficulty)
            assertEquals(difficulty.newStudioCash, career.cash)
            assertEquals(27, career.seed)
            assertEquals(difficulty, career.difficulty)
            assertEquals(EmpireMarket.initialRivals, career.rivals)
            assertEquals(listOf(1, 2, 3, 4, 5), listOf(0, 2, 5, 10, 15).map { career.copy(completed = it).unlocked })
        }
    }

    @Test fun masteryPreservesQualityAndProfitThresholds() {
        assertFalse(EmpireMastery.isHit(59, 100, 50))
        assertFalse(EmpireMastery.isHit(60, 100, 19))
        assertTrue(EmpireMastery.isHit(60, 100, 20))
        assertFalse(EmpireMastery.isHit(100, 0, 100))
        assertEquals(Mastery.SPECIALIST, EmpireMastery.level(3))
        assertEquals(Mastery.MASTER, EmpireMastery.next(3))
        assertEquals(1.25, EmpireMastery.multiplier(15), .0001)
    }

    @Test fun identityCodecPreservesSavedBrandAndLegacyDefaults() {
        val identity = StudioIdentity("Blue Studio", "Our next film", StudioPalette.JADE, StudioEmblem.FRAME)
        assertEquals(identity, StudioIdentityPersistence.decode(JSONObject(StudioIdentityPersistence.encode(identity).toString())))
        assertEquals(StudioIdentity(), StudioIdentityPersistence.decode(null))
        assertEquals(StudioIdentity(), StudioIdentityPersistence.decode(JSONObject().put("palette", "unknown")))
    }

    @Test fun theaterOpeningAndMarginsKeepAcquisitionTerms() {
        val theater = StudioTheater("home", TheaterAcquisition.BUILD, 120)
        assertEquals(180, theater.acquisition.upfront)
        assertEquals(8, theater.acquisition.monthly)
        assertEquals(120, theater.acquisition.buildDays)
        assertFalse(theater.operating(119))
        assertTrue(theater.operating(120))
        assertEquals(0, theater.dailyTakings(119, 100))
        for (occupancy in 0..99) assertTrue(theater.dailyTakings(120, occupancy) <= theater.dailyTakings(120, occupancy + 1))
    }

    @Test fun everyTheaterNeedsAtLeastFourFullYearsToEarnItsPrice() {
        val theaters = TheaterAcquisition.entries.flatMap { mode ->
            TheaterCity.entries.map { StudioTheater("t", mode, 0, it) } + StudioTheater("old", mode, 0)
        }
        for (theater in theaters) {
            val bestYear = theater.fullHouseTakings(0) * 365L - theater.monthly * 12_000L
            assertTrue("$theater", bestYear > 0)
            assertTrue("$theater", bestYear * 4 <= theater.upfront * 1000L)
        }
        for (mode in TheaterAcquisition.entries) {
            assertEquals(TheaterCity.entries.size, TheaterCity.entries.map { it.upfront(mode) }.distinct().size)
            assertTrue(TheaterCity.MUMBAI.yearlyPotential(mode) > TheaterCity.GUNTUR.yearlyPotential(mode))
        }
    }

    @Test fun operatingCostsReflectCrewOwnershipAndTheCalendar() {
        val day = (1..32).first(BusinessCalendar::monthBoundary)
        assertEquals(StudioOperatingCosts(), studioOperatingCosts(day, emptyList(), 0, false, false, false, false))
        assertEquals(StudioOperatingCosts(1, 1, 1), studioOperatingCosts(day, emptyList(), 0, false, true, false, false))
        assertEquals(StudioOperatingCosts(2, 1, 0), studioOperatingCosts(day, emptyList(), 24, true, false, false, false))
        // Upkeep is a yearly amount: twelve bills add up to it exactly.
        assertEquals(29L, (1..365).sumOf { studioOperatingCosts(it, emptyList(), 29, true, false, false, false).maintenance })
        assertEquals(StudioOperatingCosts(), studioOperatingCosts(1, emptyList(), 2, true, true, true, true))
    }
}
