package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal enum class SandboxStage(val title:String,val work:Int,val rushDays:Int,val polishDays:Int,val polishCost:Int) {
    PLAN("Pre-production",4,2,3,8),
    SHOOT("Principal photography",8,4,5,20),
    EDIT("Post-production",6,3,4,12),
    RELEASE("Premiere & release",3,2,2,25);
}
internal enum class SandboxStageOption(val title:String) { RUSH("Fast track"), STANDARD("Standard"), POLISH("Extra polish") }
internal data class SandboxStageImpact(val work:Int,val dateShift:Int,val extraCost:Int,val quality:Int,val demand:Int)
internal fun SandboxStage.impact(option:SandboxStageOption):SandboxStageImpact=when(option){
    SandboxStageOption.RUSH -> SandboxStageImpact((work-2).coerceAtLeast(1),-rushDays,0,if(this==SandboxStage.RELEASE)0 else -2,if(this==SandboxStage.RELEASE)-10 else 0)
    SandboxStageOption.STANDARD -> SandboxStageImpact(work,0,0,0,0)
    SandboxStageOption.POLISH -> SandboxStageImpact(work+2,polishDays,polishCost,if(this==SandboxStage.RELEASE)0 else 2,if(this==SandboxStage.RELEASE)10 else 0)
}

/** Decisions are appended once. Resuming a stage never incurs an additional spend or quality change. */
internal data class SandboxProductionSession(
    val base:EmpireSimulationSpec,
    val decisions:List<SandboxStageOption> = emptyList(),
    val completed:Int=0,
    val progress:Int=0,
    val resourceWaitDays:Int=0,
    val calendarReleaseFloor:Int=0
) {
    init {
        require(completed in 0..SandboxStage.entries.size)
        require(decisions.size==completed || (completed<SandboxStage.entries.size && decisions.size==completed+1))
        require(progress>=0)
        require(resourceWaitDays in 0..36500)
        require(calendarReleaseFloor in 0..36500 && (calendarReleaseFloor==0 || done))
        require(if(decisions.size==completed) progress==0 else progress<requireNotNull(currentImpact).work)
    }
    val stage:SandboxStage? get()=SandboxStage.entries.getOrNull(completed)
    val selected:SandboxStageOption? get()=decisions.getOrNull(completed)
    val currentImpact:SandboxStageImpact? get()=stage?.let { s->selected?.let(s::impact) }
    val done:Boolean get()=stage==null
    val fraction:Float get()=currentImpact?.let{progress.toFloat()/it.work} ?: 0f
    val totalImpact:SandboxStageImpact get() {
        val list=decisions.mapIndexed { i,option->SandboxStage.entries[i].impact(option) }
        return SandboxStageImpact(list.sumOf{it.work},list.sumOf{it.dateShift},list.sumOf{it.extraCost},
            list.sumOf{it.quality},list.sumOf{it.demand})
    }
    fun choose(option:SandboxStageOption):SandboxProductionSession =
        if(done||selected!=null)this else copy(decisions=decisions+option)
    fun waitForResources():SandboxProductionSession =
        if(currentImpact==null)this else copy(resourceWaitDays=(resourceWaitDays+1).coerceAtMost(36500))
    fun tick():SandboxProductionSession {
        val impact=currentImpact ?: return this
        return if(progress+1>=impact.work)copy(completed=completed+1,progress=0) else copy(progress=progress+1)
    }
    /** Release day is a target, not an earliest permissible date. Market conditions remain those of the frozen scenario. */
    fun movieSpec():EmpireSimulationSpec {
        val impact=totalImpact
        return base.copy(releaseDay=maxOf(calendarReleaseFloor,(base.releaseDay+impact.dateShift+resourceWaitDays).coerceIn(0,36500)),
            extraExpense=(base.extraExpense+impact.extraCost).coerceAtMost(10_000_000),
            demandPercent=(base.demandPercent+impact.demand).coerceIn(0,200),
            stageQuality=(base.stageQuality+impact.quality).coerceIn(-6,6),repetitions=1)
    }
    fun encode():JSONObject=JSONObject().apply {
        put("version",1);put("base",base.encodeScenario());put("completed",completed);put("progress",progress)
        put("resourceWaitDays",resourceWaitDays);put("calendarReleaseFloor",calendarReleaseFloor)
        put("decisions",JSONArray(decisions.map {it.name}))
    }
    companion object {
        fun decode(j:JSONObject):SandboxProductionSession {
            require(j.getInt("version")==1)
            val a=j.getJSONArray("decisions")
            return SandboxProductionSession(decodeSimulationScenario(j.getJSONObject("base")),
                List(a.length()){SandboxStageOption.valueOf(a.getString(it))},j.getInt("completed"),j.getInt("progress"),j.optInt("resourceWaitDays"),j.optInt("calendarReleaseFloor"))
        }
    }
}
internal class SandboxProductionStore(context:Context) {
    private val prefs=context.getSharedPreferences("cinema_empire_sandbox_production_v1",Context.MODE_PRIVATE)
    fun load():SandboxProductionSession?=prefs.getString("session",null)?.let { SandboxProductionSession.decode(JSONObject(it)) }
    fun save(session:SandboxProductionSession):Boolean=prefs.edit().putString("session",session.encode().toString()).commit()
    fun clear():Boolean=prefs.edit().remove("session").commit()
}
