package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONArray
import org.json.JSONObject

class SandboxDistributionManagementTest {
    private val spec=EmpireSimulationSpec("Distribution",
        Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
        Director.entries.first(),Genre.ACTION,null,releaseDay=60,availableScreens=1,demandPercent=200)
    private fun portfolio(s:EmpireSimulationSpec=spec):SandboxProductionPortfolio {
        var session=SandboxProductionSession(s)
        repeat(4){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        return SandboxProductionPortfolio(listOf(SandboxMovieProject("a",session)),calendarEnabled=true,studioDay=60,
            liveReleases=mapOf("a" to EmpireSimulationEngine.openLive(s)))
    }
    private fun SandboxProductionPortfolio.act(action:SandboxDistributionAction)=requireNotNull(manageDistribution("a",action))
    private fun SandboxProductionPortfolio.live()=liveReleases.getValue("a")
    @Test fun buyPriceChangesOnlyFutureTicketsAndResetRestoresPlannedRollout(){
        val initial=portfolio().tickReady()
        val past=initial.live().days.single()
        val premium=initial.act(SandboxDistributionAction.SetPrice(Price.Blockbuster)).tickReady()
        val affordable=initial.act(SandboxDistributionAction.SetPrice(Price.Affordable)).tickReady()
        assertEquals(past,premium.live().days.first())
        assertEquals(past,affordable.live().days.first())
        val a=premium.live().days.last();val b=affordable.live().days.last()
        assertEquals(Price.Blockbuster,a.ticketPrice);assertEquals(Price.Affordable,b.ticketPrice)
        assertTrue(a.tickets>0&&b.tickets>0)
        assertTrue(a.gross.toDouble()/a.tickets>b.gross.toDouble()/b.tickets)
        val reset=premium.act(SandboxDistributionAction.SetPrice(null)).tickReady()
        assertEquals(Price.Standard,reset.live().days.last().ticketPrice)
        assertEquals(premium.live().days,reset.live().days.take(2))
    }
    @Test fun screenCapZeroClosesBookingsForOneDayWithoutChangingPast(){
        val first=portfolio().tickReady()
        val stopped=first.act(SandboxDistributionAction.SetScreens(0)).tickReady()
        assertEquals(first.live().days,stopped.live().days.take(1))
        val closed=stopped.live().days.last()
        assertEquals(0,closed.tickets);assertEquals(0,closed.screens);assertEquals(0L,closed.gross)
        assertEquals(0,closed.screenRequest)
        val resumed=stopped.act(SandboxDistributionAction.SetScreens(100)).tickReady()
        assertEquals(100,resumed.live().days.last().screenRequest)
        assertNull(first.manageDistribution("a",SandboxDistributionAction.SetScreens(101)))
    }
    @Test fun promotionChargesExactlyOnceAndPersistsForThreeDays(){
        val first=portfolio(spec.copy(availableScreens=100,demandPercent=100)).tickReady()
        val campaign=first.act(SandboxDistributionAction.Promote)
        assertEquals(LiveDistribution.PROMOTION_COST,campaign.live().promotionSpend)
        assertEquals(first.live().profit-LiveDistribution.PROMOTION_COST,campaign.live().profit)
        assertNull(campaign.manageDistribution("a",SandboxDistributionAction.Promote))
        val restored=SandboxProductionPortfolio.decode(JSONObject(campaign.encode().toString()))
        assertEquals(campaign,restored)
        val promoted=restored.tickReady()
        val baseline=first.tickReady()
        assertTrue(promoted.live().days.last().tickets>=baseline.live().days.last().tickets)
        var next=promoted
        repeat(3){next=next.tickReady()}
        assertEquals(listOf(false,true,true,true,false),next.live().days.map{it.promoted})
        assertEquals(campaign.live().cost+LiveDistribution.PROMOTION_COST,next.live().sample().cost)
        val second=next.act(SandboxDistributionAction.Promote)
        assertEquals(2*LiveDistribution.PROMOTION_COST,second.live().promotionSpend)
        var complete=second
        while(complete.clockHasWork)complete=complete.tickReady()
        assertEquals(complete.live().totalCost,complete.settled.getValue("a").cost)
        assertNull(complete.manageDistribution("a",SandboxDistributionAction.Promote))
        assertNull(complete.manageDistribution("a",SandboxDistributionAction.SetPrice(Price.Premium)))
    }
    @Test fun directStreamingAndLegacyRowsAreHandled(){
        assertNull(portfolio(spec.copy(directStreaming=true)).manageDistribution("a",SandboxDistributionAction.SetScreens(50)))
        val old=SandboxBoxOfficeDay.decode(JSONArray(listOf(60,1000L,400L,5,10,1,1)))
        assertNull(old.ticketPrice);assertEquals(100,old.screenRequest);assertFalse(old.promoted)
        val original=portfolio().live()
        val legacy=original.encode().apply{remove("screenRequest");remove("promotionSpend");remove("promotionUntil")}
        assertEquals(original,SandboxLiveRelease.decode(legacy))
    }
}
