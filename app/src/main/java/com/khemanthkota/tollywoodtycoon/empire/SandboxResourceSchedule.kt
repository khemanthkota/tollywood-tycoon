package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** Optional stage-level capacities; zero means unlimited, never unavailable. */
internal data class SandboxResourceLimits(
    val talent:Boolean=false, val crew:Int=0, val equipment:Int=0, val studio:Int=0, val campusBookings:Boolean=false
) {
    init { require(listOf(crew,equipment,studio).all { it in 0..4 }) }
    val enabled get()=talent||crew>0||equipment>0||studio>0||campusBookings
    fun encode()=JSONObject().put("talent",talent).put("crew",crew).put("equipment",equipment).put("studio",studio).put("campusBookings",campusBookings)
    companion object {
        fun decode(j:JSONObject?)=if(j==null)SandboxResourceLimits() else SandboxResourceLimits(
            j.optBoolean("talent"),j.optInt("crew"),j.optInt("equipment"),j.optInt("studio"),j.optBoolean("campusBookings"))
    }
}
internal data class SandboxResourceDemand(val key:String,val label:String,val capacity:Int,
    val craft:FilmCraft?=null,val kind:CraftAssetKind?=null)
internal data class SandboxCampusBooking(val craft:FilmCraft,val kind:CraftAssetKind,val projectId:String)
internal data class SandboxResourceSchedule(val advancing:Set<String>,val blocked:Map<String,List<String>>,val campusBookings:List<SandboxCampusBooking> = emptyList())

/** Reserve all requested resources atomically for a studio tick. Active work takes priority;
 * otherwise older projects go first. Different stages have distinct crew and facility pools. */
internal fun scheduleSandboxResources(projects:List<SandboxMovieProject>,limits:SandboxResourceLimits):SandboxResourceSchedule {
    val ready=projects.asReversed().filter { it.session.currentImpact!=null }
        .sortedByDescending { it.session.progress>0 }
    val used=mutableMapOf<String,Int>()
    val advancing=linkedSetOf<String>()
    val blocked=linkedMapOf<String,List<String>>()
    val bookings=mutableListOf<SandboxCampusBooking>()
    for(project in ready){
        val session=project.session
        val stage=requireNotNull(session.stage)
        val spec=session.base
        val demand=buildList {
            if(limits.campusBookings){
                val phase=CraftStage.entries[stage.ordinal]
                // The movie's frozen campus determines sourcing, just as in the simulation engine.
                // A fully equipped department represents one shared physical plot and one kit.
                val owned=spec.campusAssets?.sandboxReadyRoles().orEmpty()
                for(craft in owned.filter { it.stage==phase }.sortedBy { it.ordinal }){
                    for(kind in CraftAssetKind.entries){
                        add(SandboxResourceDemand("campus:"+craft.name+":"+kind.name,
                            craft.campusLabel+" "+kind.label.lowercase(),1,craft,kind))
                    }
                }
            }
            if(limits.talent){
                // Directors work on planning, photography and post. Lead performers are
                // required on set and at the premiere, not during script or editing work.
                if(stage!=SandboxStage.RELEASE)
                    add(SandboxResourceDemand("director:"+spec.director.name,spec.director.displayName,1))
                if(stage==SandboxStage.SHOOT||stage==SandboxStage.RELEASE){
                    add(SandboxResourceDemand("lead:"+spec.actor.name,spec.actor.displayName,1))
                    add(SandboxResourceDemand("lead:"+spec.actress.name,spec.actress.displayName,1))
                }
            }
            if(limits.crew>0)add(SandboxResourceDemand("crew:"+stage.name,
                when(stage){SandboxStage.PLAN->"Planning crew";SandboxStage.SHOOT->"Film crew";SandboxStage.EDIT->"Post-production crew";SandboxStage.RELEASE->"Release crew"},limits.crew))
            if(limits.equipment>0 && stage in listOf(SandboxStage.SHOOT,SandboxStage.EDIT))
                add(SandboxResourceDemand("equipment:"+stage.name,
                    if(stage==SandboxStage.SHOOT)"Camera & lighting kit" else "Editing equipment",limits.equipment))
            if(limits.studio>0)add(SandboxResourceDemand("studio:"+stage.name,
                when(stage){SandboxStage.PLAN->"Planning workspace";SandboxStage.SHOOT->"Soundstage";SandboxStage.EDIT->"Post-production suite";SandboxStage.RELEASE->"Premiere venue"},limits.studio))
        }
        val conflicts=demand.filter { (used[it.key] ?: 0)>=it.capacity }
        if(conflicts.isNotEmpty())blocked[project.id]=conflicts.map { it.label }
        else {
            advancing.add(project.id)
            demand.forEach {
                used[it.key]=(used[it.key] ?: 0)+1
                if(it.craft!=null&&it.kind!=null)bookings.add(SandboxCampusBooking(it.craft,it.kind,project.id))
            }
        }
    }
    return SandboxResourceSchedule(advancing,blocked,bookings)
}
