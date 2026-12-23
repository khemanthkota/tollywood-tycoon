package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.khemanthkota.tollywoodtycoon.R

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

/** Original, installed atlas; a CPU-sampled surface detail preserves individual building colors. */
internal object StudioRuntimeModels {
    private val cache=StudioModelByteCache(768*1024)
    private var tiles:Map<StudioSurfaceTile,FloatArray>?=null

    data class Loaded(val bytes:ByteArray,val detailed:Boolean)

    @Synchronized
    fun load(context:Context,scene:StudioScene,requestDetail:Boolean):Loaded {
        val assets=if(requestDetail) surfaceTiles(context) else emptyMap()
        val detailed=assets.isNotEmpty()
        val key="${scene.name}:${detailed}"
        cache.get(key)?.let { return Loaded(it,detailed) }
        val model=StudioRoomModels.build(scene.name,animated=true,surfaceTiles=assets)
        cache.put(key,model)
        return Loaded(model,detailed)
    }

    private fun surfaceTiles(context:Context):Map<StudioSurfaceTile,FloatArray> {
        tiles?.let { return it }
        return try {
            val atlas=BitmapFactory.decodeResource(context.resources,R.drawable.empire_campus_materials,
                BitmapFactory.Options().apply { inScaled=false }) ?: return emptyMap()
            val result=try {
                val w=atlas.width/2
                val h=atlas.height/2
                fun tile(index:Int):FloatArray {
                    val crop=Bitmap.createBitmap(atlas,index%2*w,index/2*h,w,h)
                    val scaled=Bitmap.createScaledBitmap(crop,STUDIO_SURFACE_GRID,STUDIO_SURFACE_GRID,true)
                    try {
                        val pixels=IntArray(STUDIO_SURFACE_GRID*STUDIO_SURFACE_GRID)
                        scaled.getPixels(pixels,0,STUDIO_SURFACE_GRID,0,0,STUDIO_SURFACE_GRID,STUDIO_SURFACE_GRID)
                        return FloatArray(pixels.size) { studioSurfaceShade(pixels[it]) }
                    } finally {
                        if(scaled!==crop) scaled.recycle()
                        if(crop!==atlas) crop.recycle()
                    }
                }
                val grass=tile(0); val asphalt=tile(1); val wall=tile(2); val roof=tile(3)
                mapOf(StudioSurfaceTile.GRASS to grass,StudioSurfaceTile.ASPHALT to asphalt,
                    StudioSurfaceTile.WALL to wall,StudioSurfaceTile.ROOF to roof,StudioSurfaceTile.FLOOR to asphalt)
            } finally { atlas.recycle() }
            result.also { tiles=it }
        } catch(error:Exception) {
            Log.w("EmpireStudio3D","Surface atlas unavailable; using plain materials",error)
            emptyMap()
        }
    }
}
