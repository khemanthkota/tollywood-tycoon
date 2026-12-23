package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.graphics.Color
import kotlin.math.sqrt

/** World-space lighting presets; shadows stay fixed when the camera orbits. */
internal enum class CampusLighting(
    val label:String,val skyTop:Color,val skyBottom:Color,
    val sun:CampusPoint,val ambient:Float,val direct:Float,val shadowStrength:Float,val tint:Color
) {
    DAY("Daylight",Color(0xFF385A79),Color(0xFF9BBBA9),CampusPoint(-.55f,1f,-.45f),.69f,.34f,.24f,Color(0x00FFFFFF)),
    GOLDEN("Golden hour",Color(0xFF3E536E),Color(0xFFCB9A73),CampusPoint(-.90f,.54f,.42f),.50f,.46f,.32f,Color(0x24F4BA7F)),
    NIGHT("Night",Color(0xFF101C33),Color(0xFF263A56),CampusPoint(.35f,1f,-.60f),.38f,.17f,.12f,Color(0x245B7BB7));

    fun next()=entries[(ordinal+1)%entries.size]
    fun illumination(vertices:List<CampusPoint>):Float {
        if(vertices.size<3)return ambient
        val a=vertices[0];val b=vertices[1];val c=vertices[2]
        val ux=b.x-a.x;val uy=b.y-a.y;val uz=b.z-a.z
        val vx=c.x-a.x;val vy=c.y-a.y;val vz=c.z-a.z
        // Campus box faces use inward winding; reverse it for the outward normal.
        val nx=uz*vy-uy*vz;val ny=ux*vz-uz*vx;val nz=uy*vx-ux*vy
        val norm=sqrt(nx*nx+ny*ny+nz*nz)
        val sunNorm=sqrt(sun.x*sun.x+sun.y*sun.y+sun.z*sun.z)
        if(norm<.00001f)return ambient
        val diffuse=((nx*sun.x+ny*sun.y+nz*sun.z)/(norm*sunNorm)).coerceIn(0f,1f)
        return (ambient+direct*diffuse).coerceIn(0f,1f)
    }

    /** Convex hull of a footprint and the silhouette projected from the roof to the ground. */
    fun castShadow(x:Float,z:Float,width:Float,depth:Float,height:Float):List<CampusPoint> {
        val dx=-sun.x/sun.y*height
        val dz=-sun.z/sun.y*height
        val corners=listOf(CampusPoint(x-width/2,0f,z-depth/2),CampusPoint(x+width/2,0f,z-depth/2),
            CampusPoint(x+width/2,0f,z+depth/2),CampusPoint(x-width/2,0f,z+depth/2))
        val sorted=(corners+corners.map { it.copy(x=it.x+dx,z=it.z+dz) }).distinct().sortedWith(compareBy<CampusPoint>{it.x}.thenBy{it.z})
        fun cross(a:CampusPoint,b:CampusPoint,c:CampusPoint)=(b.x-a.x)*(c.z-a.z)-(b.z-a.z)*(c.x-a.x)
        fun half(points:List<CampusPoint>):List<CampusPoint> {
            val out=mutableListOf<CampusPoint>()
            for(p in points){
                while(out.size>=2&&cross(out[out.size-2],out.last(),p)<=0f)out.removeAt(out.lastIndex)
                out+=p
            }
            return out
        }
        return half(sorted).dropLast(1)+half(sorted.asReversed()).dropLast(1)
    }
}


/** Linear RGB values and lux for the immersive renderer. Interiors retain a soft work light at night. */
internal data class StudioLightProfile(
    val sky: List<Float>, val ambientColor: List<Float>, val ambientLux: Float,
    val keyColor: List<Float>, val keyLux: Float, val direction: CampusPoint
)

internal fun studioLightProfile(mode: CampusLighting, outdoors: Boolean): StudioLightProfile {
    // Indoors, the key behaves like a high front-side softbox rather than a sun behind the room.
    // Keep its direction in world space, independent of the orbit camera.
    val sun = if(outdoors) mode.sun else when(mode) {
        CampusLighting.DAY -> CampusPoint(-.55f,1f,.75f)
        CampusLighting.GOLDEN -> CampusPoint(-.9f,.78f,.66f)
        CampusLighting.NIGHT -> CampusPoint(.55f,1f,.65f)
    }
    val length = sqrt(sun.x*sun.x + sun.y*sun.y + sun.z*sun.z)
    val direction = CampusPoint(-sun.x/length, -sun.y/length, -sun.z/length)
    return when(mode) {
        CampusLighting.DAY -> StudioLightProfile(
            listOf(.19f,.33f,.48f), listOf(.85f,.92f,1f), if(outdoors) 24_000f else 22_000f,
            listOf(1f,.97f,.91f), if(outdoors) 90_000f else 56_000f, direction)
        CampusLighting.GOLDEN -> StudioLightProfile(
            listOf(.47f,.24f,.14f), if(outdoors) listOf(.76f,.84f,1f) else listOf(.72f,.83f,1f),
            if(outdoors) 18_000f else 23_000f,
            if(outdoors) listOf(1f,.65f,.36f) else listOf(1f,.79f,.54f), if(outdoors) 65_000f else 38_000f, direction)
        CampusLighting.NIGHT -> StudioLightProfile(
            listOf(.015f,.028f,.066f), listOf(.54f,.68f,1f), if(outdoors) 7_000f else 20_000f,
            if(outdoors) listOf(.58f,.72f,1f) else listOf(1f,.84f,.65f), if(outdoors) 13_000f else 30_000f, direction)
    }
}
