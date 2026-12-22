package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import com.khemanthkota.tollywoodtycoon.content.StaticModelPreview
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.json.JSONObject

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
            StudioScene.Distribution to listOf("Distribution walls", "Distribution rooftop sign", "Distribution marquee"),
            StudioScene.ScriptStudio to listOf("ScriptStudio walls", "ScriptStudio roof", "ScriptStudio doorway"),
            StudioScene.DirectorSuite to listOf("DirectorSuite walls", "DirectorSuite roof", "DirectorSuite doorway"),
            StudioScene.CastingRoom to listOf("CastingRoom walls", "CastingRoom roof", "CastingRoom doorway"),
            StudioScene.Rehearsal to listOf("Rehearsal walls", "Rehearsal roof", "Rehearsal doorway"),
            StudioScene.LightingStage to listOf("LightingStage walls", "LightingStage roof", "LightingStage doorway"),
            StudioScene.MakeupSalon to listOf("MakeupSalon walls", "MakeupSalon roof", "MakeupSalon doorway"),
            StudioScene.ArtStudio to listOf("ArtStudio walls", "ArtStudio roof", "ArtStudio doorway"),
            StudioScene.LocationOffice to listOf("LocationOffice walls", "LocationOffice roof", "LocationOffice doorway"),
            StudioScene.StuntGym to listOf("StuntGym walls", "StuntGym roof", "StuntGym doorway"),
            StudioScene.DanceStudio to listOf("DanceStudio walls", "DanceStudio roof", "DanceStudio doorway"),
            StudioScene.PropsStore to listOf("PropsStore walls", "PropsStore roof", "PropsStore doorway"),
            StudioScene.PracticalWorkshop to listOf("PracticalWorkshop walls", "PracticalWorkshop roof", "PracticalWorkshop doorway"),
            StudioScene.TransportGarage to listOf("TransportGarage walls", "TransportGarage roof", "TransportGarage doorway"),
            StudioScene.ProductionSound to listOf("ProductionSound walls", "ProductionSound roof", "ProductionSound doorway"),
            StudioScene.SoundDesign to listOf("SoundDesign walls", "SoundDesign roof", "SoundDesign doorway"),
            StudioScene.DubbingBooth to listOf("DubbingBooth walls", "DubbingBooth roof", "DubbingBooth doorway"),
            StudioScene.ColorSuite to listOf("ColorSuite walls", "ColorSuite roof", "ColorSuite doorway"),
            StudioScene.PublicityOffice to listOf("PublicityOffice walls", "PublicityOffice roof", "PublicityOffice doorway"),
            StudioScene.HairStudio to listOf("HairStudio walls", "HairStudio roof", "HairStudio doorway"),
            StudioScene.VocalBooth to listOf("VocalBooth walls", "VocalBooth roof", "VocalBooth doorway")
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
        assertEquals(27, rooms.size)
        rooms.forEach { room ->
            val geometry = StaticModelPreview.read(StudioRoomModels.build(room.name))
            assertTrue(room.name, geometry.triangles in 1..StaticModelPreview.MAX_TRIANGLES)
            assertTrue(room.name, geometry.coordinates.all { it.isFinite() })
        }
        assertEquals(FilmCraft.entries.toList(), studioFacilitySearch("", false))
        assertEquals(29, studioFacilitySearch("", true).size)
        assertEquals(listOf(FilmCraft.SET_CONSTRUCTION), studioFacilitySearch("set workshop", true))
        assertTrue(studioFacilitySearch("zzzz", false).isEmpty())
        assertTrue(FilmCraft.WRITING in studioFacilitySearch("writing", false))
        assertEquals(listOf(FilmCraft.WRITING), studioFacilitySearch("writing", true))
        assertTrue(studioRoomDetail(StudioScene.CameraDepot,"Camera lens")!!.startsWith("Camera inspection"))
        assertTrue(studioRoomDetail(StudioScene.ProductionOffice,"Schedule card 0 0")!!.startsWith("Production schedule"))
        assertTrue(studioRoomDetail(StudioScene.SetWorkshop,"Set frame beam")!!.startsWith("Set fabrication"))
        assertTrue(studioRoomDetail(StudioScene.Distribution,"Booking terminal")!!.startsWith("Distribution desk"))
        assertNull(studioRoomDetail(StudioScene.Distribution,"Floor"))
    }

    @Test fun ambientActivityUsesValidLoopingTranslationTracksAndKeepsStaticGeometry() {
        val scenes=listOf(StudioScene.CreativeDistrict,StudioScene.TechnicalDistrict,StudioScene.FinishingDistrict,
            StudioScene.ProductionSound,StudioScene.SoundDesign,StudioScene.ColorSuite,StudioScene.LightingStage,StudioScene.Recording)
        for(scene in scenes) {
            val static=StudioRoomModels.build(scene.name)
            val animated=StudioRoomModels.build(scene.name,animated=true)
            assertTrue(scene.name,StaticModelPreview.read(static).triangles in 1..StaticModelPreview.MAX_TRIANGLES)
            assertTrue(animated.size < StaticModelPreview.MAX_BYTES)
            val b=ByteBuffer.wrap(animated).order(ByteOrder.LITTLE_ENDIAN)
            val jsonLength=b.getInt(12)
            val doc=JSONObject(String(animated,20,jsonLength,Charsets.UTF_8))
            val nodes=doc.getJSONArray("nodes")
            assertTrue(nodes.length()<=256)
            val animations=doc.getJSONArray("animations")
            assertEquals(1,animations.length())
            val clip=animations.getJSONObject(0)
            val samplers=clip.getJSONArray("samplers")
            val channels=clip.getJSONArray("channels")
            assertTrue(channels.length()>0)
            assertEquals(samplers.length(),channels.length())
            val accessors=doc.getJSONArray("accessors")
            val views=doc.getJSONArray("bufferViews")
            val binStart=28+jsonLength
            fun offset(index:Int):Int {
                val view=views.getJSONObject(accessors.getJSONObject(index).getInt("bufferView"))
                return binStart+view.optInt("byteOffset",0)
            }
            val touched=mutableSetOf<Int>()
            for(i in 0 until channels.length()) {
                val channel=channels.getJSONObject(i)
                val sampler=samplers.getJSONObject(channel.getInt("sampler"))
                val target=channel.getJSONObject("target")
                val node=target.getInt("node")
                assertTrue(touched.add(node))
                assertEquals("translation",target.getString("path"))
                val name=nodes.getJSONObject(node).getString("name")
                assertTrue(name, name.startsWith("Crew ") || name.contains("fader") || name.startsWith("Waveform") || name.startsWith("Scope"))
                val times=offset(sampler.getInt("input"))
                assertEquals(0f,b.getFloat(times),0f)
                assertEquals(4f,b.getFloat(times+16),0f)
                val values=offset(sampler.getInt("output"))
                for(axis in 0..2) {
                    assertEquals(b.getFloat(values+axis*4),b.getFloat(values+48+axis*4),.0001f)
                    assertEquals(nodes.getJSONObject(node).getJSONArray("translation").getDouble(axis).toFloat(),b.getFloat(values+axis*4),.0001f)
                }
                assertTrue((0..14).all { b.getFloat(values+it*4).isFinite() })
            }
            if(scene.craft==null) {
                assertEquals(14,channels.length())
                assertTrue((0 until nodes.length()).any { nodes.getJSONObject(it).getString("name")=="Pedestrian pavement" })
            }
        }
    }

    @Test fun creativeDistrictModelHasSixDistinctPickableBuildingsAndReturnRoutes() {
        val scenes = StudioScene.entries.filter { it.creative && it.craft != null }
        assertEquals(6, scenes.size)
        val glb = StudioRoomModels.build(StudioScene.CreativeDistrict.name)
        val buffer = ByteBuffer.wrap(glb).order(ByteOrder.LITTLE_ENDIAN)
        val jsonCount = buffer.getInt(12)
        val model = JSONObject(String(glb, 20, jsonCount, Charsets.UTF_8))
        val nodes = model.getJSONArray("nodes")
        assertTrue(model.getJSONArray("meshes").length() < nodes.length())
        val pickable = (0 until nodes.length()).map { nodes.getJSONObject(it).getString("name") }
        scenes.forEach { scene ->
            assertEquals(StudioScene.CreativeDistrict, scene.district)
            assertNotNull(districtRoofColor(scene))
            listOf("walls", "roof", "doorway").forEach { component ->
                val name = "${scene.name} $component"
                assertTrue(name, name in pickable)
                assertEquals(scene, campusBuildingForNode(name))
            }
        }
        assertEquals(StudioScene.Backlot, StudioScene.CameraDepot.district)
        val mesh = StaticModelPreview.read(glb)
        assertTrue(mesh.triangles in 1..StaticModelPreview.MAX_TRIANGLES)
        assertEquals(listOf(FilmCraft.MAKEUP), studioFacilitySearch("makeup salon", true))
        assertTrue(studioRoomDetail(StudioScene.ScriptStudio, "Story outline board")!!.startsWith("Story planning"))
        assertTrue(studioRoomDetail(StudioScene.CastingRoom, "Audition platform")!!.startsWith("Screen test"))
    }

    @Test fun allOwnedCampusRoomsEnterDirectlyButUnbuiltAndPlacementStillManage() {
        val owned = CraftAssets(levels = mapOf(
            FilmCraft.WRITING to mapOf(CraftAssetKind.FACILITY to CraftCapability.PROFESSIONAL),
            FilmCraft.SINGING to mapOf(CraftAssetKind.FACILITY to CraftCapability.BASIC)
        ))
        assertEquals(StudioScene.ScriptStudio, campusInteriorDestination(FilmCraft.WRITING, owned))
        assertNull(campusInteriorDestination(FilmCraft.WRITING, CraftAssets()))
        assertNull(campusInteriorDestination(FilmCraft.WRITING, owned, FilmCraft.CASTING))
        assertEquals(StudioScene.VocalBooth, campusInteriorDestination(FilmCraft.SINGING, owned))
        assertEquals(StudioScene.VocalBooth, studioSceneForCraft(FilmCraft.SINGING))
        val mappedCrafts = StudioScene.entries.mapNotNull { it.craft }
        assertEquals(FilmCraft.entries.toSet(), mappedCrafts.toSet())
        assertEquals(FilmCraft.entries.size, mappedCrafts.size)
        StudioScene.entries.filter { it.craft != null }.forEach { room ->
            val craft = requireNotNull(room.craft)
            val assets = CraftAssets(levels = mapOf(craft to mapOf(CraftAssetKind.FACILITY to CraftCapability.BASIC)))
            assertEquals(room, campusInteriorDestination(craft, assets))
        }
    }

    @Test fun technicalDistrictHasSevenPickableBuildingsAndNewRoomDetails() {
        val scenes = StudioScene.entries.filter { it.group == StudioDistrict.TECHNICAL && it.craft != null }
        assertEquals(7, scenes.size)
        val glb = StudioRoomModels.build(StudioScene.TechnicalDistrict.name)
        val buffer = ByteBuffer.wrap(glb).order(ByteOrder.LITTLE_ENDIAN)
        val model = JSONObject(String(glb, 20, buffer.getInt(12), Charsets.UTF_8))
        val nodes = model.getJSONArray("nodes")
        val names = (0 until nodes.length()).map { nodes.getJSONObject(it).getString("name") }
        scenes.forEach { scene ->
            assertEquals(StudioScene.TechnicalDistrict, scene.district)
            assertNotNull(districtRoofColor(scene))
            listOf("walls", "roof", "doorway").forEach { part ->
                val node = "${scene.name} $part"
                assertTrue(node, node in names)
                assertEquals(scene, campusBuildingForNode(node))
            }
        }
        assertTrue(StaticModelPreview.read(glb).triangles in 1..StaticModelPreview.MAX_TRIANGLES)
        assertEquals(listOf(FilmCraft.TRANSPORTATION), studioFacilitySearch("transport garage", true))
        assertTrue(studioRoomDetail(StudioScene.ArtStudio, "Concept sketch")!!.startsWith("Concept board"))
        assertTrue(studioRoomDetail(StudioScene.LocationOffice, "Map route marker")!!.startsWith("Location board"))
        assertTrue(studioRoomDetail(StudioScene.StuntGym, "Landing mat")!!.startsWith("Training area"))
        assertTrue(studioRoomDetail(StudioScene.DanceStudio, "Formation mark")!!.startsWith("Formation practice"))
        assertTrue(studioRoomDetail(StudioScene.PropsStore, "Prop shelf")!!.startsWith("Props inventory"))
        assertTrue(studioRoomDetail(StudioScene.PracticalWorkshop, "Rain rig support")!!.startsWith("Weather effects"))
        assertTrue(studioRoomDetail(StudioScene.TransportGarage, "Van body")!!.startsWith("Studio transport"))
    }

    @Test fun finishingDistrictHasSevenPickableBuildingsAndNewRoomDetails() {
        val scenes = StudioScene.entries.filter { it.group == StudioDistrict.FINISHING && it.craft != null }
        assertEquals(7, scenes.size)
        val glb = StudioRoomModels.build(StudioScene.FinishingDistrict.name)
        val buffer = ByteBuffer.wrap(glb).order(ByteOrder.LITTLE_ENDIAN)
        val model = JSONObject(String(glb, 20, buffer.getInt(12), Charsets.UTF_8))
        val nodes = model.getJSONArray("nodes")
        val names = (0 until nodes.length()).map { nodes.getJSONObject(it).getString("name") }
        scenes.forEach { scene ->
            assertEquals(StudioScene.FinishingDistrict, scene.district)
            assertNotNull(districtRoofColor(scene))
            listOf("walls", "roof", "doorway").forEach { part ->
                val node = "${scene.name} $part"
                assertTrue(node, node in names)
                assertEquals(scene, campusBuildingForNode(node))
            }
        }
        assertTrue(StaticModelPreview.read(glb).triangles in 1..StaticModelPreview.MAX_TRIANGLES)
        assertEquals(listOf(FilmCraft.COLOR_GRADING), studioFacilitySearch("color grading suite", true))
        val equipment = listOf(
            Triple(StudioScene.ProductionSound, "Field recorder", "Location recording"),
            Triple(StudioScene.SoundDesign, "Mix console", "Sound design desk"),
            Triple(StudioScene.DubbingBooth, "Dialogue screen", "Dubbing station"),
            Triple(StudioScene.ColorSuite, "Scope monitor", "Color grading station"),
            Triple(StudioScene.PublicityOffice, "Campaign board", "Campaign planning"),
            Triple(StudioScene.HairStudio, "Styling mirror", "Hair styling station"),
            Triple(StudioScene.VocalBooth, "Sheet music", "Vocal recording")
        )
        equipment.forEach { (scene, part, detail) ->
            val room = StudioRoomModels.build(scene.name)
            val json = JSONObject(String(room, 20, ByteBuffer.wrap(room).order(ByteOrder.LITTLE_ENDIAN).getInt(12), Charsets.UTF_8))
            val roomNodes = json.getJSONArray("nodes")
            assertTrue(part, (0 until roomNodes.length()).any { roomNodes.getJSONObject(it).getString("name") == part })
            assertTrue(studioRoomDetail(scene, part)!!.startsWith(detail))
        }
    }
}
