package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class SandboxMovieProject(val id:String,val session:SandboxProductionSession) {
    init { require(id.isNotBlank()) }
}

/** Independent unlimited-funding projects, advanced together by the studio clock. */
internal data class SandboxProductionPortfolio(val projects:List<SandboxMovieProject> = emptyList()) {
    init { require(projects.map { it.id }.distinct().size==projects.size) }
    val readyCount:Int get()=projects.count { it.session.currentImpact!=null }
    val finishedCount:Int get()=projects.count { it.session.done }
    val waitingCount:Int get()=projects.size-readyCount-finishedCount
    fun add(spec:EmpireSimulationSpec,id:String=UUID.randomUUID().toString()):SandboxProductionPortfolio =
        copy(projects=listOf(SandboxMovieProject(id,SandboxProductionSession(spec.copy(repetitions=1))))+projects)
    fun update(id:String,session:SandboxProductionSession):SandboxProductionPortfolio {
        val old=projects.firstOrNull { it.id==id } ?: return this
        require(old.session.base==session.base) { "Cannot change a project's frozen scenario." }
        return copy(projects=projects.map { if(it.id==id)it.copy(session=session) else it })
    }
    fun remove(id:String):SandboxProductionPortfolio=copy(projects=projects.filterNot { it.id==id })
    fun tickReady():SandboxProductionPortfolio=copy(projects=projects.map { p->p.copy(session=p.session.tick()) })

    /** Release clashes are a planning warning only. Finished trial results are never retroactively changed. */
    fun clashes(id:String):Int {
        val project=projects.firstOrNull { it.id==id } ?: return 0
        fun effectiveDay(p:SandboxMovieProject):Int=p.session.movieSpec().let { it.releaseDay+it.additionalDelay+(it.incident?.delay ?: 0) }
        val target=effectiveDay(project)
        if(project.session.done || project.session.base.directStreaming)return 0
        return projects.count { other ->
            other.id!=id && !other.session.done && !other.session.base.directStreaming &&
                kotlin.math.abs(effectiveDay(other)-target)<=7
        }
    }
    fun encode():JSONObject=JSONObject().apply {
        put("version",1)
        put("projects",JSONArray().apply { projects.forEach { p->put(JSONObject().put("id",p.id).put("session",p.session.encode())) } })
    }
    companion object {
        fun decode(j:JSONObject):SandboxProductionPortfolio {
            require(j.getInt("version")==1)
            val a=j.getJSONArray("projects")
            return SandboxProductionPortfolio(List(a.length()){index->
                val item=a.getJSONObject(index)
                SandboxMovieProject(item.getString("id"),SandboxProductionSession.decode(item.getJSONObject("session")))
            })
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
