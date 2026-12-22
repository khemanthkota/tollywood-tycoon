package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import com.khemanthkota.tollywoodtycoon.content.StaticModelPreview
import org.junit.Test

class StudioBacklotNavigationTest {
    @Test fun allRenderedBuildingSurfacesRouteToCorrectRoom() {
        val names = mapOf(
            StudioScene.Soundstage to listOf("High bay structure", "Standing seam.001", "Soundstage marquee"),
            StudioScene.Editing to listOf("Edit house main mass", "Edit house windows", "Edit roof parapet"),
            StudioScene.Recording to listOf("Recording walls", "Recording rooftop sign", "Recording doorway"),
            StudioScene.Wardrobe to listOf("Wardrobe walls", "Wardrobe rooftop sign", "Wardrobe doorway"),
            StudioScene.Effects to listOf("Effects walls", "Effects rooftop sign", "Effects doorway"),
            StudioScene.CameraDepot to listOf("CameraDepot walls", "CameraDepot rooftop sign", "CameraDepot loading bay"),
            StudioScene.ProductionOffice to listOf("ProductionOffice walls", "ProductionOffice rooftop sign", "ProductionOffice lobby awning"),
            StudioScene.SetWorkshop to listOf("SetWorkshop walls", "SetWorkshop rooftop sign", "SetWorkshop roller door"),
            StudioScene.Distribution to listOf("Distribution walls", "Distribution rooftop sign", "Distribution marquee")
        )
        assertEquals(StudioScene.entries.filter { it.craft != null }.toSet(), names.keys)
        names.forEach { (room, surfaces) ->
            surfaces.forEach { name -> assertEquals(name, room, campusBuildingForNode(name)) }
        }
        listOf("Backlot", "Tree crown", "Road marking", "Moving crew member", "").forEach {
            assertNull(campusBuildingForNode(it))
        }
    }

    @Test fun generatedRoomGeometryAndFacilitySearchAreComplete() {
        val rooms = StudioScene.entries.filter { it.generatedRoom }
        assertEquals(7, rooms.size)
        rooms.forEach { room ->
            val geometry = StaticModelPreview.read(StudioRoomModels.build(room.name))
            assertTrue(room.name, geometry.triangles in 1..StaticModelPreview.MAX_TRIANGLES)
            assertTrue(room.name, geometry.coordinates.all { it.isFinite() })
        }
        assertEquals(FilmCraft.entries.toList(), studioFacilitySearch("", false))
        assertEquals(9, studioFacilitySearch("", true).size)
        assertEquals(listOf(FilmCraft.SET_CONSTRUCTION), studioFacilitySearch("set workshop", true))
        assertTrue(studioFacilitySearch("zzzz", false).isEmpty())
        assertTrue(FilmCraft.WRITING in studioFacilitySearch("writing", false))
        assertTrue(studioFacilitySearch("writing", true).isEmpty())
        assertTrue(studioRoomDetail(StudioScene.CameraDepot,"Camera lens")!!.startsWith("Camera inspection"))
        assertTrue(studioRoomDetail(StudioScene.ProductionOffice,"Schedule card 0 0")!!.startsWith("Production schedule"))
        assertTrue(studioRoomDetail(StudioScene.SetWorkshop,"Set frame beam")!!.startsWith("Set fabrication"))
        assertTrue(studioRoomDetail(StudioScene.Distribution,"Booking terminal")!!.startsWith("Distribution desk"))
        assertNull(studioRoomDetail(StudioScene.Distribution,"Floor"))
    }
}
