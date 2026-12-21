package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class AssetEconomyModuleTest {
    @Test fun purchaseRentalAndMortgagePreserveOwnershipAndCash() {
        val industry = IndustryTechnology(2026, setOf("digital4k"))
        val eligible = AssetEligibility(0, emptySet())
        val start = AssetEconomy(EmpireAssetCatalog.initialAssets(industry),
            mapOf("player" to 100, "rival" to 200))
        val camera = start.assets.first()
        val owned = start.buy(camera.id, "player", 40, eligible, industry)
        assertEquals(60, owned.balances.getValue("player"))
        val quote = requireNotNull(owned.rentalQuote(owned.assets.first(), 10, 30))
        val rented = owned.rent(camera.id, quote.renter, quote.startDay, quote.days, quote.fee)
        assertEquals("player", rented.assets.first().owner)
        assertEquals("rival", rented.assets.first().renter)
        assertEquals(260, rented.balances.values.sum())
        val released = rented.releaseBookings(40)
        assertNull(released.assets.first().renter)
        val pledged = released.mortgage(camera.id, "player", 20)
        assertEquals(20, pledged.assets.first().debt)
        assertEquals(released, pledged.repay(camera.id, "player", 20))
    }

    @Test fun catalogAndAnnualFacilityMaintenanceRemainIndependent() {
        val camera = StudioAsset("camera", "digital4k", "player", 100, renter="rival", bookedUntil=365)
        val annual = closeStudioFacilities(listOf(camera), 365)
        assertEquals(3L, annual.upkeep)
        assertEquals(92, annual.assets.single().value)
        assertNull(annual.assets.single().renter)
        assertEquals(1500, EmpireTechnologyRoadmap.variants.size)
    }
}
