package com.khemanthkota.tollywoodtycoon.empire

import java.io.File
import org.junit.Test

class MarketCoverageTest {
    private val s = newMarketStudio(296)
    private fun plan(day:Int) = FilmPlan("Ticket",Genre.DRAMA,Talent.CE_NT_A002,Director.CE_NT_D001,
        250,otherLead=Talent.CE_NT_F002,leadPremiumLakh=2,itemizedBudget=true,
        pricing=Prices.basis(day),indexTerms=true)

    @Test fun rightsPurchaseResaleAndPreviousPrices() {
        for(day in listOf(0,365,1825,3650,7305)) {
            val now=s.copy(gameDay=day)
            val story=StoryMarketplace.slate(day).maxBy { it.fee }
            val price=Prices.at(story.fee,day)
            check(now.acquireStory(story,price-1L)==null)
            val bought=checkNotNull(now.acquireStory(story,price.toLong()))
            check(now.career.cash-bought.career.cash==price && bought.unattributedStoryRights(story)==price)
            check(bought.acquireStory(story,100000)==null)
            check(StoryLibraryPersistence.decode(StoryLibraryPersistence.encode(bought.storyLibrary))==bought.storyLibrary)
            check(bought.sellStory(story)!!.career.cash==bought.career.cash+price/2)
            val p=plan(day)
            check(p.primaryLeadFee==Prices.at(6,day) && p.directorFee==Prices.at(plan(0).directorFee,day))
            check(p.copy(indexTerms=false).primaryLeadFee==Prices.at(4,day)+2)
            val support=now.quoteSupportingCast(SupportingRole.CO_LEAD,Talent.STAR)
            check(EnsembleCastingPersistence.decode(EnsembleCastingPersistence.encode(listOf(support))).single()==support)
            val credits=FilmCredits(p.cast,p.otherLead,p.director,p.primaryLeadFee,p.otherLeadFee,p.pricing)
            val film=FilmResult("One",70,150,0,60,70,0,day,credits=FilmCreditsPersistence.decode(FilmCreditsPersistence.encode(credits)))
            check(now.copy(history=listOf(film)).leadFeeInBaseYear(p.cast)==6)
        }
    }

    @Test fun incidentsAndOttApplyTheIndexOnce() {
        val day=7305
        val p=plan(day)
        val movie=Production(p,false,77)
        val raw=EmpireEventCatalog.all.first { e -> e.choices.any { it.cost>0 } }
        val quoted=raw.quotedFor(p)
        val choice=quoted.choices.first { it.cost>0 }
        check(choice.cost==Prices.at(raw.choices.first { it.id==choice.id }.cost,day))
        val now=s.copy(gameDay=day,pending=movie)
        val resolved=now.copy(pending=movie.copy(eventLedger=EventLedger().queue(quoted)))
            .resolveProductionEvent(quoted,choice,choice.cost)
        check(resolved.pending!!.eventLedger.totalCost==choice.cost)
        check(raw.quotedFor(p.copy(indexTerms=false))==raw)
        val offers=OttValuation.openOffers(now)
        val base=OttValuation.openOffers(now.copy(marketEconomy=false))
        check(offers.size==3)
        offers.zip(base).forEach { (a,b) ->
            check(a.offer.guaranteedLakh==Prices.at(b.offer.guaranteedLakh,day))
            check(a.offer.bonusLakh==Prices.at(b.offer.bonusLakh,day))
            check(a.offer.grossThresholdLakh==b.offer.grossThresholdLakh)
        }
        val open=now.copy(ottOffers=offers)
        check(OttValuation.reprice(OttValuation.reprice(open)).ottOffers==offers)
        val signed=open.copy(ottDeal=offers.first().offer,gameDay=day+365)
        check(OttValuation.reprice(signed)==signed)
        val result=FilmResult("Window",75,450,0,200,100,0,0,false)
        val first=PostReleaseStreaming.offers(result,0,7,false)
        val later=PostReleaseStreaming.offers(result.copy(gross=900,revenue=400,cost=200),0,7,false)
        first.zip(later).forEach { (a,b) -> check(kotlin.math.abs(b.guaranteedLakh-2*a.guaranteedLakh)<=4) }
    }

    @Test fun workloadsAndContingency() {
        for (script in StoryScript.entries) {
            val d=script.detail ?: continue
            val p=plan(0).copy(genre=script.genre).scoped(script)
            val q=checkNotNull(p.ensemble)
            check(q.namedDays in q.named..q.named*d.days[1])
            check(q.backgroundDays in q.background..q.background*d.days[1])
            check(q.namedDays==d.major.sumOf { major -> kotlin.math.ceil(d.days[1]/(if(major) 4.0 else 10.0)).toInt() })
            check(q.fee.toLong()==(q.namedDays*8000L+q.backgroundDays*1500L+99999)/100000L)
            check((0..3).map(p::bufferFor).zipWithNext().all { it.first>=it.second } && p.bufferFor(3)==0)
            val estimate=MovieBudgetEstimate(p.minimumCost,0,0,0,script.fee,p.bufferFor(0))
            check(estimate.total-estimate.buffer==estimate.committed && estimate.remaining==p.minimumCost.toLong())
        }
    }

    @Test fun auditVenueFlows() {
        val rows=mutableListOf("price,day,capacity,sold,gross,tax,producer,fee,distribution,venue,home")
        for(price in Price.entries) {
            val movie=Picture(80,70,80,8,130)
            var t=Track(Rollout(price,Price.Standard,3,Reach.Wide),130,batch=true,pid="x")
            repeat(28) { day ->
                val b=Circuit.play(day,70,false,mapOf(0 to Order(movie,t)),rate=Prices.rate).getValue(0)
                check(b.sold<=b.capacity && b.home<=b.theater && b.gross==b.levy+b.theater+b.distributor+b.producer+b.fee)
                rows+=listOf(price,day,b.capacity,b.sold,b.gross,b.levy,b.producer,b.fee,b.distributor,b.theater,b.home).joinToString(",")
                t=b.next()
            }
        }
        System.getenv("CE_VENUE")?.let { File(it).writeText(rows.joinToString("\n")) }
        val theater=StudioTheater("home",TheaterAcquisition.PURCHASE,0)
        for(occ in 0..99) check(theater.dailyTakings(0,occ)<=theater.dailyTakings(0,occ+1))
        // A full house all year still leaves at least four years to earn back the price.
        check((theater.fullHouseTakings(0)*365L/1000-theater.monthly*12)*4<=theater.upfront)
    }
}
