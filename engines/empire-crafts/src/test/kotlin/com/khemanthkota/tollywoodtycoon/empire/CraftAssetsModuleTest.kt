package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class CraftAssetsModuleTest {
    @Test fun all29CraftsRetainTheirEquipmentAndFacilityPrices() {
        assertEquals(29, FilmCraft.entries.size)
        assertEquals(8, CraftAssetKind.EQUIPMENT.investment(FilmCraft.WRITING, CraftCapability.BASIC))
        assertEquals(14, CraftAssetKind.FACILITY.investment(FilmCraft.WRITING, CraftCapability.BASIC))
        assertEquals(42, CraftAssetKind.EQUIPMENT.investment(FilmCraft.CINEMATOGRAPHY, CraftCapability.BASIC))
        for (role in FilmCraft.entries) for (kind in CraftAssetKind.entries) {
            assertTrue(kind.description(role).isNotBlank())
            assertTrue(CraftCapability.entries.zipWithNext().all { (a, b) ->
                kind.investment(role, b) > kind.investment(role, a)
            })
        }
    }

    @Test fun oldSaveValuesAndActualUpgradeCostSurviveCodec() {
        val role = FilmCraft.WRITING
        val equipment = CraftAssetKind.EQUIPMENT
        val facility = CraftAssetKind.FACILITY
        val original = CraftAssets.decode(JSONObject("""{"WRITING":{"EQUIPMENT":"BASIC","FACILITY":"STANDARD"}}"""))
        assertEquals(21, original.resale(role, equipment))
        assertEquals(105, original.resale(role, facility))
        assertEquals(126L, original.liquidationValue)
        val upgraded = original.upgrade(role, equipment, CraftCapability.STANDARD)
        val reopened = CraftAssets.decode(JSONObject(upgraded.encode().toString()))
        assertEquals(upgraded, reopened)
        assertEquals(29, reopened.resale(role, equipment))
        val sold = reopened.remove(role, equipment)
        assertEquals(105L, sold.liquidationValue)
        assertEquals(4, sold.upgrade(role, equipment, CraftCapability.BASIC).resale(role, equipment))
    }

    @Test fun rentalExpiryAndAutoRentalToggleSurviveCodec() {
        val role = FilmCraft.EDITING
        val kind = CraftAssetKind.EQUIPMENT
        val booking = CraftRental("Rival", 30, 3)
        val owned = CraftAssets().upgrade(role, kind, CraftCapability.BASIC)
        val rented = owned.rent(role, kind, booking).withAutoRental(role, kind, false)
        val reopened = CraftAssets.decode(JSONObject(rented.encode().toString()))
        assertEquals(rented, reopened)
        assertEquals(booking, reopened.rental(role, kind, 29))
        assertNull(reopened.rental(role, kind, 30))
        assertEquals(setOf(role), reopened.busyRoles(29))
        assertTrue(reopened.busyRoles(30).isEmpty())
        assertFalse(reopened.autoRentalEnabled(role, kind))
        assertEquals(owned.upkeep, reopened.upkeep)
        val sold = reopened.remove(role, kind)
        assertTrue(sold.autoRentalEnabled(role, kind))
        assertTrue(sold.rentals.isEmpty())
        assertEquals(0, sold.upkeep)
    }

    @Test fun acceptedQuoteTermsRoundTripAndImpossibleValuesAreRejected() {
        val fees = mapOf(FilmCraft.WRITING to 0, FilmCraft.EDITING to 50)
        val suppliers = mapOf(FilmCraft.EDITING to "Original editors")
        assertEquals(fees, CraftQuotePersistence.decode(CraftQuotePersistence.encode(fees)))
        assertEquals(suppliers, CraftQuotePersistence.decodeSuppliers(CraftQuotePersistence.encodeSuppliers(suppliers)))
        // Rising prices take real fees past the original limit of 50. Dropping them changed the bill after reopening.
        assertEquals(mapOf(FilmCraft.WRITING to 51), CraftQuotePersistence.decode(JSONObject().put("WRITING", 51)))
        assertTrue(CraftQuotePersistence.decode(JSONObject().put("WRITING", -1)).isEmpty())
        assertTrue(CraftQuotePersistence.decode(JSONObject().put("WRITING", "unknown")).isEmpty())
        assertTrue(CraftQuotePersistence.decodeSuppliers(JSONObject().put("WRITING", "")).isEmpty())
    }
}
