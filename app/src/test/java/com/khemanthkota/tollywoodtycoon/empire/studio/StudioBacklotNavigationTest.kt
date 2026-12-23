package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import com.khemanthkota.tollywoodtycoon.content.StaticModelPreview
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.json.JSONObject

class StudioBacklotNavigationTest {
    @Test fun orbitEasesBothDirectionsAndSnapsWhenMotionReduced() {
        for(hz in listOf(30,60,120)) {
            for(target in listOf(-96,48,144)) {
                var position=0
                for(frame in 1..hz) {
                    val next=studioOrbitFrame(position,target,1f/hz,true)
                    assertTrue(next in minOf(position,target)..maxOf(position,target))
                    if(frame==1) assertNotEquals(target,next)
                    position=next
                }
                assertEquals(target,position)
            }
        }
        assertEquals(48,studioOrbitFrame(0,48,0f,false))
        assertEquals(0,studioOrbitFrame(0,48,0f,true))
        assertEquals(1,studioOrbitFrame(0,1,1f/60f,true))
        assertEquals(0,studioOrbitFrame(1,0,1f/60f,true))
    }

    @Test fun settledStillScenesUseLowerCapWithoutSlowingInputOrLoading() {
        val smooth=StudioFrameRate.SMOOTH
        val battery=StudioFrameRate.BATTERY
        assertEquals(battery,studioEffectiveFrameRate(smooth,true,false,false))
        assertEquals(smooth,studioEffectiveFrameRate(smooth,false,false,false))
        assertEquals(smooth,studioEffectiveFrameRate(smooth,true,true,false))
        assertEquals(smooth,studioEffectiveFrameRate(smooth,true,false,true))
        assertEquals(battery,studioEffectiveFrameRate(battery,true,true,true))
    }

    @Test fun framePacerTargets30Or60AcrossCommonRefreshRates() {
        for(hz in listOf(60,90,120)) for(rate in StudioFrameRate.entries) {
            val pacer = StudioFramePacer()
            val rendered = (0 until hz*5).count { tick ->
                val jitter = if(tick % 2 == 0) 0L else 400_000L
                pacer.shouldRender(tick*1_000_000_000L/hz+jitter,rate)
            }
            assertEquals("display=$hz target=${rate.fps}",rate.fps*5.toDouble(),rendered.toDouble(),1.0)
        }
    }

    @Test fun framePacerSwitchesAndDoesNotCatchUpInBursts() {
        val pacer = StudioFramePacer()
        assertTrue(pacer.shouldRender(0,StudioFrameRate.BATTERY))
        assertFalse(pacer.shouldRender(10_000_000,StudioFrameRate.BATTERY))
        assertTrue(pacer.shouldRender(10_000_000,StudioFrameRate.SMOOTH))
        assertFalse(pacer.shouldRender(11_000_000,StudioFrameRate.SMOOTH))
        assertTrue(pacer.shouldRender(2_000_000_000,StudioFrameRate.SMOOTH))
        assertFalse(pacer.shouldRender(2_001_000_000,StudioFrameRate.SMOOTH))
        pacer.reset()
        assertTrue(pacer.shouldRender(2_002_000_000,StudioFrameRate.SMOOTH))
    }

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

    @Test fun cameraPresetsGiveDistinctViewsAndZoomConvergesWithoutOvershoot() {
        for(scene in StudioScene.entries) {
            val poses=StudioCameraPreset.entries.map { studioCameraPose(scene,it) }
            assertEquals(3,poses.toSet().size)
            assertTrue(poses.all { it.eye.y>it.target.y && it.eye.z>it.target.z })
            assertTrue(poses[1].eye.y<poses[0].eye.y)
            assertTrue(poses[2].eye.z<poses[0].eye.z)
        }
        var step=0f
        repeat(60) {
            val next=studioZoomFrame(step,4f,1f/60f,true)
            assertTrue(next in step..4f)
            step=next
        }
        assertEquals(4f,step,.02f)
        assertEquals(-4f,studioZoomFrame(4f,-4f,0f,false),0f)
        assertEquals(0f,studioZoomFrame(0f,4f,0f,true),0f)
    }

