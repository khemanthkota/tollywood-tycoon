package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import android.os.SystemClock

class StoryEconomyDeviceTest {
    @Test fun longHistoryIndexedContractsAndPendingIncidents() {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val slot="market_coverage"
        val prefs=empireCareerPreferences(ctx,slot)
        try {
            val save=newMarketStudio(42).copy(gameDay=7305)
            val cast=save.quoteSupportingCast(SupportingRole.CO_LEAD,Talent.STAR)
            val story=StoryScript.CE_0978
            val plan=FilmPlan("Final",story.genre,Talent.CE_NT_A002,Director.CE_NT_D001,600,
                otherLead=Talent.CE_NT_F002,supportingCast=listOf(cast),leadPremiumLakh=2,
                itemizedBudget=true,pricing=Prices.basis(save.gameDay),indexTerms=true).scoped(story)
            val event=EmpireEventCatalog.all.first { e -> e.choices.any { it.cost>0 } }
            val movie=Production(plan,false,456,script=story,eventLedger=EventLedger().queue(event))
            val credits=FilmCredits(plan.cast,plan.otherLead,plan.director,plan.primaryLeadFee,plan.otherLeadFee,plan.pricing)
            val history=List(50) { i ->
                val track=Track(Rollout(Price.Standard,Price.Affordable,3,Reach.Wide),128,age=28,pid="track$i",batch=true)
                FilmResult("Archive $i",65,0,0,0,120,0,i*130,credits=credits,supportingCast=listOf(cast),
                    exhibition=ExhibitionRun(250,100,28,track=track,ledger=Sales()))
            }
            val prepared=save.copy(history=history,pending=movie,career=save.career.copy(completed=50),
                theaters=listOf(StudioTheater("Hall",TheaterAcquisition.PURCHASE,1)))
            val signed=OttValuation.openOffers(prepared).first().offer
            val store=CareerStore(ctx,slot)
            val start=SystemClock.elapsedRealtime()
            check(store.write(prepared.copy(ottDeal=signed)))
            val written=SystemClock.elapsedRealtime()
            val loaded=CareerStore(ctx,slot).load()
            val end=SystemClock.elapsedRealtime()
            check(loaded.history.size==50 && loaded.history.all { it.credits==credits && it.supportingCast==listOf(cast) })
            check(loaded.history.last().exhibition?.track?.pid=="track49")
            check(loaded.ottDeal==signed && loaded.pending?.plan==plan && loaded.pending?.eventLedger==movie.eventLedger)
            check(loaded.theaters==prepared.theaters && loaded.career.cash==save.career.cash)
            android.util.Log.i("CinemaBench","write50="+(written-start)+" read50="+(end-written)+" bytes="+prefs.getString("career","")!!.toByteArray().size)
        } finally { prefs.edit().clear().commit() }
    }

    @Test fun priorBuildAndEnsembleRoundTrip() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        val ctx = instrument.targetContext
        val raw = instrument.context.assets.open("review-ecba678.json").bufferedReader().use { it.readText() }
        val prefs = empireCareerPreferences(ctx,"review_migration")
        try {
            check(prefs.edit().putString("career",raw).commit())
            val store = CareerStore(ctx,"review_migration")
            val old = store.load()
            val movie = checkNotNull(old.pending)
            check(old.gameDay==800 && old.marketEconomy && old.theaters.single().id=="One")
            check(movie.script==StoryScript.CE_0978 && movie.plan.ensemble==null)
            check(movie.plan.operationsQuote==4 && movie.plan.pricing==1081600)
            check(store.write(old))
            val restored = CareerStore(ctx,"review_migration").load()
            check(restored.pending?.plan==movie.plan && restored.career.cash==old.career.cash)
            val next = movie.plan.copy(operationsQuote=null).scoped(movie.script)
            check(next.ensemble!=null)
            val current = CareerStore(ctx,"review_migration")
            val updated = current.load().copy(pending=movie.copy(plan=next))
            check(current.write(updated))
            check(CareerStore(ctx,"review_migration").load().pending?.plan==next)
        } finally { prefs.edit().clear().commit() }
    }

    @Test fun catalogQuotesAndSavedContracts() {
        val start = SystemClock.elapsedRealtime()
        val stories = StoryScript.entries.filter { it.detail != null }
        check(stories.size == 1000 && people.size == 90)
        val loaded = SystemClock.elapsedRealtime()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slots = EmpireCareerSlots(context)
        val slot = checkNotNull(slots.create(StudioIdentity("Package test"), EconomicDifficulty.STANDARD, false))
        try {
            val store = CareerStore(context, slot.id)
            val save = store.load()
            val plan = FilmPlan("Smoke",Genre.DRAMA,Talent.NEWCOMER,Director.DEBUT,200,
                itemizedBudget=true,pricing=Prices.basis(730))
            val before = SystemClock.elapsedRealtime()
            for (story in stories.take(100)) {
                val market = save.resourceMarket(Production(plan.copy(genre=story.genre),false,42,script=story))
                check(market.packages!=null)
                CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,10000L,200,market)
            }
            val after = SystemClock.elapsedRealtime()
            for (basis in listOf(0,plan.pricing)) {
                val movie = Production(plan.copy(pricing=basis),false,42)
                check(store.write(save.copy(pending=movie)))
                val restored = CareerStore(context,slot.id).load().pending!!
                check(restored.plan.pricing==basis && restored.plan.minimumCost==movie.plan.minimumCost)
            }
            val track = Track(Rollout(Price.Premium,Price.Affordable,3,Reach.Wide),105,batch=true,pid="device")
            val run = ExhibitionRun(150,60,track=track,ledger=Sales())
            check(ExhibitionRun.decode(run.encode())?.track==track)
            check(ExhibitionRun.decode(ExhibitionRun(100,45).encode())?.track==null)
            android.util.Log.i("CinemaBench","catalogMs="+(loaded-start)+" quotes100Ms="+(after-before))
        } finally {
            slots.delete(slot.id)
        }
    }
}
