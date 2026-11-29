package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class FacilityAccountingTest {
    @Test fun annualUpkeepDepreciatesPlayerAssetsAndRespectsProductionReserves() {
        val camera = StudioAsset("camera", "digital4k", "player", 100, renter = "rival", bookedUntil = 365)
        val rival = camera.copy(id = "rival-camera", owner = "rival", renter = null)
        val before = closeStudioFacilities(listOf(camera, rival), 364)
        assertEquals(0L, before.upkeep)
        assertEquals(camera, before.assets.first())

        val annual = closeStudioFacilities(before.assets, 365)
        assertEquals(3L, annual.upkeep)
        assertEquals(92, annual.assets.first().value)
        assertNull(annual.assets.first().renter)
        assertEquals(rival, annual.assets[1])

        val constrained = BusinessCalendar.closeDay(365, 100, BusinessAccounts(taxableProfit = 7), 0,
            reserved = 99, operatingExpense = annual.upkeep)
        assertEquals(99, constrained.cash)
        assertEquals(3L, constrained.accounts.arrears)
        assertEquals(1L, constrained.accounts.lastTax)
        val settled = BusinessCalendar.closeDay(366, 110, constrained.accounts, 0, 99)
        assertEquals(107, settled.cash)
        assertEquals(0L, settled.accounts.arrears)
        assertEquals(0L, settled.accounts.taxableProfit)
    }
}