    @Test fun roomMaterialsDistinguishGlassMetalAndEmissiveDisplays() {
        val data=StudioRoomModels.build(StudioScene.FinishingDistrict.name)
        val doc=JSONObject(String(data,20,ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt(12),Charsets.UTF_8))
        val nodes=doc.getJSONArray("nodes")
        val meshes=doc.getJSONArray("meshes")
        val materials=doc.getJSONArray("materials")
        fun material(name:String):JSONObject {
            val node=(0 until nodes.length()).map { nodes.getJSONObject(it) }.first { it.getString("name").contains(name) }
            val mesh=meshes.getJSONObject(node.getInt("mesh"))
            return materials.getJSONObject(mesh.getJSONArray("primitives").getJSONObject(0).getInt("material"))
        }
        val glass=material("front window").getJSONObject("pbrMetallicRoughness")
        val walls=material(" walls").getJSONObject("pbrMetallicRoughness")
        assertTrue(glass.getDouble("roughnessFactor")<walls.getDouble("roughnessFactor"))
        val lamp=material("Street lamp housing").getJSONArray("emissiveFactor")
        assertTrue(lamp.getDouble(0)>0.0)
        assertTrue(!material(" walls").has("emissiveFactor"))
        assertTrue(StaticModelPreview.read(data).triangles>0)
        val room=StudioRoomModels.build(StudioScene.ProductionSound.name)
        val roomDoc=JSONObject(String(room,20,ByteBuffer.wrap(room).order(ByteOrder.LITTLE_ENDIAN).getInt(12),Charsets.UTF_8))
        val finishes=roomDoc.getJSONArray("materials")
        assertTrue((0 until finishes.length()).any {
            finishes.getJSONObject(it).getJSONObject("pbrMetallicRoughness").getDouble("metallicFactor")>.5
        })
        assertTrue((0 until finishes.length()).any { finishes.getJSONObject(it).has("emissiveFactor") })
    }

