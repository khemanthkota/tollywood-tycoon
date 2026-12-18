package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class SandboxMovieProject(val id:String,val session:SandboxProductionSession,val startDay:Int=0) {
    init { require(id.isNotBlank());require(startDay>=0) }
}

/** Independent unlimited-funding projects, advanced together by the studio clock. */
internal data class SandboxProductionPortfolio(val projects:List<SandboxMovieProject> = emptyList(),
    val settled:Map<String,EmpireSimulationSample> = emptyMap(),
    val resourceLimits:SandboxResourceLimits=SandboxResourceLimits(),
    val calendarEnabled:Boolean=false,val studioDay:Int=0,
    val liveReleases:Map<String,SandboxLiveRelease> = emptyMap(),val aiCompetition:Boolean=false,
    val studios: List<SandboxStudio> = emptyList()) {
    private fun planStudios(current: List<SandboxStudio>, day: Int): List<SandboxStudio> {
        if (current.all { it.film != null }) return current
        return current.planSlate(day, projects.filter { !it.session.done && !it.session.base.directStreaming }
            .map(::expectedReleaseDay))
    }

    val activeStudios get() = if (!calendarEnabled || !aiCompetition) emptyList() else
        planStudios(studios.ifEmpty { EmpireMarket.initialRivals.map { SandboxStudio(it) } }, studioDay)

    // Jumps are only allowed when no live player receipts are pending.
    private fun jumpCalendar(target: Int): SandboxProductionPortfolio {
        if (!aiCompetition) return copy(studioDay = target)
        var slate = activeStudios
        for (day in studioDay until target) {
            slate = planStudios(EmpireSimulationEngine.playMarketDay(day, emptyMap(), slate).second, day + 1)
        }
        return copy(studioDay = target, studios = slate)
    }
    init {
        require(studioDay>=0)
        require(projects.map { it.id }.distinct().size==projects.size)
        require(settled.keys.all { id -> projects.any { it.id==id && it.session.done } })
        require(liveReleases.keys.all { id->projects.any{it.id==id&&it.session.done} })
    }
    val unsettled get()=projects.filter { it.session.done && it.id !in settled && it.id !in liveReleases }
    fun settle(results:Map<String,EmpireSimulationSample>):SandboxProductionPortfolio {
        require(results.isNotEmpty() && results.keys==unsettled.map { it.id }.toSet())
        return copy(settled=settled+results)
    }
    // The day represents the beginning of a studio workday. A tick finishes it.
    fun calendarHold(project:SandboxMovieProject):Int? {
        if(!calendarEnabled||project.session.done)return null
        val s=project.session
        if(s.completed==0&&s.progress==0&&project.startDay>studioDay)return project.startDay
        val impact=s.currentImpact
        if(s.stage==SandboxStage.RELEASE&&impact!=null&&s.progress+1==impact.work){
            val m=s.movieSpec()
            val release=m.releaseDay+m.additionalDelay+(m.incident?.delay ?: 0)
            if(release-1>studioDay)return release-1
        }
        return null
    }
    val resourceSchedule get()=scheduleSandboxResources(projects.filter { calendarHold(it)==null },resourceLimits)
    val livePending get()=liveReleases.values.count{!it.complete}
    val clockHasWork get()=readyCount>0||(calendarEnabled&&livePending>0)
    val nextCalendarEvent:Int? get()=if(!calendarEnabled||livePending>0)null else projects
        .filter { it.session.currentImpact!=null }.mapNotNull(::calendarHold).minOrNull()
    fun jumpToNextEvent():SandboxProductionPortfolio =
        if(resourceSchedule.advancing.isEmpty())nextCalendarEvent?.let { jumpCalendar(it) } ?: this else this
    fun setStart(id:String,day:Int):SandboxProductionPortfolio {
        require(day>=studioDay)
        return copy(projects=projects.map { p->
            if(p.id==id&&p.session.completed==0&&p.session.progress==0)p.copy(startDay=day) else p
        })
    }
    fun plannedStart(spec:EmpireSimulationSpec):Int =
        maxOf(studioDay,spec.releaseDay-SandboxStage.entries.sumOf{it.work})
    fun expectedReleaseDay(project:SandboxMovieProject):Int {
        val s=project.session
        val movie=s.movieSpec()
        val target=movie.releaseDay+movie.additionalDelay+(movie.incident?.delay ?: 0)
        if(!calendarEnabled||s.done)return target
        val remaining=SandboxStage.entries.drop(s.completed).sumOf { stage ->
            s.decisions.getOrNull(stage.ordinal)?.let { stage.impact(it).work } ?: stage.work
        }-s.progress
        val start=if(s.completed==0&&s.progress==0)maxOf(studioDay,project.startDay) else studioDay
        return maxOf(target,start+remaining)
    }
    val readyCount:Int get()=projects.count { it.session.currentImpact!=null }
    val finishedCount:Int get()=projects.count { it.session.done }
    val waitingCount:Int get()=projects.size-readyCount-finishedCount
    fun add(spec:EmpireSimulationSpec,id:String=UUID.randomUUID().toString()):SandboxProductionPortfolio =
        copy(projects=listOf(SandboxMovieProject(id,SandboxProductionSession(spec.copy(repetitions=1)),if(calendarEnabled)plannedStart(spec) else 0))+projects)
    fun update(id:String,session:SandboxProductionSession):SandboxProductionPortfolio {
        val old=projects.firstOrNull { it.id==id } ?: return this
        require(old.session.base==session.base) { "Cannot change a project's frozen scenario." }
        require(id !in settled || old.session==session) { "Settled results cannot be changed." }
        return copy(projects=projects.map { if(it.id==id)it.copy(session=session) else it })
    }
    fun manageDistribution(id:String,action:SandboxDistributionAction):SandboxProductionPortfolio? {
        val r=liveReleases[id] ?: return null
        if(!calendarEnabled||r.theatricalComplete||id in settled||studioDay!=r.releaseDay+r.days.size)return null
        val spec=projects.first{it.id==id}.session.movieSpec()
        val next=when(action){
            is SandboxDistributionAction.SetDistributor -> if(r.days.isEmpty())r.copy(distributor=action.distributor) else return null
            is SandboxDistributionAction.CounterOtt -> {
                val deal=r.ottOffers(spec,studioDay).firstOrNull{it.offer.buyer==action.buyer&&it.status==DealStatus.OPEN} ?: return null
                val counter=PostReleaseStreaming.counter(deal,r.ottFilm(spec),50,spec.competitors,studioDay-r.releaseDay)
                r.copy(ottQuotes=r.ottQuotes+(action.buyer to SandboxOttQuote((studioDay-r.releaseDay-7)/14,counter)))
            }
            is SandboxDistributionAction.AcceptOtt -> {
                val deal=r.ottOffers(spec,studioDay).firstOrNull{it.offer.buyer==action.buyer&&it.status==DealStatus.OPEN} ?: return null
                val payment=PostReleaseStreaming.payment(r.ottFilm(spec),deal.offer,r.releaseDay,studioDay)
                r.copy(rights=payment.amount,rightsDueDay=payment.dueDay,rightsPaid=payment.dueDay<=studioDay,ottBuyer=deal.offer.buyer,ottQuotes=emptyMap())
            }
            is SandboxDistributionAction.SetPrice -> r.copy(priceOverride=action.price)
            is SandboxDistributionAction.SetScreens -> if(action.percent in 0..100)r.copy(screenRequest=action.percent) else return null
            SandboxDistributionAction.Promote -> if(r.canPromote(studioDay))r.copy(
                promotionUntil=studioDay+LiveDistribution.PROMOTION_DAYS,
                promotionSpend=Math.addExact(r.promotionSpend,LiveDistribution.PROMOTION_COST)) else return null
        }
        return copy(liveReleases=liveReleases+(id to next))
    }
    fun remove(id:String):SandboxProductionPortfolio=copy(projects=projects.filterNot { it.id==id },settled=settled-id,liveReleases=liveReleases-id)
    fun tickReady():SandboxProductionPortfolio {
        val schedule=resourceSchedule
        if(readyCount==0&&!calendarEnabled)return this
        val nextDay=if(calendarEnabled)studioDay+1 else studioDay
        val changed=projects.map { p->
            when(p.id){
                in schedule.advancing -> {
                    var next=p.session.tick()
                    if(calendarEnabled&&next.done){
                        val spec=next.movieSpec()
                        val floor=(nextDay-spec.additionalDelay-(spec.incident?.delay ?: 0)).coerceIn(0,36500)
                        next=next.copy(calendarReleaseFloor=floor)
                    }
                    p.copy(session=next)
                }
                in schedule.blocked ->p.copy(session=p.session.waitForResources())
                else ->p
            }
        }
        if(!calendarEnabled)return copy(projects=changed)
        val entries=liveReleases.filterValues{!it.complete}.mapValues { (id,r)->
            projects.first{it.id==id}.session.movieSpec() to r
        }
        val (receipts, rivals) = EmpireSimulationEngine.playMarketDay(studioDay, entries, activeStudios)
        val collected = liveReleases + receipts
        val opened=changed.filter { p->p.session.done&&projects.first{it.id==p.id}.session.done.not() }
            .filter { p->expectedReleaseDay(p)==nextDay }
            .associate { p->p.id to EmpireSimulationEngine.openLive(p.session.movieSpec()) }
        val live=collected+opened
        val finals=live.filter { (id,r)->r.complete&&id !in settled }.mapValues { it.value.sample() }
        val next = copy(studioDay=nextDay,projects=changed,liveReleases=live,settled=settled+finals)
        return if (aiCompetition) next.copy(studios = next.planStudios(rivals, nextDay)) else next
    }

    /** Release clashes flag unsettled competing films. Settled trials cannot change. */
    fun clashes(id:String):Int {
        val project=projects.firstOrNull { it.id==id } ?: return 0
        fun effectiveDay(p:SandboxMovieProject):Int=expectedReleaseDay(p)
        val target=effectiveDay(project)
        if(id in settled || project.session.base.directStreaming)return 0
        return projects.count { other ->
            other.id!=id && other.id !in settled && !other.session.base.directStreaming &&
                kotlin.math.abs(effectiveDay(other)-target)<=7
        }
    }
    fun encode():JSONObject=JSONObject().apply {
        put("version",1);put("aiCompetition",aiCompetition)
        put("studios", JSONArray().apply { studios.forEach { put(it.encode()) } })
        put("liveReleases",JSONObject().apply{liveReleases.forEach{(id,r)->put(id,r.encode())}})
        put("resourceLimits",resourceLimits.encode());put("calendarEnabled",calendarEnabled);put("studioDay",studioDay)
        put("settled",JSONObject().apply { settled.forEach { (id,s)->put(id,JSONObject().apply {
            put("quality",s.quality);put("gross",s.gross);put("studioShare",s.studioShare);put("rights",s.rights)
            put("cost",s.cost);put("releaseDay",s.releaseDay);put("dailyGross",JSONArray(s.dailyGross));put("tickets",s.tickets)
        }) } })
        put("projects",JSONArray().apply { projects.forEach { p->put(JSONObject().put("id",p.id).put("session",p.session.encode()).put("startDay",p.startDay)) } })
    }
    companion object {
        fun decode(j:JSONObject):SandboxProductionPortfolio {
            require(j.getInt("version")==1)
            val a=j.getJSONArray("projects")
            return SandboxProductionPortfolio(List(a.length()){index->
                val item=a.getJSONObject(index)
                SandboxMovieProject(item.getString("id"),SandboxProductionSession.decode(item.getJSONObject("session")),item.optInt("startDay"))
            },j.optJSONObject("settled")?.let { saved ->
                saved.keys().asSequence().associateWith { id ->
                    val s=saved.getJSONObject(id);val daily=s.getJSONArray("dailyGross")
                    EmpireSimulationSample(s.getInt("quality"),s.getInt("gross"),s.getInt("studioShare"),s.getInt("rights"),
                        s.getInt("cost"),s.getInt("releaseDay"),List(daily.length()){daily.getInt(it)},s.getInt("tickets"))
                }
            } ?: emptyMap(),SandboxResourceLimits.decode(j.optJSONObject("resourceLimits")),j.optBoolean("calendarEnabled"),j.optInt("studioDay"),
                j.optJSONObject("liveReleases")?.let { rows->rows.keys().asSequence().associateWith { id->SandboxLiveRelease.decode(rows.getJSONObject(id)) } } ?: emptyMap(),j.optBoolean("aiCompetition"),
                j.optJSONArray("studios")?.let { rows ->
                    List(rows.length()) { SandboxStudio.decode(rows.getJSONObject(it)) }
                } ?: emptyList())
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
