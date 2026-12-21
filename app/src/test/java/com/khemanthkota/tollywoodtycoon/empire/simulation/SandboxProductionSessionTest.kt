package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxProductionSessionTest {
    private val spec=EmpireSimulationSpec("Interactive QA",
        Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
        Director.entries.first(),Genre.ACTION,null,releaseDay=180,availableScreens=0,repetitions=1)
    private fun finishStage(session:SandboxProductionSession):SandboxProductionSession {
        var next=session
        repeat(requireNotNull(session.currentImpact).work-session.progress){next=next.tick()}
        return next
    }

    @Test fun resumePreservesOneDecisionAndExactProgress(){
        val first=SandboxProductionSession(spec).choose(SandboxStageOption.POLISH).tick()
        val restored=SandboxProductionSession.decode(JSONObject(first.encode().toString()))
        assertEquals(first,restored)
        assertEquals(1,restored.progress)
        assertEquals(first,restored.choose(SandboxStageOption.RUSH))
        val next=finishStage(restored)
        assertEquals(SandboxStage.SHOOT,next.stage)
        assertEquals(1,next.decisions.size)
        assertEquals(8,next.movieSpec().extraExpense)
        assertEquals(2,next.movieSpec().stageQuality)
        assertEquals(next,next.tick())
    }
    @Test fun completeStagesProduceFrozenScenarioWithRealAdjustments(){
        var session=SandboxProductionSession(spec)
        for(option in listOf(SandboxStageOption.RUSH,SandboxStageOption.POLISH,SandboxStageOption.STANDARD,SandboxStageOption.POLISH)){
            session=finishStage(session.choose(option))
        }
        assertTrue(session.done)
        assertEquals(session,session.tick())
        val final=session.movieSpec()
        assertEquals(185,final.releaseDay)
        assertEquals(45,final.extraExpense)
        assertEquals(0,final.stageQuality)
        assertEquals(110,final.demandPercent)
        assertEquals(final,decodeSimulationScenario(JSONObject(final.encodeScenario().toString())))
        val movie=EmpireSimulationEngine.run(final).samples.single()
        assertEquals(185,movie.releaseDay)
        assertEquals(0,movie.gross)
    }
    @Test fun everyStageCanResumeWithoutChangingFinalMovie(){
        var uninterrupted=SandboxProductionSession(spec)
        var resumed=SandboxProductionSession(spec)
        for(option in listOf(SandboxStageOption.POLISH,SandboxStageOption.RUSH,SandboxStageOption.STANDARD,SandboxStageOption.POLISH)){
            uninterrupted=finishStage(uninterrupted.choose(option))
            resumed=resumed.choose(option)
            val work=requireNotNull(resumed.currentImpact).work
            repeat(work){
                resumed=resumed.tick()
                resumed=SandboxProductionSession.decode(JSONObject(resumed.encode().toString()))
            }
            assertEquals(uninterrupted,resumed)
        }
        assertTrue(resumed.done)
        assertEquals(EmpireSimulationEngine.run(uninterrupted.movieSpec()),EmpireSimulationEngine.run(resumed.movieSpec()))
    }
    @Test fun standardSessionLeavesOriginalMovieConditionsUnchanged(){
        var session=SandboxProductionSession(spec)
        repeat(4){session=finishStage(session.choose(SandboxStageOption.STANDARD))}
        assertEquals(spec,session.movieSpec())
        assertEquals(EmpireSimulationEngine.run(spec),EmpireSimulationEngine.run(session.movieSpec()))
    }
}