    @Test fun architecturalDetailsAndPracticalLightsPreserveGeometryAndPicking() {
        val scenes=StudioScene.entries.filter { it.generatedRoom || (it.craft==null && it!=StudioScene.Backlot) }
        for(scene in scenes) {
            val raw=StudioRoomModels.build(scene.name)
            val doc=JSONObject(String(raw,20,ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).getInt(12),Charsets.UTF_8))
            val nodes=doc.getJSONArray("nodes")
            val meshes=doc.getJSONArray("meshes")
            val materials=doc.getJSONArray("materials")
            val named=(0 until nodes.length()).map { nodes.getJSONObject(it) }
            fun material(node:JSONObject):JSONObject {
                val primitive=meshes.getJSONObject(node.getInt("mesh")).getJSONArray("primitives").getJSONObject(0)
                return materials.getJSONObject(primitive.getInt("material"))
            }
            if(scene.craft==null) {
                val facilities=StudioScene.entries.filter { it.craft!=null && it.district==scene }
                for(facility in facilities) {
                    val light=named.single { it.getString("name")=="${facility.name} entry light" }
                    val vent=named.single { it.getString("name")=="${facility.name} roof vent" }
                    assertTrue(material(light).has("emissiveFactor"))
                    assertTrue(material(vent).getJSONObject("pbrMetallicRoughness").getDouble("metallicFactor")>.5)
                    assertEquals(facility,campusBuildingForNode(light.getString("name")))
                    assertEquals(facility,campusBuildingForNode(vent.getString("name")))
                }
                val facadeColors=named.filter { it.getString("name").endsWith(" walls") }.map {
                    material(it).getJSONObject("pbrMetallicRoughness").getJSONArray("baseColorFactor").toString()
                }.toSet()
                assertTrue(facadeColors.size>=5)
            } else {
                val diffusers=named.filter { it.getString("name")=="Interior wall light diffuser" }
                assertEquals(2,diffusers.size)
                assertTrue(diffusers.all { material(it).has("emissiveFactor") })
                assertNull(studioRoomDetail(scene,"Interior wall light diffuser"))
                assertNull(studioRoomDetail(scene,"Interior upper wall trim"))
            }
            assertTrue(scene.name,nodes.length()<=256)
            assertTrue(scene.name,StaticModelPreview.read(raw).triangles in 1..StaticModelPreview.MAX_TRIANGLES)
        }
    }

    @Test fun ambientActivityUsesValidLoopingArticulatedTracksAndKeepsStaticGeometry() {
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
            val touched=mutableSetOf<Pair<Int,String>>()
            for(i in 0 until channels.length()) {
                val channel=channels.getJSONObject(i)
                val sampler=samplers.getJSONObject(channel.getInt("sampler"))
                val target=channel.getJSONObject("target")
                val node=target.getInt("node")
                val path=target.getString("path")
                assertTrue(touched.add(node to path))
                assertTrue(path=="translation" || path=="rotation")
                val name=nodes.getJSONObject(node).getString("name")
                assertTrue(name, name.startsWith("Crew ") || name.startsWith("Utility cart ") || name=="Tree canopy" || name.contains("fader") || name.startsWith("Waveform") || name.startsWith("Scope"))
                val times=offset(sampler.getInt("input"))
                val count=accessors.getJSONObject(sampler.getInt("input")).getInt("count")
                assertEquals(33,count)
                assertEquals(0f,b.getFloat(times),0f)
                assertEquals(4f,b.getFloat(times+(count-1)*4),0f)
                val values=offset(sampler.getInt("output"))
                val components=if(path=="rotation") 4 else 3
                for(axis in 0 until components) {
                    assertEquals(b.getFloat(values+axis*4),b.getFloat(values+((count-1)*components+axis)*4),.0001f)
                    assertEquals(nodes.getJSONObject(node).getJSONArray(path).getDouble(axis).toFloat(),b.getFloat(values+axis*4),.0001f)
                }
                assertTrue((0 until count*components).all { b.getFloat(values+it*4).isFinite() })
                if(path=="rotation") for(frame in 0 until count) {
                    val norm=(0..3).sumOf { axis -> b.getFloat(values+(frame*4+axis)*4).toDouble().let { it*it } }
                    assertEquals(1.0,norm,.0001)
                }
                if(name.startsWith("Utility cart ") && path=="translation") {
                    val first=b.getFloat(values)
                    val midpoint=values+(count/2)*components*4
                    assertEquals(name,first+3.6f,b.getFloat(midpoint),.0001f)
                    // All parts travel together along the road without bobbing or entering the pavement.
                    for(frame in 0 until count) {
                        val at=values+frame*components*4
                        assertEquals(first+(1.8*(1-kotlin.math.cos(2*Math.PI*frame/(count-1)))).toFloat(),b.getFloat(at),.0001f)
                        assertEquals(b.getFloat(values+4),b.getFloat(at+4),.0001f)
                        assertEquals(b.getFloat(values+8),b.getFloat(at+8),.0001f)
                        assertTrue(kotlin.math.abs(b.getFloat(at+8))<1.1f)
                    }
                }
                if(name.startsWith("Utility cart wheel") && path=="rotation") {
                    val first=(0..3).map { b.getFloat(values+it*4) }
                    val second=(0..3).map { b.getFloat(values+16+it*4) }
                    assertTrue(first.zip(second).any { (a,z) -> kotlin.math.abs(a-z)>.001f })
                }
                if(name=="Tree canopy" && path=="translation") {
                    val sway=b.getFloat(values+(count/4)*12)-b.getFloat(values)
                    assertEquals(.04f,kotlin.math.abs(sway),.0001f)
                }
                if(path=="translation" && name.endsWith(" shoe")) for(frame in 0 until count) {
                    assertTrue(b.getFloat(values+(frame*3+1)*4)>=.139f)
                }
            }
            if(scene.craft==null) {
                fun countTracks(prefix:String,path:String)=touched.count { (node,kind) ->
                    kind==path && nodes.getJSONObject(node).getString("name").startsWith(prefix)
                }
                assertEquals(36,countTracks("Crew ","translation"))
                assertEquals(36,countTracks("Crew ","rotation"))
                assertEquals(13,countTracks("Utility cart ","translation"))
                assertEquals(8,countTracks("Utility cart wheel","rotation"))
                assertEquals(4,countTracks("Tree canopy","translation"))
                val names=(0 until nodes.length()).map { nodes.getJSONObject(it).getString("name") }
                assertEquals(4,names.count { it.startsWith("Crew ") && it.endsWith(" hand") })
                assertEquals(2,names.count { it=="Crew ID badge" })
                assertNull(campusBuildingForNode("Utility cart chassis"))
                assertNull(campusBuildingForNode("Crew ID badge"))
                assertTrue(touched.any { it.second=="rotation" })
                assertTrue((0 until nodes.length()).any { nodes.getJSONObject(it).getString("name")=="Pedestrian pavement" })
            }
        }
    }

    @Test fun bakedMaterialDetailUsesBoundedVertexColorsWithoutTextures() {
        assertEquals(.72f,studioSurfaceShade(0xff000000.toInt()),.00001f)
        assertEquals(1f,studioSurfaceShade(0xffffffff.toInt()),.00001f)
        assertEquals(studioSurfaceShade(0x007799aa),studioSurfaceShade(0xff7799aa.toInt()),0f)
        val samples=FloatArray(STUDIO_SURFACE_GRID*STUDIO_SURFACE_GRID) { .72f+.28f*it/15f }
        val tiles=StudioSurfaceTile.entries.associateWith { samples }
        for(scene in listOf(StudioScene.CreativeDistrict,StudioScene.TechnicalDistrict,StudioScene.FinishingDistrict,StudioScene.ProductionSound)) {
            val data=StudioRoomModels.build(scene.name,animated=true,surfaceTiles=tiles)
            val b=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
            val jsonSize=b.getInt(12)
            val doc=JSONObject(String(data,20,jsonSize,Charsets.UTF_8))
            for(key in listOf("images","textures","samplers")) assertFalse(doc.has(key))
            val views=doc.getJSONArray("bufferViews")
            val accessors=doc.getJSONArray("accessors")
            val binStart=28+jsonSize
            val materials=doc.getJSONArray("materials")
            val meshes=doc.getJSONArray("meshes")
            val nodes=doc.getJSONArray("nodes")
            val colorIndices=mutableSetOf<Int>()
            var triangles=0
            for(i in 0 until nodes.length()) {
                val primitive=meshes.getJSONObject(nodes.getJSONObject(i).getInt("mesh")).getJSONArray("primitives").getJSONObject(0)
                val material=materials.getJSONObject(primitive.getInt("material")).getJSONObject("pbrMetallicRoughness")
                assertFalse(material.has("baseColorTexture"))
                val attributes=primitive.getJSONObject("attributes")
                val positions=accessors.getJSONObject(attributes.getInt("POSITION")).getInt("count")
                triangles+=positions/3
                if(attributes.has("COLOR_0")) {
                    val colorIndex=attributes.getInt("COLOR_0")
                    colorIndices.add(colorIndex)
                    val color=accessors.getJSONObject(colorIndex)
                    assertEquals("VEC3",color.getString("type"))
                    assertEquals(positions,color.getInt("count"))
                    assertEquals(6*6*(STUDIO_SURFACE_GRID-1)*(STUDIO_SURFACE_GRID-1),positions)
                    val view=views.getJSONObject(color.getInt("bufferView"))
                    assertEquals(0,view.getInt("byteOffset")%4)
                    assertEquals(positions*12,view.getInt("byteLength"))
                    val offset=binStart+view.getInt("byteOffset")
                    val values=(0 until positions*3).map { b.getFloat(offset+it*4) }
                    assertTrue(values.all { it.isFinite() && it in .72f..1f })
                    assertTrue(values.distinct().size>1)
                }
            }
            assertEquals(if(scene.craft==null) 5 else 2,colorIndices.size)
            assertTrue(scene.name, triangles<=8_000)
            assertEquals(data.size-binStart,doc.getJSONArray("buffers").getJSONObject(0).getInt("byteLength"))
            assertTrue(data.size<StaticModelPreview.MAX_BYTES)
            assertTrue(StaticModelPreview.read(StudioRoomModels.build(scene.name)).triangles>0)
        }
    }

    @Test fun runtimeModelCacheUsesBoundedLeastRecentlyUsedBytes() {
        val cache=StudioModelByteCache(100)
        cache.put("a",ByteArray(45)); cache.put("b",ByteArray(45))
        assertNotNull(cache.get("a"))
        cache.put("c",ByteArray(45))
        assertNull(cache.get("b"))
        assertNotNull(cache.get("a"))
        assertEquals(90,cache.bytes)
        cache.put("oversize",ByteArray(101))
        assertNull(cache.get("oversize"))
        assertEquals(90,cache.bytes)
        cache.put("a",ByteArray(10))
        assertEquals(55,cache.bytes)
    }

    @Test fun roundedCharactersAndEquipmentUseSharedCurvedMeshes() {
        for(scene in listOf(StudioScene.CreativeDistrict,StudioScene.CameraDepot,StudioScene.ProductionSound)) {
            val data=StudioRoomModels.build(scene.name)
            val model=JSONObject(String(data,20,ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt(12),Charsets.UTF_8))
            val nodes=model.getJSONArray("nodes")
            val meshes=model.getJSONArray("meshes")
            val accessors=model.getJSONArray("accessors")
            val prefix=when(scene) {
                StudioScene.CreativeDistrict -> "Crew head"
                StudioScene.CameraDepot -> "Camera lens"
                else -> "Boom microphone"
            }
            val node=(0 until nodes.length()).map { nodes.getJSONObject(it) }.first { it.getString("name")==prefix }
            val attributes=meshes.getJSONObject(node.getInt("mesh")).getJSONArray("primitives").getJSONObject(0).getJSONObject("attributes")
            assertTrue(accessors.getJSONObject(attributes.getInt("POSITION")).getInt("count")>36)
            assertTrue(StaticModelPreview.read(data).triangles<=StaticModelPreview.MAX_TRIANGLES)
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
