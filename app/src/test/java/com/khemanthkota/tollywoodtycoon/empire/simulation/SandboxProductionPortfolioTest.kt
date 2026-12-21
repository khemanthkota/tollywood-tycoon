package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxProductionPortfolioTest {
    private val spec=EmpireSimulationSpec("Movie A",
        Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
        Director.entries.first(),Genre.ACTION,null,releaseDay=180,availableScreens=0)
    @Test fun readyFilmsAdvanceInParallelWithoutChangingWaitingFilms(){
        var slate=SandboxProductionPortfolio().add(spec,"a").add(spec.copy(title="Movie B"),"b").add(spec.copy(title="Waiting"),"c")
        val a=slate.projects.first{it.id=="a"}.session.choose(SandboxStageOption.RUSH)
        val b=slate.projects.first{it.id=="b"}.session.choose(SandboxStageOption.POLISH)
        slate=slate.update("a",a).update("b",b)
        assertEquals(2,slate.readyCount)
        val progressed=slate.tickReady()
        assertEquals(1,progressed.projects.first{it.id=="a"}.session.progress)
        assertEquals(1,progressed.projects.first{it.id=="b"}.session.progress)
        assertEquals(0,progressed.projects.first{it.id=="c"}.session.progress)
        val next=progressed.tickReady()
        assertEquals(SandboxStage.SHOOT,next.projects.first{it.id=="a"}.session.stage)
        assertEquals(1,next.readyCount)
        assertEquals(2,next.waitingCount)
        assertEquals(next,SandboxProductionPortfolio.decode(JSONObject(next.encode().toString())))
    }
    @Test fun clashesConsiderActualDateAndExcludeDirectStreaming(){
        val slate=SandboxProductionPortfolio().add(spec,"a")
            .add(spec.copy(title="B",releaseDay=170,additionalDelay=5),"b")
            .add(spec.copy(title="Stream",directStreaming=true),"c")
        assertEquals(1,slate.clashes("a"))
        assertEquals(0,slate.clashes("c"))
        assertEquals(0,slate.remove("b").clashes("a"))
        assertEquals(2,slate.remove("b").projects.size)
    }
    @Test fun addingAndRemovingOtherFilmsCannotAlterCompletedResults(){
        var session=SandboxProductionSession(spec)
        repeat(4){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        val slate=SandboxProductionPortfolio(listOf(SandboxMovieProject("done",session)))
        val result=EmpireSimulationEngine.run(session.movieSpec())
        val updated=slate.add(spec.copy(title="Another"),"new").tickReady().remove("new")
        assertEquals(slate,updated)
        assertEquals(result,EmpireSimulationEngine.run(updated.projects.single().session.movieSpec()))
    }
    @Test fun sharedReleaseUsesOneTheatrePoolAndKeepsSeparateMovieResults(){
        val a=spec.copy(availableScreens=1,demandPercent=200)
        val b=a.copy()
        val isolated=EmpireSimulationEngine.run(a).samples.single()
        val shared=EmpireSimulationEngine.runSlate(listOf(a,b))
        assertEquals(2,shared.size)
        assertTrue(isolated.tickets>0)
        assertTrue(shared.sumOf { it.tickets.toLong() }<2L*isolated.tickets)
        shared.forEach { assertEquals(ExhibitionRun.DURATION,it.dailyGross.size);assertEquals(it.gross,it.dailyGross.sum()) }
        val later=b.copy(releaseDay=a.releaseDay+ExhibitionRun.DURATION)
        assertEquals(listOf(isolated,EmpireSimulationEngine.run(later).samples.single()),
            EmpireSimulationEngine.runSlate(listOf(a,later)))
        val stream=b.copy(directStreaming=true,rightsFee=150)
        val zero=b.copy(availableScreens=0)
        assertEquals(listOf(isolated,EmpireSimulationEngine.run(stream).samples.single(),EmpireSimulationEngine.run(zero).samples.single()),
            EmpireSimulationEngine.runSlate(listOf(a,stream,zero)))
    }
    @Test fun settlementIsPersistedAndCannotBeRewritten(){
        fun finish(s:EmpireSimulationSpec):SandboxProductionSession {
            var session=SandboxProductionSession(s)
            repeat(4){
                session=session.choose(SandboxStageOption.STANDARD)
                repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
            }
            return session
        }
        val a=SandboxMovieProject("a",finish(spec))
        val b=SandboxMovieProject("b",finish(spec.copy(title="B")))
        val initial=SandboxProductionPortfolio(listOf(a,b))
        val samples=EmpireSimulationEngine.runSlate(initial.unsettled.map { it.session.movieSpec() })
        val settled=initial.settle(initial.unsettled.map { it.id }.zip(samples).toMap())
        assertEquals(settled,SandboxProductionPortfolio.decode(JSONObject(settled.encode().toString())))
        assertTrue(settled.unsettled.isEmpty())
        try { settled.settle(settled.settled);fail("Settled results must not be overwritten") }catch(_:IllegalArgumentException){}
        val revised=settled.copy(projects=settled.projects+SandboxMovieProject("c",finish(spec.copy(title="C"))))
        val next=revised.settle(mapOf("c" to EmpireSimulationEngine.run(revised.unsettled.single().session.movieSpec()).samples.single()))
        assertEquals(settled.settled["a"],next.settled["a"])
        assertEquals(settled.settled["a"],next.remove("b").settled["a"])
    }
}
