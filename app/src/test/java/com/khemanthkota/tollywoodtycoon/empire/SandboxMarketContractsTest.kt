package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxMarketContractsTest {
    private val spec=EmpireSimulationSpec("Market film",
        Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
        Director.entries.first(),Genre.ACTION,null,releaseDay=60,availableScreens=100,demandPercent=200)
    private fun portfolio(s:EmpireSimulationSpec=spec):SandboxProductionPortfolio {
        var session=SandboxProductionSession(s)
        repeat(4){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        return SandboxProductionPortfolio(listOf(SandboxMovieProject("a",session)),calendarEnabled=true,studioDay=s.releaseDay,
            liveReleases=mapOf("a" to EmpireSimulationEngine.openLive(s)))
    }
    private fun SandboxProductionPortfolio.live()=liveReleases.getValue("a")
    private fun SandboxProductionPortfolio.act(action:SandboxDistributionAction)=requireNotNull(manageDistribution("a",action))
    @Test fun distributorTradeoffLocksAfterOpeningAndPersists(){
        val input=portfolio()
        val regional=input.act(SandboxDistributionAction.SetDistributor(SandboxDistributor.REGIONAL))
        val independent=input.act(SandboxDistributionAction.SetDistributor(SandboxDistributor.INDEPENDENT))
        assertEquals(50,regional.live().distributionPicture().share)
        assertEquals(75,regional.live().effectiveScreenCap)
        assertEquals(55,independent.live().distributionPicture().share)
        assertEquals(50,independent.live().effectiveScreenCap)
        val opened=independent.tickReady()
        assertEquals(SandboxDistributor.INDEPENDENT,opened.live().days.single().distributor)
        assertEquals(50,opened.live().days.single().screenRequest)
        assertNull(opened.manageDistribution("a",SandboxDistributionAction.SetDistributor(SandboxDistributor.STANDARD)))
        assertEquals(opened,SandboxProductionPortfolio.decode(JSONObject(opened.encode().toString())))
    }
    @Test fun ottCounterPersistsAndAcceptedDealPaysOnceOnDueDate(){
        var p=portfolio()
        assertTrue(p.live().ottOffers(spec,p.studioDay).isEmpty())
        repeat(7){p=p.tickReady()}
        val offers=p.live().ottOffers(spec,p.studioDay)
        assertEquals(2,offers.size)
        val first=p.act(SandboxDistributionAction.CounterOtt("StreamVista"))
        assertTrue(first.live().ottQuotes.containsKey("StreamVista"))
        assertEquals(first,SandboxProductionPortfolio.decode(JSONObject(first.encode().toString())))
        val quote=first.live().ottOffers(spec,first.studioDay).single{it.offer.buyer=="CinemaPlus"}
        val accepted=first.act(SandboxDistributionAction.AcceptOtt("CinemaPlus"))
        assertEquals("CinemaPlus",accepted.live().ottBuyer)
        assertEquals(quote.offer.guaranteedLakh,accepted.live().rights)
        assertEquals(88,accepted.live().rightsDueDay)
        assertFalse(accepted.live().rightsPaid)
        assertNull(accepted.manageDistribution("a",SandboxDistributionAction.AcceptOtt("StreamVista")))
        var done=accepted
        while(done.clockHasWork)done=done.tickReady()
        assertEquals(88,done.studioDay)
        assertEquals(quote.offer.guaranteedLakh,done.settled.getValue("a").rights)
        assertEquals(done.settled,done.tickReady().settled)
    }
    @Test fun soldRightsAndCompletedFilmsCannotRenegotiate(){
        val prepaid=spec.copy(rightsFee=100)
        var p=portfolio(prepaid)
        repeat(7){p=p.tickReady()}
        assertTrue(p.live().ottOffers(prepaid,p.studioDay).isEmpty())
        assertNull(p.manageDistribution("a",SandboxDistributionAction.CounterOtt("CinemaPlus")))
        var complete=portfolio()
        repeat(28){complete=complete.tickReady()}
        assertTrue(complete.live().complete)
        assertNull(complete.manageDistribution("a",SandboxDistributionAction.AcceptOtt("CinemaPlus")))
    }
    @Test fun sharedAiReleasesAreDeterministicAndReduceAvailableMarket(){
        val rival=SandboxAiMarket.around(60).first()
        val day=rival.release.day
        val active=SandboxAiMarket.active(day)
        assertTrue(active.isNotEmpty())
        assertEquals(SandboxAiMarket.around(day),SandboxAiMarket.around(day))
        assertTrue(active.all{it.studio in EmpireMarket.initialRivals.map{r->r.name}})
        val s=spec.copy(releaseDay=day)
        val base=portfolio(s)
        val competitive=base.copy(aiCompetition=true).tickReady()
        val normal=base.tickReady()
        assertTrue(competitive.live().days.single().tickets<=normal.live().days.single().tickets)
        assertTrue(competitive.live().days.single().screens<=normal.live().days.single().screens)
        assertTrue(SandboxProductionPortfolio.decode(JSONObject(competitive.encode().toString())).aiCompetition)
        assertFalse(SandboxProductionPortfolio.decode(JSONObject(normal.encode().toString())).aiCompetition)
    }
}
