package com.khemanthkota.tollywoodtycoon.empire

import com.khemanthkota.tollywoodtycoon.content.ModelPresentation
import com.khemanthkota.tollywoodtycoon.content.StaticModelPreview
import kotlin.math.min

/** Presentation adapter: fit validated local triangles inside an existing scene envelope.
 * Never changes identities, plots, ownership, crew, collision or economics. */
internal fun fitImportedScene(
    mesh: StaticModelPreview.Mesh?, x: Float, z: Float, floor: Float,
    width: Float, height: Float, depth: Float
): List<List<CampusPoint>>? {
    if (mesh == null || !ModelPresentation.eligible(mesh) || mesh.coordinates.size%9!=0) return null
    val raw=mesh.coordinates
    if(raw.any { !it.isFinite() || it !in -0.5001f..0.5001f }) return null
    val low=FloatArray(3){Float.POSITIVE_INFINITY}
    val high=FloatArray(3){Float.NEGATIVE_INFINITY}
    raw.forEachIndexed { i,value -> val a=i%3; low[a]=minOf(low[a],value); high[a]=maxOf(high[a],value) }
    val spans=FloatArray(3){high[it]-low[it]}
    val extents=floatArrayOf(width,height,depth)
    var scale=Float.POSITIVE_INFINITY
    for(i in 0..2) if(spans[i]>1e-6f) scale=min(scale,extents[i]/spans[i])
    if(!scale.isFinite()||scale<=0f)return null
    val cx=(low[0]+high[0])/2; val cz=(low[2]+high[2])/2
    fun point(i:Int)=CampusPoint(x+(raw[i]-cx)*scale,floor+(raw[i+1]-low[1])*scale,z+(raw[i+2]-cz)*scale)
    return buildList {
        for(i in raw.indices step 9) {
            val a=point(i);val b=point(i+3);val c=point(i+6)
            val ux=b.x-a.x;val uy=b.y-a.y;val uz=b.z-a.z
            val vx=c.x-a.x;val vy=c.y-a.y;val vz=c.z-a.z
            val nx=uy*vz-uz*vy;val ny=uz*vx-ux*vz;val nz=ux*vy-uy*vx
            if(nx*nx+ny*ny+nz*nz>1e-14f)add(listOf(a,b,c))
        }
    }.takeIf { it.isNotEmpty() }
}
