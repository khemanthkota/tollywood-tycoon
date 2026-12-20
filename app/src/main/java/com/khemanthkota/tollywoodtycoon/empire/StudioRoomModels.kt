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
