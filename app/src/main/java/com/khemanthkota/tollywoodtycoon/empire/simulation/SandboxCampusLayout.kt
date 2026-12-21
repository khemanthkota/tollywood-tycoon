package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.round

/** Sandbox layout only. The career campus and its fixed infrastructure never change. */
internal data class SandboxPlot(val x:Float,val z:Float)
internal data class SandboxCampusLayout(val overrides:Map<FilmCraft,SandboxPlot> = emptyMap()) {
    fun plot(craft:FilmCraft):SandboxPlot = overrides[craft] ?: campusFacilities.first { it.craft==craft }.let { SandboxPlot(it.x,it.z) }
    fun facilities():List<CampusFacility> = campusFacilities.map { f -> plot(f.craft).let { f.copy(x=it.x,z=it.z) } }
    private fun withPlot(craft:FilmCraft,p:SandboxPlot):SandboxCampusLayout {
        val original=campusFacilities.first { it.craft==craft }
        return copy(overrides=if(p==SandboxPlot(original.x,original.z)) overrides-craft else overrides+(craft to p))
    }
    fun swap(a:FilmCraft,b:FilmCraft):SandboxCampusLayout = if(a==b)this else withPlot(a,plot(b)).withPlot(b,plot(a))

    /** Quarter-unit snapping, building clearance, no roads, perimeter or permanent scenery. */
    fun move(craft:FilmCraft,x:Float,z:Float):SandboxCampusLayout? {
        if(!x.isFinite() || !z.isFinite()) return null
        val p=SandboxPlot(round(x*4)/4,round(z*4)/4)
        fun near(cx:Float,cz:Float,w:Float,d:Float)=abs(p.x-cx)<w && abs(p.z-cz)<d
        if(abs(p.x)>7.15f || abs(p.z)>7.45f) return null
        if(abs(abs(p.z)-2.5f)<1.20f || (abs(p.x)<1.50f && abs(p.z)>1.90f)) return null
        if(near(-6.6f,6.9f,1.80f,1.65f)||near(6.6f,6.9f,1.80f,1.65f)||
            near(-2.1f,6.95f,1.75f,1.50f)||near(2.1f,6.95f,1.75f,1.50f)||
            near(0f,7.75f,1.90f,1.20f)) return null
        if(FilmCraft.entries.any { it!=craft && plot(it).let { q -> near(q.x,q.z,1.38f,1.38f) } }) return null
        return withPlot(craft,p)
    }
    fun encode():JSONObject=JSONObject().apply {
        overrides.forEach { (craft,p)->put(craft.name,JSONObject().put("x",p.x.toDouble()).put("z",p.z.toDouble())) }
    }
    companion object {
        fun decode(json:JSONObject):SandboxCampusLayout {
            val points=FilmCraft.entries.mapNotNull { craft ->
                val o=json.optJSONObject(craft.name) ?: return@mapNotNull null
                val x=o.getDouble("x").toFloat();val z=o.getDouble("z").toFloat()
                require(x.isFinite() && z.isFinite() && abs(x)<=8f && abs(z)<=8f)
                craft to SandboxPlot(x,z)
            }.toMap()
            val result=SandboxCampusLayout(points)
            val all=result.facilities()
            require(all.indices.all { i -> (i+1 until all.size).all { j ->
                abs(all[i].x-all[j].x)>=1.20f || abs(all[i].z-all[j].z)>=1.20f
            } }) { "Overlapping sandbox plots" }
            return result
        }
    }
}
