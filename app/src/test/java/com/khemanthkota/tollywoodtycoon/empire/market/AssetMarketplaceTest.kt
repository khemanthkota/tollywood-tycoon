package com.khemanthkota.tollywoodtycoon.empire

import com.khemanthkota.tollywoodtycoon.R
import org.junit.Assert.*
import org.junit.Test

class AssetMarketplaceTest {
    @Test fun everyTechnologyFamilyAndTheaterHaveDistinctIllustrations() {
        val categories = EmpireTechnologyRoadmap.families.map { it.id } + "theater"
        val illustrations = categories.map(::empireAssetCategoryIllustration)
        assertEquals(16, categories.size)
        assertEquals(categories.size, illustrations.toSet().size)
        assertFalse(illustrations.contains(R.drawable.empire_stage_shooting))
        assertEquals(R.drawable.empire_asset_camera, empireAssetCategoryIllustration("Camera"))
        assertEquals(R.drawable.empire_asset_theater, empireAssetCategoryIllustration("theater"))
        assertEquals(R.drawable.empire_stage_shooting, empireAssetCategoryIllustration("unknown"))
    }

    @Test fun everyCategoryOffersBasicEquipmentWithoutFilmCredits() {
        val basics = EmpireTechnologyRoadmap.variants.filter { it.generation.year == 2026 }
        val industry = IndustryTechnology(2026, basics.map { it.technology.id }.toSet())
        val firstFilm = AssetEligibility(0, emptySet())
        for (family in EmpireTechnologyRoadmap.families) {
            val expected = basics.filter { it.category == family.id }.map { it.technology }
            val listings = EmpireAssetCatalog.listings(family.id, industry)
            assertEquals(expected, listings)
            assertTrue(listings.isNotEmpty())
            assertTrue(listings.all { AssetEconomy.eligible(it, firstFilm, industry) })
        }
    }

    @Test fun categoriesOnlyShowTheirOwnAssets() {
        val discovered = setOf("digital4k", "largeformat", "ledstage", "roadmap_music_0_0",
            "roadmap_special_0_0", "roadmap_distribution_0_0")
        val industry = IndustryTechnology(2030, discovered)
        assertEquals(listOf("digital4k", "largeformat"), EmpireAssetCatalog.listings("camera", industry).map { it.id })
        assertEquals(listOf("ledstage"), EmpireAssetCatalog.listings("virtual", industry).map { it.id })
        for (category in listOf("music", "special", "distribution")) {
            assertEquals(listOf("roadmap_${category}_0_0"), EmpireAssetCatalog.listings(category, industry).map { it.id })
        }
        assertTrue(EmpireAssetCatalog.listings("post", industry).isEmpty())
    }

    @Test fun availabilityUsesTheGameDateAndRequiresPrerequisites() {
        val day = 365 * 4 + 1 + 36
        assertEquals("6 Feb 2030", empireCalendarDate(day))
        assertEquals(2030, empireCalendarYear(day))
        val advanced = "roadmap_music_0_1"
        val base = "roadmap_music_0_0"
        assertTrue(EmpireAssetCatalog.listings("music", IndustryTechnology(2030, setOf(advanced))).isEmpty())
        assertEquals(listOf(base), EmpireAssetCatalog.listings("music", IndustryTechnology(2029, setOf(base, advanced))).map { it.id })
        assertEquals(listOf(base, advanced), EmpireAssetCatalog.listings("music", IndustryTechnology(2030, setOf(base, advanced))).map { it.id })
    }
}
