package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.khemanthkota.tollywoodtycoon.R
import java.io.ByteArrayOutputStream

/** Byte-weighted cache; never retains native Filament objects, activities, or unbounded room data. */
internal class StudioModelByteCache(private val budget:Int) {
    private val entries=LinkedHashMap<String,ByteArray>(8,.75f,true)
    internal var bytes:Int=0
        private set
    fun get(key:String):ByteArray?=entries[key]
    fun put(key:String,value:ByteArray) {
        entries.remove(key)?.let { bytes-=it.size }
        if(value.size>budget) return
        while(bytes+value.size>budget && entries.isNotEmpty()) {
            val oldest=entries.entries.iterator()
            bytes-=oldest.next().value.size
            oldest.remove()
        }
        entries[key]=value
        bytes+=value.size
    }
}

/** Original, installed atlas; a grayscale detail modulation preserves individual building colors. */
internal object StudioRuntimeModels {
    private val cache=StudioModelByteCache(768*1024)
    private var tiles:Map<StudioTextureTile,ByteArray>?=null

    data class Loaded(val bytes:ByteArray,val textured:Boolean)

    @Synchronized
    fun load(context:Context,scene:StudioScene,requestTextures:Boolean):Loaded {
        val assets=if(requestTextures) textureTiles(context) else emptyMap()
        val textured=assets.isNotEmpty()
        val key="${scene.name}:${textured}"
        cache.get(key)?.let { return Loaded(it,textured) }
        val model=StudioRoomModels.build(scene.name,animated=true,textureTiles=assets)
        cache.put(key,model)
        return Loaded(model,textured)
    }

    private fun textureTiles(context:Context):Map<StudioTextureTile,ByteArray> {
        tiles?.let { return it }
        return try {
            val atlas=BitmapFactory.decodeResource(context.resources,R.drawable.empire_campus_materials,
                BitmapFactory.Options().apply { inScaled=false }) ?: return emptyMap()
            val result=try {
                val w=atlas.width/2
                val h=atlas.height/2
                fun tile(index:Int):ByteArray {
                    val crop=Bitmap.createBitmap(atlas,index%2*w,index/2*h,w,h)
                    val scaled=Bitmap.createScaledBitmap(crop,128,128,true)
                    try {
                        val pixels=IntArray(128*128)
                        scaled.getPixels(pixels,0,128,0,0,128,128)
                        for(i in pixels.indices) {
                            val rgb=pixels[i]
                            val luma=((rgb shr 16 and 255)*54+(rgb shr 8 and 255)*183+(rgb and 255)*19)/256
                            val shade=155 + luma*100/255
                            pixels[i]=(0xff000000.toInt()) or (shade shl 16) or (shade shl 8) or shade
                        }
                        val detail=Bitmap.createBitmap(pixels,128,128,Bitmap.Config.ARGB_8888)
                        try {
                            val out=ByteArrayOutputStream()
                            check(detail.compress(Bitmap.CompressFormat.PNG,100,out))
                            return out.toByteArray()
                        } finally { detail.recycle() }
                    } finally {
                        if(scaled!==crop) scaled.recycle()
                        if(crop!==atlas) crop.recycle()
                    }
                }
                val grass=tile(0); val asphalt=tile(1); val wall=tile(2); val roof=tile(3)
                mapOf(StudioTextureTile.GRASS to grass,StudioTextureTile.ASPHALT to asphalt,
                    StudioTextureTile.WALL to wall,StudioTextureTile.ROOF to roof,StudioTextureTile.FLOOR to asphalt)
            } finally { atlas.recycle() }
            result.also { tiles=it }
        } catch(error:Exception) {
            Log.w("EmpireStudio3D","Texture atlas unavailable; using plain materials",error)
            emptyMap()
        }
    }
}
