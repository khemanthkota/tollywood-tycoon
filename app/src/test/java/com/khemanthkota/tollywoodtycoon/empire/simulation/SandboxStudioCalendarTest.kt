package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxStudioCalendarTest {
    private val spec=EmpireSimulationSpec("Calendar film",
        Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
        Director.entries.first(),Genre.ACTION,null,releaseDay=60)
    private fun ready(p:SandboxProductionPortfolio,id:String="a"):SandboxProductionPortfolio {
        val s=p.projects.first{it.id==id}.session
        return p.update(id,s.choose(SandboxStageOption.STANDARD))
    }
    private fun finish(p:SandboxProductionPortfolio,id:String="a"):SandboxProductionPortfolio {
        var result=p
        repeat(100){
            val s=result.projects.first{it.id==id}.session
            if(s.done)return result
            if(s.currentImpact==null)result=ready(result,id)
            result=if(result.resourceSchedule.advancing.isEmpty()&&result.nextCalendarEvent!=null)
                result.jumpToNextEvent() else result.tickReady()
        }
        error("Production didn't finish")
    }
    @Test fun plannedStartWaitsWithoutHoldingResourcesOrCountingDelay(){
        var p=ready(SandboxProductionPortfolio(calendarEnabled=true).add(spec,"a"))
        assertEquals(39,p.projects.single().startDay)
        assertEquals(39,p.nextCalendarEvent)
        assertTrue(p.resourceSchedule.advancing.isEmpty())
        p=p.tickReady()
        assertEquals(1,p.studioDay)
        assertEquals(0,p.projects.single().session.resourceWaitDays)
        assertEquals(0,p.projects.single().session.progress)
        p=p.jumpToNextEvent()
        assertEquals(39,p.studioDay)
        p=p.tickReady()
        assertEquals(40,p.studioDay)
        assertEquals(1,p.projects.single().session.progress)
    }
    @Test fun earlyProductionWaitsForPremiereAndLateProductionUsesActualCalendar(){
        val first=SandboxProductionPortfolio(calendarEnabled=true).add(spec,"a").setStart("a",0)
        val early=finish(first)
        assertEquals(60,early.studioDay)
        assertEquals(60,early.projects.single().session.movieSpec().releaseDay)
        assertEquals(0,early.projects.single().session.resourceWaitDays)
        val late=finish(SandboxProductionPortfolio(calendarEnabled=true,studioDay=80).add(spec,"a"))
        assertEquals(101,late.studioDay)
        assertEquals(101,late.projects.single().session.movieSpec().releaseDay)
        assertEquals(101,late.expectedReleaseDay(late.projects.single()))
        val loaded=SandboxProductionPortfolio.decode(JSONObject(late.encode().toString()))
        assertEquals(late,loaded)
        assertEquals(101,loaded.copy(calendarEnabled=false).projects.single().session.movieSpec().releaseDay)
    }
    @Test fun calendarDelayDoesNotDoubleCountSharedResourceQueue(){
        val s=spec.copy(releaseDay=21)
        var p=SandboxProductionPortfolio(calendarEnabled=true,resourceLimits=SandboxResourceLimits(talent=true))
            .add(s,"a").add(s,"b")
        p=ready(ready(p),"b")
        repeat(SandboxStage.PLAN.work){p=p.tickReady()}
        assertEquals(4,p.studioDay)
        assertEquals(4,p.projects.first{it.id=="b"}.session.resourceWaitDays)
        assertEquals(25,p.expectedReleaseDay(p.projects.first{it.id=="b"}))
        p=p.remove("a")
        val done=finish(p,"b")
        assertEquals(25,done.studioDay)
        assertEquals(25,done.projects.single().session.movieSpec().releaseDay)
    }
    @Test fun futureStartsDoNotReserveCampusOrPreventWorkToday(){
        val assets=sandboxFullCampus(CraftCapability.BASIC)
        val s=spec.copy(campusAssets=assets)
        val p=ready(ready(SandboxProductionPortfolio(calendarEnabled=true,resourceLimits=SandboxResourceLimits(campusBookings=true))
            .add(s,"a").add(s,"b").setStart("b",0)),"b")
        assertEquals(setOf("b"),p.resourceSchedule.advancing)
        assertTrue(p.resourceSchedule.campusBookings.isNotEmpty())
        assertTrue(p.resourceSchedule.campusBookings.all{it.projectId=="b"})
        assertEquals(p,p.jumpToNextEvent())
    }
    @Test fun unrestrictedPortfolioAllowsSharedCastAndCampusWithoutResourceWait(){
        val movie=spec.copy(campusAssets=sandboxFullCampus(CraftCapability.BASIC))
        var p=SandboxProductionPortfolio().add(movie,"a").add(movie.copy(title="Second film"),"b")
        p=ready(ready(p),"b")
        assertEquals(setOf("a","b"),p.resourceSchedule.advancing)
        p=p.tickReady()
        assertTrue(p.projects.all { it.session.progress==1 && it.session.resourceWaitDays==0 })
        assertEquals(p,SandboxProductionPortfolio.decode(JSONObject(p.encode().toString())))
    }
    @Test fun unrestrictedAndLegacySavesDoNotChangeTheirOriginalDate(){
        val free=finish(SandboxProductionPortfolio().add(spec,"a"))
        assertEquals(0,free.studioDay)
        assertEquals(60,free.projects.single().session.movieSpec().releaseDay)
        val legacy=free.encode().apply { remove("studioDay");remove("calendarEnabled")
            getJSONArray("projects").getJSONObject(0).apply { remove("startDay");getJSONObject("session").remove("calendarReleaseFloor") }
        }
        assertEquals(free,SandboxProductionPortfolio.decode(legacy))
        val idle=SandboxProductionPortfolio(calendarEnabled=true).tickReady()
        assertEquals(1,idle.studioDay)
    }
}
