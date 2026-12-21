package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionCapabilitiesModuleTest {
    @Test fun creativeDirectorCanSubstituteExistingCapabilitiesWithoutExtraAssets() {
        val film = HybridFilm(StoryGenre.SCI_FI, StoryGenre.HISTORICAL, scale = ProductionScale.COMMERCIAL)
        val director = CreativeDirector(80, 70, 80, setOf(StoryGenre.SCI_FI, StoryGenre.HISTORICAL))
        val assessment = EmpireProductionCapabilities.assess(film, director, AssetEconomy(emptyList(), emptyMap()),
            "studio", 0, 30, mapOf("virtual" to 4, "lighting" to 4, "costume" to 4))
        assertTrue(assessment.gaps.isEmpty())
        assertEquals(3, assessment.available["vfx"])
        assertEquals(3, assessment.available["sets"])
        assertEquals(8, assessment.innovationBonus)
        assertEquals(81, assessment.qualityPotential)
        assertEquals(8, assessment.efficiencyBonus)
        assertFalse(assessment.experimental)
    }

    @Test fun ownedAndRentedEquipmentMustBeAvailableForTheProductionWindow() {
        val film = HybridFilm(StoryGenre.ROMANCE)
        val director = CreativeDirector(50, 50, 50, setOf(StoryGenre.ROMANCE))
        val camera = StudioAsset("camera", "digital4k", "studio", 100, renter = "rival", bookedUntil = 10)
        val hired = StudioAsset("rental", "digital4k", "rival", 100, renter = "studio", bookedUntil = 30)
        val auction = StudioAsset("auction", "largeformat", "studio", 100, auction = true)
        fun assess(vararg equipment: StudioAsset, start: Int = 0, end: Int = 30) =
            EmpireProductionCapabilities.assess(film, director, AssetEconomy(equipment.toList(), emptyMap()),
                "studio", start, end, mapOf("sound" to 1))
        assertEquals(mapOf("camera" to 1), assess(camera, auction).gaps)
        assertTrue(assess(camera, start = 10).gaps.isEmpty())
        assertTrue(assess(hired).gaps.isEmpty())
        assertEquals(mapOf("camera" to 1), assess(hired, end = 31).gaps)
    }
}
