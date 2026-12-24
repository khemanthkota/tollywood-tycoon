package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Test
import java.io.File

class StudioContinuityTest {
    private val studio = newMarketStudio(1405)
    private fun draft(story:StoryScript, day:Int=0, actors:List<SupportingCastMember> = emptyList()) =
        FilmPlan("Portfolio", story.genre, Talent.CE_NT_A001,Director.CE_NT_D001,400,
            supportingCast=actors,otherLead=Talent.CE_NT_F001,itemizedBudget=true,
            pricing=Prices.basis(day)).scoped(story)

    private fun quote(save:Save, movie:Production) = CraftSourcingPlan(emptyMap()).autoPlan(
        CraftStage.PRE_PRODUCTION, Long.MAX_VALUE, movie.plan.budget, save.resourceMarket(movie))

    @Test fun allCatalogInvoicesAndEnsembleReplacements() {
        val rows = mutableListOf("story,genre,named,bg,shoot,ensemble,core,crew,rights,bid,buffer,complete,"+
            FilmCraft.entries.joinToString(","){it.name})
        val named = listOf(Talent.CE_NT_A002,Talent.CE_NT_A003,Talent.CE_NT_F002)
        for (script in StoryScript.entries) {
            val detail=script.detail ?: continue
            val plan=draft(script)
            val replacement=draft(script,actors=SupportingRole.entries.mapIndexed { i,role ->
                studio.quoteSupportingCast(role,named[i])
            })
            check(replacement.supportingCast.all { it.feeLakh>0 })
            val initial=plan.ensemble!!
            val revised=replacement.ensemble!!
            check(initial.named==detail.roles.size && initial.background==detail.background)
            check(revised.named==initial.named-3 && revised.backgroundDays==initial.backgroundDays)
            check(revised.namedDays<initial.namedDays && revised.fee<=initial.fee)
            check(plan.coreOperationsCost==replacement.coreOperationsCost)
            val raw=Production(plan,false,44,script=script)
            val crew=quote(studio,raw)
            val movie=raw.copy(craftFees=crew.fees,craftSuppliers=crew.suppliers)
            val invoice=movie.costInvoice(crew.assignments,null)
            val total=plan.minimumCost+crew.cost
            check(invoice.values.sum()==total && crew.cost==movie.crewCost(crew.assignments))
            check(contractedTalentCrafts.all { crew.fees[it]==0 })
            check(detail.needs.none { crew.assignments[it]==CraftInvestment.EXEMPT })
            val estimate=MovieBudgetEstimate(plan.minimumCost,crew.cost,0,0,script.fee,plan.bufferFor(0))
            check(estimate.committed==total.toLong()+script.fee && estimate.total>estimate.committed)
            val fees=FilmCraft.entries.map { crew.fees[it] ?: 0 }
            check(fees.sum()==crew.cost)
            rows+=listOf(detail.id,script.genre,initial.named,initial.background,detail.days[1],initial.fee,
                plan.coreOperationsCost,crew.cost,script.fee,estimate.committed,estimate.buffer,
                crew.completeWithin(Long.MAX_VALUE)).joinToString(",")+","+fees.joinToString(",")
        }
        check(rows.size==1001)
        System.getenv("CE_QUOTES")?.let { File(it).writeText(rows.joinToString("\n")) }
    }

