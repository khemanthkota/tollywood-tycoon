package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Lightweight procedural GLB rooms, with named equipment for picking. */
internal object StudioRoomModels {
    private data class Part(val name:String,val x:Double,val y:Double,val z:Double,val w:Double,val h:Double,val d:Double,val color:Int)
    fun build(room:String):ByteArray {
        val parts=mutableListOf<Part>()
        fun box(n:String,x:Number,y:Number,z:Number,w:Number,h:Number,d:Number,c:Int) {
            parts.add(Part(n,x.toDouble(),y.toDouble(),z.toDouble(),w.toDouble(),h.toDouble(),d.toDouble(),c))
        }
        box("Floor",0,-.1,0,7,.2,6,0x555B65)
        box("Rear wall",0,1.6,-3,7,3.2,.15,0x333D4C)
        box("Side wall",-3.5,1.6,0,.15,3.2,6,0x444D59)
        when(room) {
            "Recording" -> {
                for(i in 0..7) box("Acoustic panel $i",-2.8+i*.8,1.8,-2.86,.55,2,.12,0x796451)
                box("Mixing desk",0,.85,.8,2.8,.18,1.2,0x242933)
                for(i in 0..11) box("Mixer fader $i",-1.2+i*.21,.97,.8,.08,.06,.45,0xB8C5CD)
                for(x in listOf(-1.2,1.2)) box("Studio speaker",x,1.45,-.1,.45,.65,.4,0x20242A)
                box("Microphone stand",1.8,.8,-1.7,.06,1.6,.06,0xA7ADB5)
                box("Microphone",1.8,1.65,-1.7,.16,.3,.16,0xC4B59A)
            }
            "Wardrobe" -> {
                box("Wardrobe rack",-1.8,1.8,-1.8,2.6,.08,.08,0xB7B7B7)
                for(i in 0..7) box("Costume $i",-2.9+i*.3,1.05,-1.8,.23,1.35,.45,listOf(0xAA4F49,0x397D88,0xD6AB59,0x665588)[i%4])
                box("Fitting mirror",2,1.55,-2.8,1.3,2.2,.12,0xB5D0DB)
                box("Sewing table",1,.85,.8,2,.16,1,0xB28C68)
                box("Sewing machine",1,1.12,.8,.55,.4,.3,0xE4DFD0)
            }
            "Effects" -> {
                for(i in 0..2) {
                    val x=-2.2+i*2.2
                    box("VFX desk $i",x,.85,-1.1,1.8,.15,1,0x655548)
                    box("VFX monitor $i",x,1.5,-1.5,1.3,.75,.12,0x3A88A4)
                    box("Keyboard $i",x,.96,-.9,.65,.06,.25,0x252933)
                }
                box("Render rack",2.6,1.2,1.5,.7,2.4,.8,0x252A35)
                for(i in 0..8) box("Render server $i",2.6,.25+i*.23,1.94,.6,.12,.06,0x548DA2)
            }
            "CameraDepot" -> {
                // Equipment racks and a camera inspection bench. Shared cube geometry keeps the model small.
                for (side in listOf(-1,1)) {
                    val x = side * 2.35
                    for (tier in 0..2) {
                        val y = .35 + tier * .78
                        box("Equipment shelf $side $tier",x,y,-2.0,1.9,.10,.85,0x53616A)
                        for (item in 0..2) {
                            val cx = x-.59+item*.59
                            box("Camera case $side $tier $item",cx,y+.29,-1.91,.51,.45,.64,0x292D33)
                            box("Case latch $side $tier $item",cx,y+.30,-1.575,.23,.08,.04,0xC6A86F)
                        }
                    }
                    for (corner in listOf(-1,1)) box("Equipment shelf upright",x+corner*.9,1.2,-2.0,.095,2.4,.9,0x47535A)
                }
                box("Inspection bench",0,.88,.4,2.5,.14,1.25,0x84664D)
                for (x in listOf(-1.1,1.1)) box("Inspection bench leg",x,.43,.4,.13,.86,1.05,0x46535F)
                box("Camera body",0,1.18,.4,.58,.45,.52,0x222832)
                box("Camera lens",0,1.18,.78,.37,.34,.32,0x444E58)
                box("Camera lens glass",0,1.18,.96,.27,.27,.04,0x4B9FB0)
                box("Camera monitor",0,1.54,.28,.47,.25,.08,0x63A6B7)
            }
            "ProductionOffice" -> {
                box("Planning board",0,1.85,-2.87,5.6,1.55,.11,0xC6CBC1)
                for (row in 0..2) for (col in 0..5)
                    box("Schedule card $row $col",-2.12+col*.84,1.36+row*.46,-2.79,.64,.30,.04,
                        listOf(0xC58057,0x547FA2,0xBBA35F)[(row+col)%3])
                box("Meeting table",0,.84,.36,3.7,.16,1.25,0x84614A)
                for (x in listOf(-1.5,1.5)) box("Meeting table support",x,.4,.36,.21,.8,1.05,0x46505A)
                for (x in listOf(-1.3,0.0,1.3)) {
                    box("Meeting chair seat",x,.47,1.44,.55,.14,.55,0x3E576A)
                    box("Meeting chair back",x,.88,1.69,.55,.75,.12,0x3E576A)
                    box("Chair base",x,.22,1.44,.14,.44,.14,0x505A60)
                }
                box("Script folder",-1.1,.95,.34,.54,.08,.43,0xB3C4C6)
                box("Budget laptop",.8,.95,.34,.52,.09,.43,0x373D44)
                box("Budget laptop screen",.8,1.22,.14,.50,.42,.08,0x508D9F)
            }
            "SetWorkshop" -> {
                box("Timber rack",-2.4,1.0,-2.25,1.3,2.0,.66,0x666C70)
                for (i in 0..6) box("Timber stock $i",-2.88+i*.16,1.0,-1.87,.12,1.85,.12,0xAF865D)
                box("Fabrication bench",0,.88,.30,3.4,.16,1.30,0x896D52)
                for (x in listOf(-1.45,1.45)) box("Bench support",x,.44,.30,.17,.88,1.15,0x505C62)
                box("Bench vise",-1.25,1.14,.69,.43,.37,.34,0x4B6071)
                box("Painted set panel",1.6,1.4,-2.4,2.7,2.8,.16,0xBAC3C0)
                for (x in listOf(.45,1.6,2.75)) box("Set frame beam",x,1.4,-2.24,.12,2.7,.13,0xAC8157)
                box("Set frame crossbar",1.6,1.8,-2.24,2.5,.13,.13,0xAC8157)
                for (i in 0..3) {
                    box("Paint container $i",-1.2+i*.34,.99,.06,.24,.18,.24,
                        listOf(0xD5A263,0x527F9F,0x812D35,0x6B9064)[i])
                }
                box("Material cart",2.40,.48,1.28,1.0,.16,.62,0x6E7A80)
                for(x in listOf(2.02,2.78)) box("Cart wheel",x,.19,1.28,.23,.25,.54,0x262C32)
            }
            "Distribution" -> {
                for (i in 0..2) {
                    val x = -2.15 + i * 2.15
                    box("Campaign display frame $i",x,1.85,-2.86,1.8,1.55,.12,0x252E39)
                    box("Campaign display $i",x,1.85,-2.78,1.62,1.35,.05,
                        listOf(0xA56E46,0x487C9F,0x866E9E)[i])
                    for (bar in 0..2) box("Campaign display strip $i $bar",x,1.42+bar*.32,-2.74,
                        1.1-bar*.20,.10,.035,0xD6C9AB)
                }
                box("Booking desk",0,.85,.45,3.5,.15,1.20,0x77583E)
                for (x in listOf(-1.45,1.45)) box("Booking desk pedestal",x,.42,.45,.38,.84,.92,0x414B55)
                for (x in listOf(-.82,.82)) {
                    box("Booking terminal",x,1.28,.18,.82,.62,.11,0x303845)
                    box("Booking terminal screen",x,1.28,.25,.72,.51,.04,0x4E91A6)
                    box("Booking keyboard",x,.97,.67,.65,.05,.29,0x242B32)
                }
                box("Delivery cases",2.4,.48,1.45,.95,.95,.73,0x343D48)
                box("Delivery case latch",2.4,.54,1.84,.24,.12,.05,0xB7A47C)
            }
            else -> error("Unknown studio room")
        }
        // Shared cube geometry, outward-facing triangles with flat normals.
        val faces=arrayOf(
            floatArrayOf(1f,0f,0f, 1f,-1f,-1f, 1f,1f,-1f, 1f,1f,1f, 1f,-1f,1f),
            floatArrayOf(-1f,0f,0f, -1f,-1f,1f, -1f,1f,1f, -1f,1f,-1f, -1f,-1f,-1f),
            floatArrayOf(0f,1f,0f, -1f,1f,-1f, -1f,1f,1f, 1f,1f,1f, 1f,1f,-1f),
            floatArrayOf(0f,-1f,0f, -1f,-1f,1f, -1f,-1f,-1f, 1f,-1f,-1f, 1f,-1f,1f),
            floatArrayOf(0f,0f,1f, -1f,-1f,1f, 1f,-1f,1f, 1f,1f,1f, -1f,1f,1f),
            floatArrayOf(0f,0f,-1f, 1f,-1f,-1f, -1f,-1f,-1f, -1f,1f,-1f, 1f,1f,-1f))
        val bin=ByteBuffer.allocate(36*24).order(ByteOrder.LITTLE_ENDIAN)
        for(f in faces) for(i in intArrayOf(0,1,2,0,2,3)) {
            repeat(3){bin.putFloat(f[3+i*3+it]/2)}
            repeat(3){bin.putFloat(f[it])}
        }
        val materials=JSONArray(); val meshes=JSONArray(); val nodes=JSONArray(); val ids=JSONArray()
        for((i,p) in parts.withIndex()){
            val rgb=JSONArray(listOf((p.color shr 16 and 255)/255.0,(p.color shr 8 and 255)/255.0,(p.color and 255)/255.0,1.0))
            materials.put(JSONObject().put("pbrMetallicRoughness",JSONObject().put("baseColorFactor",rgb).put("metallicFactor",0).put("roughnessFactor",.75)))
            meshes.put(JSONObject().put("primitives",JSONArray().put(JSONObject().put("attributes",JSONObject().put("POSITION",0).put("NORMAL",1)).put("material",i))))
            nodes.put(JSONObject().put("name",p.name).put("mesh",i).put("translation",JSONArray(listOf(p.x,p.y,p.z))).put("scale",JSONArray(listOf(p.w,p.h,p.d))))
            ids.put(i)
        }
        val accessors=JSONArray().put(JSONObject().put("bufferView",0).put("componentType",5126).put("count",36).put("type","VEC3").put("min",JSONArray(listOf(-.5,-.5,-.5))).put("max",JSONArray(listOf(.5,.5,.5))))
            .put(JSONObject().put("bufferView",0).put("byteOffset",12).put("componentType",5126).put("count",36).put("type","VEC3"))
        val json=JSONObject().put("asset",JSONObject().put("version","2.0")).put("scene",0)
            .put("scenes",JSONArray().put(JSONObject().put("nodes",ids))).put("nodes",nodes).put("meshes",meshes).put("materials",materials)
            .put("buffers",JSONArray().put(JSONObject().put("byteLength",bin.capacity())))
            .put("bufferViews",JSONArray().put(JSONObject().put("buffer",0).put("byteLength",bin.capacity()).put("byteStride",24).put("target",34962))).put("accessors",accessors)
        val raw=json.toString().toByteArray(Charsets.UTF_8)
        val padded=(raw.size+3)/4*4
        return ByteBuffer.allocate(28+padded+bin.capacity()).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x46546C67).putInt(2).putInt(28+padded+bin.capacity()).putInt(padded).putInt(0x4E4F534A)
            .put(raw).apply{repeat(padded-raw.size){put(32.toByte())}}.putInt(bin.capacity()).putInt(0x004E4942).put(bin.array()).array()
    }
}


