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
    private fun SandboxProductionPortfolio.advance(days: Int) =
        generateSequence(this) { it.tickReady() }.drop(days).first()

    @Test fun insufficientFundsDoNotTriggerBailoutsOrAffectOtherStudios() {
        val poor = SandboxStudio(EmpireMarket.initialRivals.first(), cash = 114 * LAKH)
        val rich = SandboxStudio(EmpireMarket.initialRivals.last())
        val slate = listOf(poor, rich).planSlate(0, emptyList())
        assertEquals(poor, slate.first())
        assertEquals(rich.plan(0, emptyList()), slate.last())
        assertTrue(slate.last().cash < rich.cash)
    }

    @Test fun oldEnabledSaveStartsRivalsWithoutRewritingExistingReceipts() {
        val previous = portfolio().advance(5).copy(aiCompetition = true)
        val old = previous.encode().apply { remove("studios") }
        val resumed = SandboxProductionPortfolio.decode(old).tickReady()
        assertEquals(previous.live().days, resumed.live().days.take(5))
        assertEquals(6, resumed.live().days.size)
        assertEquals(EmpireMarket.initialRivals.size, resumed.studios.size)
    }

    @Test fun studiosFundTheirOwnCastAndReinvestOnlyProducerReceipts() {
        val start = SandboxProductionPortfolio(calendarEnabled = true, aiCompetition = true)
        val slate = start.activeStudios
        assertEquals(EmpireMarket.initialRivals, slate.map { it.profile })
        assertTrue(slate.map { it.film?.daysToOpen }.distinct().size > 1)
        slate.forEach {
            val movie = requireNotNull(it.film)
            assertEquals(LeadRole.ACTOR, movie.actor.role)
            assertEquals(LeadRole.ACTRESS, movie.actress.role)
            assertTrue(movie.actor.fee + movie.actress.fee + movie.director.fee <= movie.budget)
            assertEquals(it.profile.cash * LAKH, it.cash + movie.budget * LAKH)
        }
        val later = start.advance(150)
        later.studios.zip(slate).forEach { (studio, first) ->
            assertTrue(studio.completed >= 1)
            assertTrue(studio.gross > studio.earnings && studio.earnings > 0)
            assertTrue(studio.invested > first.invested)
            assertEquals(studio.profile.cash * LAKH + studio.earnings - studio.invested, studio.cash)
            assertTrue(studio.cash >= 0)
        }
    }

    @Test fun rivalRunResumesExactlyAcrossSaveAndPausesWhenDisabled() {
        val start = SandboxProductionPortfolio(calendarEnabled = true, aiCompetition = true)
        val running = start.advance(start.activeStudios.minOf { it.film!!.daysToOpen } + 5)
        assertTrue(running.studios.any { it.film!!.track.age == 5 })
        val restored = SandboxProductionPortfolio.decode(JSONObject(running.encode().toString()))
        assertEquals(running.advance(50), restored.advance(50))
        val paused = restored.copy(aiCompetition = false).advance(10)
        assertEquals(restored.studios, paused.studios)
        assertTrue(paused.activeStudios.isEmpty())
        assertEquals(restored.studios, paused.copy(aiCompetition = true).activeStudios)
    }

    @Test fun legacyPortfolioDefaultsToUnchangedPlayerEconomy() {
        val base = portfolio()
        val old = base.encode().apply { remove("studios"); remove("aiCompetition") }
        val restored = SandboxProductionPortfolio.decode(old)
        assertEquals(base.advance(28), restored.advance(28))
        assertTrue(restored.advance(28).studios.isEmpty())
    }

    @Test fun jumpingAdvancesEveryRivalCollectionExactlyOnce() {
        val p = SandboxProductionPortfolio(calendarEnabled = true, aiCompetition = true)
            .add(spec.copy(releaseDay = 200), "a")
        val ready = p.update("a", p.projects.single().session.choose(SandboxStageOption.STANDARD))
        val jump = ready.jumpToNextEvent()
        assertEquals(179, jump.studioDay)
        assertEquals(ready.advance(179), jump)
    }

    @Test fun sharedAiReleasesAreDeterministicAndReduceAvailableMarket(){
        val market = SandboxProductionPortfolio(calendarEnabled=true, aiCompetition=true)
        val day = market.activeStudios.minOf { requireNotNull(it.film).daysToOpen }
        val rivals = generateSequence(market) { it.tickReady() }.drop(day).first()
        assertTrue(rivals.activeStudios.any { it.film?.daysToOpen == 0 })
        val base=portfolio(spec.copy(releaseDay=day))
        val competitive=base.copy(aiCompetition=true, studios=rivals.studios).tickReady()
        assertTrue(competitive.studios.sumOf { it.gross } > 0)
        val normal=base.tickReady()
        assertTrue(competitive.live().days.single().tickets<=normal.live().days.single().tickets)
        assertTrue(competitive.live().days.single().screens<normal.live().days.single().screens)
        assertTrue(SandboxProductionPortfolio.decode(JSONObject(competitive.encode().toString())).aiCompetition)
        assertFalse(SandboxProductionPortfolio.decode(JSONObject(normal.encode().toString())).aiCompetition)
    }
}
