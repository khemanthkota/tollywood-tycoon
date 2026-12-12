package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import android.os.SystemClock

class StoryEconomyDeviceTest {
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
