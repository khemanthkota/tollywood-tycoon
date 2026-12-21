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
        assertEquals(0, theater.dailyMargin(119, 100, false))
        for (occupancy in 0..100) {
            val gross = occupancy * 12 / 100
            assertEquals(gross * 55 / 100 + occupancy * 2 / 100 - 2, theater.dailyMargin(120, occupancy, false))
        }
    }

    @Test fun operatingCostsReflectCrewOwnershipAndTheCalendar() {
        val day = (1..32).first(BusinessCalendar::monthBoundary)
        assertEquals(StudioOperatingCosts(), studioOperatingCosts(day, emptyList(), 0, false, false, false, false))
        assertEquals(StudioOperatingCosts(1, 1, 1), studioOperatingCosts(day, emptyList(), 0, false, true, false, false))
        assertEquals(StudioOperatingCosts(2, 1, 0), studioOperatingCosts(day, emptyList(), 2, true, false, false, false))
        assertEquals(StudioOperatingCosts(), studioOperatingCosts(1, emptyList(), 2, true, true, true, true))
    }
}
