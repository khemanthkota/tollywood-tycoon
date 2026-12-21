package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxLiveReleaseTest {
    private val spec=EmpireSimulationSpec("First",
        Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
        Director.entries.first(),Genre.ACTION,null,releaseDay=60,availableScreens=1,demandPercent=200,rightsFee=150)
    @Test fun calendarRunMatchesExistingSingleFilmEngineAndPreservesDailyLedger(){
        var run=EmpireSimulationEngine.openLive(spec)
        assertEquals(0,run.grossLakh);assertFalse(run.rightsPaid)
        repeat(ExhibitionRun.DURATION){age->
            run=EmpireSimulationEngine.collectLiveDay(60+age,mapOf("a" to (spec to run))).getValue("a")
            assertEquals(age+1,run.days.size)
        }
        assertTrue(run.complete)
        assertEquals(EmpireSimulationEngine.run(spec).samples.single(),run.sample())
        assertTrue(run.days.all { it.tickets<=it.capacity&&it.occupancy in 0..100 })
        assertEquals(run, SandboxLiveRelease.decode(JSONObject(run.encode().toString())))
    }
    @Test fun laterFilmCompetesWithoutChangingEarlierReceipts(){
        val second=spec.copy(title="Second",releaseDay=61)
        val initial=EmpireSimulationEngine.openLive(spec)
        val first=EmpireSimulationEngine.collectLiveDay(60,mapOf("a" to (spec to initial))).getValue("a")
        val firstDay=first.days.single()
        var slate=mapOf("a" to first,"b" to EmpireSimulationEngine.openLive(second))
        for(day in 61..88){
            slate=EmpireSimulationEngine.collectLiveDay(day,mapOf("a" to (spec to slate.getValue("a")),"b" to (second to slate.getValue("b"))))
        }
        assertEquals(firstDay,slate.getValue("a").days.first())
        assertEquals(EmpireSimulationEngine.runSlate(listOf(spec,second)),listOf(slate.getValue("a").sample(),slate.getValue("b").sample()))
    }
    private fun premiering(s:EmpireSimulationSpec):SandboxProductionSession{
        var session=SandboxProductionSession(s)
        repeat(3){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        session=session.choose(SandboxStageOption.STANDARD)
        repeat(requireNotNull(session.currentImpact).work-1){session=session.tick()}
        return session
    }
    @Test fun portfolioCollectsOneDayAtATimeAndPaysRightsExactlyOnce(){
        val delayed=spec.copy(streamingWindowDays=56)
        var p=SandboxProductionPortfolio(listOf(SandboxMovieProject("a",premiering(delayed))),calendarEnabled=true,studioDay=59)
        p=p.tickReady()
        assertEquals(60,p.studioDay)
        assertEquals(0,p.liveReleases.getValue("a").days.size)
        assertTrue(p.unsettled.isEmpty())
        assertTrue(p.clockHasWork)
        assertFalse(p.liveReleases.getValue("a").rightsPaid)
        p=p.tickReady()
        assertEquals(1,p.liveReleases.getValue("a").days.size)
        val saved=SandboxProductionPortfolio.decode(JSONObject(p.encode().toString()))
        assertEquals(p,saved)
        p=saved
        repeat(27){p=p.tickReady()}
        assertEquals(88,p.studioDay)
        assertTrue(p.liveReleases.getValue("a").theatricalComplete)
        assertFalse(p.liveReleases.getValue("a").rightsPaid)
        assertTrue(p.settled.isEmpty())
        repeat(28){p=p.tickReady()}
        assertEquals(116,p.studioDay)
        assertTrue(p.liveReleases.getValue("a").rightsPaid)
        assertEquals(150,p.settled.getValue("a").rights)
        val result=p.settled.getValue("a")
        assertFalse(p.clockHasWork)
        p=p.tickReady()
        assertEquals(result,p.settled.getValue("a"))
    }
    @Test fun directStreamingPaysImmediatelyWithoutTheatreBookings(){
        val direct=spec.copy(directStreaming=true,streamingWindowDays=90)
        val p=SandboxProductionPortfolio(listOf(SandboxMovieProject("a",premiering(direct))),calendarEnabled=true,studioDay=59).tickReady()
        val live=p.liveReleases.getValue("a")
        assertTrue(live.complete);assertTrue(live.rightsPaid);assertTrue(live.days.isEmpty())
        assertEquals(0,p.settled.getValue("a").tickets)
        assertEquals(150,p.settled.getValue("a").rights)
    }
}
