package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class StorySupplierModuleTest {
    @Test fun packageQuotesAreStableAndRespectReservationsAndPremiumFloor() {
        val workload = StoryPackageWorkload(20, listOf(1,0,0,0,1,0,0,12,0), 90, 2, 2, 0, 1,
            listOf(10,20,10), emptySet(), FilmCraft.entries.associateWith { 65 }, 1000000)
        val role = FilmCraft.WRITING
        val packages = StoryPackages(workload, 0, CraftAssets(), emptyList(), emptySet())
        val repeat = StoryPackages(workload, 0, CraftAssets(), emptyList(), emptySet())
        assertEquals(packages, repeat)
        val quote = requireNotNull(packages.lookup(role, CraftInvestment.FREELANCE))
        val premium = requireNotNull(packages.lookup(role, CraftInvestment.OUTSOURCED))
        assertTrue(premium.fee >= quote.fee)
        val excluded = StoryPackages(workload, 0, CraftAssets(), emptyList(), setOf(requireNotNull(quote.supplier)))
        assertNotEquals(quote.supplier, excluded.lookup(role, CraftInvestment.FREELANCE)?.supplier)
        assertNull(packages.lookup(FilmCraft.ACTING, CraftInvestment.FREELANCE))
        assertEquals(catalog.values.sumOf { it.size }, vendors.size)
    }

    @Test fun relationshipScoresAndGiftsKeepExistingBounds() {
        val studio = StudioRelationships()
        assertEquals(50, studio.score("supplier"))
        val improved = studio.gift("supplier", 100)
        assertEquals(65, improved.score("supplier"))
        assertEquals(3, improved.platformPremium("supplier"))
        assertEquals(100, improved.change("supplier", Int.MAX_VALUE).score("supplier"))
    }
}
