package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class SandboxMovieProject(val id:String,val session:SandboxProductionSession) {
    init { require(id.isNotBlank()) }
}

/** Independent unlimited-funding projects, advanced together by the studio clock. */
internal data class SandboxProductionPortfolio(val projects:List<SandboxMovieProject> = emptyList(),
    val settled:Map<String,EmpireSimulationSample> = emptyMap(),
    val resourceLimits:SandboxResourceLimits=SandboxResourceLimits()) {
    init {
        require(projects.map { it.id }.distinct().size==projects.size)
        require(settled.keys.all { id -> projects.any { it.id==id && it.session.done } })
    }
    val unsettled get()=projects.filter { it.session.done && it.id !in settled }
    fun settle(results:Map<String,EmpireSimulationSample>):SandboxProductionPortfolio {
        require(results.isNotEmpty() && results.keys==unsettled.map { it.id }.toSet())
        return copy(settled=settled+results)
    }
    val resourceSchedule get()=scheduleSandboxResources(projects,resourceLimits)
    val readyCount:Int get()=projects.count { it.session.currentImpact!=null }
    val finishedCount:Int get()=projects.count { it.session.done }
    val waitingCount:Int get()=projects.size-readyCount-finishedCount
    fun add(spec:EmpireSimulationSpec,id:String=UUID.randomUUID().toString()):SandboxProductionPortfolio =
        copy(projects=listOf(SandboxMovieProject(id,SandboxProductionSession(spec.copy(repetitions=1))))+projects)
    fun update(id:String,session:SandboxProductionSession):SandboxProductionPortfolio {
        val old=projects.firstOrNull { it.id==id } ?: return this
        require(old.session.base==session.base) { "Cannot change a project's frozen scenario." }
        require(id !in settled || old.session==session) { "Settled results cannot be changed." }
        return copy(projects=projects.map { if(it.id==id)it.copy(session=session) else it })
    }
    fun remove(id:String):SandboxProductionPortfolio=copy(projects=projects.filterNot { it.id==id },settled=settled-id)
    fun tickReady():SandboxProductionPortfolio {
        val schedule=resourceSchedule
        return copy(projects=projects.map { p->
            when(p.id){
                in schedule.advancing ->p.copy(session=p.session.tick())
                in schedule.blocked ->p.copy(session=p.session.waitForResources())
                else ->p
            }
        })
    }

    /** Release clashes flag unsettled competing films. Settled trials cannot change. */
    fun clashes(id:String):Int {
        val project=projects.firstOrNull { it.id==id } ?: return 0
        fun effectiveDay(p:SandboxMovieProject):Int=p.session.movieSpec().let { it.releaseDay+it.additionalDelay+(it.incident?.delay ?: 0) }
        val target=effectiveDay(project)
        if(id in settled || project.session.base.directStreaming)return 0
        return projects.count { other ->
            other.id!=id && other.id !in settled && !other.session.base.directStreaming &&
                kotlin.math.abs(effectiveDay(other)-target)<=7
        }
    }
    fun encode():JSONObject=JSONObject().apply {
        put("version",1)
        put("resourceLimits",resourceLimits.encode())
        put("settled",JSONObject().apply { settled.forEach { (id,s)->put(id,JSONObject().apply {
            put("quality",s.quality);put("gross",s.gross);put("studioShare",s.studioShare);put("rights",s.rights)
            put("cost",s.cost);put("releaseDay",s.releaseDay);put("dailyGross",JSONArray(s.dailyGross));put("tickets",s.tickets)
        }) } })
        put("projects",JSONArray().apply { projects.forEach { p->put(JSONObject().put("id",p.id).put("session",p.session.encode())) } })
    }
    companion object {
        fun decode(j:JSONObject):SandboxProductionPortfolio {
            require(j.getInt("version")==1)
            val a=j.getJSONArray("projects")
            return SandboxProductionPortfolio(List(a.length()){index->
                val item=a.getJSONObject(index)
                SandboxMovieProject(item.getString("id"),SandboxProductionSession.decode(item.getJSONObject("session")))
            },j.optJSONObject("settled")?.let { saved ->
                saved.keys().asSequence().associateWith { id ->
                    val s=saved.getJSONObject(id);val daily=s.getJSONArray("dailyGross")
                    EmpireSimulationSample(s.getInt("quality"),s.getInt("gross"),s.getInt("studioShare"),s.getInt("rights"),
                        s.getInt("cost"),s.getInt("releaseDay"),List(daily.length()){daily.getInt(it)},s.getInt("tickets"))
                }
            } ?: emptyMap(),SandboxResourceLimits.decode(j.optJSONObject("resourceLimits")))
        }
    }
}

internal class SandboxProductionPortfolioStore(context:Context) {
    private val prefs=context.getSharedPreferences("cinema_empire_sandbox_production_v1",Context.MODE_PRIVATE)
    fun load():SandboxProductionPortfolio {
        prefs.getString("portfolio",null)?.let {return SandboxProductionPortfolio.decode(JSONObject(it))}
        // Preserve single-project saves from the previous revision, including unfinished stage progress.
        val legacy=prefs.getString("session",null)?.let { SandboxProductionSession.decode(JSONObject(it)) }
        return SandboxProductionPortfolio(legacy?.let{listOf(SandboxMovieProject("legacy-production",it))} ?: emptyList())
    }
    fun save(portfolio:SandboxProductionPortfolio):Boolean=prefs.edit()
        .putString("portfolio",portfolio.encode().toString()).remove("session").commit()
}