/** Equipment descriptions are informational; tapping a model never changes the studio ledger. */
internal fun studioRoomDetail(scene: StudioScene, name: String): String? {
    if (name.isBlank() || name in listOf("Floor", "Rear wall", "Side wall")) return null
    return when (scene) {
        StudioScene.CameraDepot -> when {
            name.startsWith("Camera case") || name.startsWith("Equipment shelf") || name.startsWith("Case latch") -> "Equipment storage · keeps cameras and accessories ready for shoots."
            name.startsWith("Camera ") || name.startsWith("Inspection bench") -> "Camera inspection · checks equipment before production."
            else -> name
        }
        StudioScene.ProductionOffice -> when {
            name.startsWith("Planning board") || name.startsWith("Schedule card") -> "Production schedule · coordinates cast, crews and shooting days."
            name.startsWith("Budget laptop") -> "Budget station · tracks planned and committed spending."
            name.startsWith("Script folder") -> "Script folder · keeps production documents together."
            else -> name
        }
        StudioScene.SetWorkshop -> when {
            name.startsWith("Timber") || name.startsWith("Material cart") -> "Material storage · prepares stock for the set."
            name.startsWith("Set frame") || name.startsWith("Painted set") || name.startsWith("Paint container") -> "Set fabrication · builds and finishes scenery."
            name.startsWith("Fabrication bench") || name.startsWith("Bench") -> "Workshop station · assembles set pieces."
            else -> name
        }
        StudioScene.Distribution -> when {
            name.startsWith("Campaign display") -> "Publicity board · reviews release campaign materials."
            name.startsWith("Booking") -> "Distribution desk · coordinates cinema bookings."
            name.startsWith("Delivery") -> "Delivery storage · prepares release materials."
            else -> name
        }
        else -> name
    }
}
