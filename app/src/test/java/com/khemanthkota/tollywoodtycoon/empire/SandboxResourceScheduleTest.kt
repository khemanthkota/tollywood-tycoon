package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxResourceScheduleTest {
    private val actor=Talent.entries.first{it.role==LeadRole.ACTOR}
    private val actress=Talent.entries.first{it.role==LeadRole.ACTRESS}
    private val director=Director.entries.first()
    private val spec=EmpireSimulationSpec("First",actor,actress,director,Genre.ACTION,null,releaseDay=180)
    private val different=spec.copy(title="Second",
        actor=Talent.entries.first{it.role==LeadRole.ACTOR&&it!=actor},
        actress=Talent.entries.first{it.role==LeadRole.ACTRESS&&it!=actress},
        director=Director.entries.first{it!=director})
    private fun ready(s:EmpireSimulationSpec,stage:SandboxStage=SandboxStage.PLAN):SandboxProductionSession {
        var session=SandboxProductionSession(s)
        repeat(stage.ordinal){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        return session.choose(SandboxStageOption.STANDARD)
    }
    private fun portfolio(a:SandboxProductionSession,b:SandboxProductionSession,limits:SandboxResourceLimits)=
        SandboxProductionPortfolio(listOf(SandboxMovieProject("b",b),SandboxMovieProject("a",a)),resourceLimits=limits)
    @Test fun unrestrictedModeAdvancesBothEvenWithSameCast(){
        val p=portfolio(ready(spec,SandboxStage.SHOOT),ready(spec,SandboxStage.SHOOT),SandboxResourceLimits())
        val next=p.tickReady()
        assertEquals(setOf("a","b"),p.resourceSchedule.advancing)
        assertTrue(next.projects.all { it.session.progress==1 && it.session.resourceWaitDays==0 })
    }
    @Test fun reservedDirectorDelaysSecondFilmAndThenReleasesIt(){
        var p=portfolio(ready(spec),ready(spec),SandboxResourceLimits(talent=true))
        assertEquals(setOf("a"),p.resourceSchedule.advancing)
        assertEquals(listOf(director.displayName),p.resourceSchedule.blocked["b"])
        repeat(SandboxStage.PLAN.work){p=p.tickReady()}
        assertEquals(setOf("b"),p.resourceSchedule.advancing)
        val delayed=p.projects.first { it.id=="b" }.session
        assertEquals(4,delayed.resourceWaitDays)
        assertEquals(184,delayed.movieSpec().releaseDay)
        assertEquals(0,delayed.progress)
        val loaded=SandboxProductionPortfolio.decode(JSONObject(p.encode().toString()))
        assertEquals(p,loaded)
        assertEquals(1,loaded.tickReady().projects.first { it.id=="b" }.session.progress)
    }
    @Test fun performerConflictsBlockShootingButNotPost(){
        val a=ready(spec,SandboxStage.SHOOT)
        val b=ready(different.copy(actor=actor),SandboxStage.SHOOT)
        val p=portfolio(a,b,SandboxResourceLimits(talent=true))
        assertEquals(listOf(actor.displayName),p.resourceSchedule.blocked["b"])
        val edit=portfolio(ready(spec,SandboxStage.EDIT),ready(different.copy(actor=actor),SandboxStage.EDIT),SandboxResourceLimits(talent=true))
        assertEquals(setOf("a","b"),edit.resourceSchedule.advancing)
    }
    @Test fun eachCapacityWorksIndependentlyAndSeparateStagesCanRun(){
        val a=ready(spec,SandboxStage.SHOOT);val b=ready(different,SandboxStage.SHOOT)
        for((limits,label) in listOf(
            SandboxResourceLimits(crew=1) to "Film crew",
            SandboxResourceLimits(equipment=1) to "Camera & lighting kit",
            SandboxResourceLimits(studio=1) to "Soundstage")){
            assertEquals(listOf(label),portfolio(a,b,limits).resourceSchedule.blocked["b"])
            assertEquals(setOf("a","b"),portfolio(a,ready(different,SandboxStage.EDIT),limits).resourceSchedule.advancing)
        }
        assertEquals(setOf("a","b"),portfolio(a,b,SandboxResourceLimits(true,2,2,2)).resourceSchedule.advancing)
    }
    @Test fun progressingFilmHasPriorityAndOldSavesDefaultToUnlimited(){
        val p=portfolio(ready(spec),ready(spec).tick(),SandboxResourceLimits(talent=true))
        assertEquals(setOf("b"),p.resourceSchedule.advancing)
        val legacy=p.encode().apply { remove("resourceLimits")
            val projects=getJSONArray("projects")
            for(i in 0 until projects.length())projects.getJSONObject(i).getJSONObject("session").remove("resourceWaitDays")
        }
        val loaded=SandboxProductionPortfolio.decode(legacy)
        assertFalse(loaded.resourceLimits.enabled)
        assertTrue(loaded.projects.all {it.session.resourceWaitDays==0})
    }
}
