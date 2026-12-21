package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class CraftStaffPersistenceTest {
    @Test fun staffingAndContractDataRoundTripsWithExistingKeys() {
        val staff = CraftStaff(mapOf(CraftStaffRole.CAMERA to CraftSpecialist(65, 3)),
            mapOf(CraftStaffRole.MARKETING to 120))
        val encoded = StudioCraftStaffPersistence.encode(staff)
        assertTrue(encoded.has("CAMERA"))
        assertTrue(encoded.has("contractEnds"))
        assertEquals(staff, StudioCraftStaffPersistence.decode(encoded))
        assertEquals(CraftStaff(), StudioCraftStaffPersistence.decode(null))
    }
}