    @Test fun simultaneousCommitmentsReservePeopleAndSuppliers() {
        val script=StoryScript.CE_0978
        val raw=Production(draft(script),false,1,script=script)
        val crew=quote(studio,raw)
        val first=raw.copy(craftFees=crew.fees,craftSuppliers=crew.suppliers)
        val slot=ProductionSlot("first",first,crafts=crew.assignments)
        val busy=studio.copy(slots=ProductionSlots(listOf(slot)))
        check(busy.parkedCommitments()==slot.commitment().total)
        val other=StoryScript.CE_0910
        val second=Production(draft(other),false,2,script=other)
        val initialBid=quote(busy,second)
        check(!initialBid.completeWithin(Long.MAX_VALUE))
        check(FilmCraft.TRANSPORTATION !in initialBid.assignments)
        val delayed=busy.copy(gameDay=7)
        val alternative=quote(delayed,second)
        check(crew.suppliers.values.filter { it in vendors }.intersect(alternative.suppliers.values.toSet()).isEmpty())
        check(busy.slots.bookedProduction(second.plan.director)==slot)
        check(busy.slots.bookedProduction(second.plan.cast)==slot)
        val recast=second.copy(plan=second.plan.copy(cast=Talent.CE_NT_A004,otherLead=Talent.CE_NT_F003,director=Director.CE_NT_D002))
        val secondSlot=ProductionSlot("second",recast.copy(craftFees=alternative.fees,craftSuppliers=alternative.suppliers),crafts=alternative.assignments)
        check(alternative.completeWithin(Long.MAX_VALUE)) { (FilmCraft.entries-alternative.assignments.keys).toString() }
        val both=busy.slots.save(secondSlot,studio.career.cash,0)
        check(both.movies.size==2 && busy.copy(slots=both).parkedCommitments()==slot.commitment().total+secondSlot.commitment().total)
    }

    @Test fun competingShowsAndOwnedVenues() {
        val picture=Picture(85,60,74,10,135)
        val orders=(0..2).associateWith { id -> Order(picture,Track(picture.suggest(),135,pid="film$id",batch=true)) }
        val results=Circuit.play(0,25,false,orders)
        check(results.values.sumOf { it.screens }<=125)
        check(results.values.count { it.home>0 }==1)
        val films=results.map { (i,book) ->
            FilmResult("R$i",74,0,0,0,200,0,actualReleaseDay=0,
                exhibition=ExhibitionRun(200,90,track=book.before,ledger=Sales())).post(book.before,book)
        }
        val venues=(1..2).map { StudioTheater("T$it",TheaterAcquisition.PURCHASE,0) }
        val owner=studio.copy(theaters=venues)
        val home=(results.values.sumOf { it.home }/100).toInt()
        // One hall plays the studio's film and takes at least its usual share, but never more than a full house.
        val usual=venues.first().dailyTakings(1,40)
        val expected=wholeUnits(home.coerceIn(usual,venues.first().fullHouseTakings(1))+usual,1)
        check(owner.theaterMargin(films,1,40)==expected)
        check(owner.theaterMargin(films.reversed(),1,40)==expected)
        check(studio.theaterMargin(films,1,40)==0)
    }

    @Test fun financialDistressAndRecovery() {
        var struggling=studio.copy(career=studio.career.copy(cash=0),loans=listOf(StudioLoan("test",120,120,1200,12)))
        repeat(32) { struggling=checkNotNull(struggling.settleStudioDay(struggling.gameDay+1)).save }
        check(struggling.overdue>0 && struggling.career.cash==0)
        check(StudioEvents.distressed(struggling.career.cash,struggling.accounts.arrears+struggling.overdue))
        val missed=FinanceLedger(0,struggling.loans,struggling.overdue)
        val restored=missed.copy(cash=200).month()
        check(restored.overdue==0 && restored.cash<200 && restored.loans.single().outstanding<120)
    }

    @Test fun indexedPurchasesAndLockedObligations() {
        val story=StoryScript.CE_0978
        val signed=draft(story)
        val asset=FilmCraft.PRODUCTION_SOUND
        val type=CraftAssetKind.EQUIPMENT
        val base=studio.career.cash-checkNotNull(studio.investInCraft(asset,type)).career.cash
        for(year in listOf(0,1,5,10,20)) {
            val day=365*year
            val later=studio.copy(gameDay=day)
            val paid=later.career.cash-checkNotNull(later.investInCraft(asset,type)).career.cash
            // Inflation, plus the slow and boom years of the building market.
            check(paid==later.buildingPrice(base))
            check(paid in Prices.at(base*84/100,day)..Prices.at(base*116/100+1,day))
            check(signed.scoped(story)==signed)
            check(draft(story,day).primaryLeadFee==Prices.at(signed.cast.fee,day))
            check(Prices.at(250,day)==later.marketCost(TheaterAcquisition.PURCHASE.upfront,day))
            check(IndexBook.ticket(150,day)==Prices.at(150,day))
            val loan=FinanceLedger(1000).borrow("nominal",120,12,50)
            check(loan.loans.single().outstanding==120 && later.career.cash==studio.career.cash)
        }
    }
}
