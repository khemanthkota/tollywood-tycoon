package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Test

class PackageReleaseTest {
    @Test fun budgetCannotChangeIdenticalSupplierBid() {
        val studio = newMarketStudio(451)
        val story = StoryScript.CE_0978
        fun bid(budget: Int): Pair<Int, CraftSourcingPlan> {
            val plan = FilmPlan("One", story.genre, Talent.CE_NT_A001, Director.CE_NT_D001,
                budget, otherLead=Talent.CE_NT_F001, itemizedBudget=true, pricing=Prices.basis(0)).scoped(story)
            val market = studio.resourceMarket(Production(plan,false,451,script=story))
            check(market.exemptions.intersect(story.detail!!.needs).isEmpty())
            val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,10000L,budget,market)
            check(crew.completeWithin(10000L))
            check(contractedTalentCrafts.all { crew.fees[it]==0 })
            return plan.minimumCost to crew
        }
        val first = bid(50)
        for (amount in listOf(75,100,199,200,201,1000)) check(first==bid(amount))
    }

    @Test fun simultaneousAdmissionsAndPriceChangesSurviveSerialization() {
        val wide = Rollout(Price.Premium,Price.Standard,3,Reach.Maximum)
        val track = Track(wide,130,pid="one",batch=true)
        val order = Order(Picture(95,80,75,12,130),track)
        val shows = Circuit.play(0,20,false,mapOf(0 to order,1 to order.copy(track=track.copy(pid="two"))))
        check(shows.values.sumOf { it.screens } <= (30+120+350)/5)
        for (book in shows.values) {
            check(book.sold in 1..book.capacity)
            check(book.gross==book.levy+book.fee+book.theater+book.distributor+book.producer)
        }
        val film = FilmResult("One",75,0,0,0,60,0,exhibition=ExhibitionRun(100,45,track=track,ledger=Sales()))
            .post(track,shows.getValue(0))
        val updated = newMarketStudio(42).copy(history=listOf(film)).changePrice(0,Price.Affordable)!!
        val restored = ExhibitionRun.decode(updated.history.single().exhibition!!.encode())!!
        check(restored.track!!.plan.later==Price.Affordable)
        check(restored.ledger!!.total==shows.getValue(0).gross && restored.track.paid==restored.ledger.total)
        check(film.exhibition!!.track!!.plan==wide)
    }
}
