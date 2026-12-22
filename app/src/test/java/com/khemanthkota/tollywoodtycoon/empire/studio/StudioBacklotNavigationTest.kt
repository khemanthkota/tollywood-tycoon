package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class StudioBacklotNavigationTest {
    @Test fun allRenderedBuildingSurfacesRouteToCorrectRoom() {
        val names = mapOf(
            StudioScene.Soundstage to listOf("High bay structure", "Standing seam.001", "Soundstage marquee"),
            StudioScene.Editing to listOf("Edit house main mass", "Edit house windows", "Edit roof parapet"),
            StudioScene.Recording to listOf("Recording walls", "Recording rooftop sign", "Recording doorway"),
            StudioScene.Wardrobe to listOf("Wardrobe walls", "Wardrobe rooftop sign", "Wardrobe doorway"),
            StudioScene.Effects to listOf("Effects walls", "Effects rooftop sign", "Effects doorway")
        )
        assertEquals(StudioScene.entries.filter { it.craft != null }.toSet(), names.keys)
        names.forEach { (room, surfaces) ->
            surfaces.forEach { name -> assertEquals(name, room, campusBuildingForNode(name)) }
        }
        listOf("Backlot", "Tree crown", "Road marking", "Moving crew member", "").forEach {
            assertNull(campusBuildingForNode(it))
        }
    }
}
