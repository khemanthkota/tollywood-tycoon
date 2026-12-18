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
}
