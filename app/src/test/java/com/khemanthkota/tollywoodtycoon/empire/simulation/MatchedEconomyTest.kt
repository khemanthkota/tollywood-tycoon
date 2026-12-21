package com.khemanthkota.tollywoodtycoon.empire

import java.io.File
import org.junit.Test
import kotlin.math.roundToInt

class MatchedEconomyTest {
    private class Horizon : RuntimeException()


    @Test fun matchedCareers() {
        val path = System.getenv("CE_MATCHED") ?: return
        File(path).printWriter().use { out ->
            out.println("assets,policy,type,difficulty,seed,index,id,genre,price,rights,bid,cost,revenue,ott,gross,quality,delay,events,custom,cash,day,status,tax,repayment,theater,arrearsDays,rejected,lastRelease,purchase,sold,arrears,owed,active,bills,local,homeDays,committed,buffer,ensemble")
            val seeds=System.getenv("CE_SEEDS")?.toInt() ?: 63
            val pool=java.util.concurrent.Executors.newFixedThreadPool(6)
            try {
                val jobs=(0 until seeds).map { index ->
                    pool.submit<String> {
                        val buffer=java.io.StringWriter()
                        val log=java.io.PrintWriter(buffer)
                        val seed=java.util.Random(926713L+index*7919L).nextInt(Int.MAX_VALUE)
                        for (arm in 0..3) for (ott in listOf(false,true))
                            run(EconomicDifficulty.entries[index%3],seed,Int.MAX_VALUE,log,index%7,arm,ott)
                        buffer.toString()
                    }
                }
                jobs.forEach { out.print(it.get()); out.flush() }
            } finally { pool.shutdownNow() }
        }
    }

    @Test fun combinedSmoke() {
        run(EconomicDifficulty.STANDARD,60000,1,null,4,0,true)
    }
    @Test fun bridgeReplay() {
        val file=System.getenv("CE_BRIDGE") ?: return
        File(file).printWriter().use { out ->
            run(EconomicDifficulty.EXPERT,81000,Int.MAX_VALUE,out,5,0,true,true)
            run(EconomicDifficulty.EXPERT,81000,Int.MAX_VALUE,out,5,0,true,true,true)
        }
    }

    private fun run(level: EconomicDifficulty, seed: Int, count: Int, out: java.io.PrintWriter?, policy: Int, arm:Int, allowOtt:Boolean, recovery:Boolean=false, cushion:Boolean=false) {
        var s = newMarketStudio(seed, level)
        var cash = s.career.cash.toLong()
        val initial = cash
        val assets = "$arm-$allowOtt"
        val horizon = 7305 // 2026-01-01 through 2045-12-31
        var tax=0L
        var repayments=0L
        var venue=0L
        var arrearsDays=0
        var rejected=0
        var lastRelease=0
        var purchase=0L
        var sold=false
        if(arm and 1 != 0) {
            s=s.copy(career=s.career.copy(cash=s.career.cash-TheaterAcquisition.PURCHASE.upfront),
                theaters=listOf(StudioTheater("Home",TheaterAcquisition.PURCHASE,0)))
        }
        if(arm and 2 != 0) s=checkNotNull(s.investInCraft(FilmCraft.CINEMATOGRAPHY,CraftAssetKind.EQUIPMENT))
        purchase=cash-s.career.cash
        cash-=purchase
        var bills=0L
        var local=0L
        var homeDays=0
        val seen = mutableSetOf<StoryScript>()
        var status = "complete"
        fun bridge(cost:Int):Boolean {
            if (!recovery) return false
            val ledger=s.bridgeLoan("bridge-${s.gameDay}-${s.loans.size}",cost.toLong()) ?: return false
            val principal=ledger.cash-s.career.cash
            out?.println("loan,${s.gameDay},$principal,$cost,${s.activeCommitment()},$cash")
            cash+=principal
            s=s.copy(career=s.career.copy(cash=ledger.cash), loans=ledger.loans)
            return true
        }
        fun tick() {
            if (s.gameDay>=horizon) throw Horizon()
            if(s.theaters.isNotEmpty()) bills+=s.monthlyTheaterBills(s.gameDay+1)
            val next = checkNotNull(s.settleStudioDay(s.gameDay + 1))
            cash += next.cashMovements.sumOf { it.second }
            s = next.save
            if(s.theaters.isNotEmpty()) {
                val film=s.history.lastOrNull()
                val idx=s.gameDay-(film?.actualReleaseDay ?: -100)-1
                val ledger=film?.exhibition?.ledger
                if(ledger!=null && idx in 0..27 && ledger.hire[idx]>0) {
                    homeDays++
                    local+=ledger.hire[idx]
                }
            }
            for ((reason,amount) in next.cashMovements) when(reason) {
                "Annual tax paid" -> tax-=amount
                "Loan repayment" -> repayments-=amount
                "Theater operations" -> venue+=amount
            }
            if(s.overdue>0 || s.accounts.arrears>0) arrearsDays++
            check(cash == s.career.cash.toLong())
        }
        try {
        outer@ for (i in 0 until count) {

            val economy = policy==0
            var chosen: StoryScript? = null
            var bid = 0
            var budget = 0
            for (round in 0..1) {
                val slate = StoryMarketplace.slate(s.gameDay).filter { it.detail != null && it !in seen }
                val options = slate.shuffled(kotlin.random.Random(seed+i)).take(5)
                for(story in options) {
                    val d=story.detail!!
                    val rightsPrice=s.marketCost(story.fee,s.gameDay)
                    val g=s.generationalRoster()
                    val available=g.performers.filter{it.name in people && s.talentRoster.isAvailable(it,s.career.completed)}
                    val dirs=g.directors.filter{it.name in people && it.requiredFilms<=s.career.completed}
                    if(dirs.isEmpty() || LeadRole.entries.any { r -> available.none { it.role==r } }) continue
                    for(attempt in 0..2) {
                        val style=when {
                            attempt==2 || economy -> 0
                            policy==4 || policy==6 -> 1
                            else -> policy
                        }
                        fun pick(role:LeadRole):Talent {
                            val candidates=available.filter{it.role==role}
                            return if(policy==5 && attempt<2 && role==LeadRole.ACTOR)
                                g.performers.filter{it.role==role && it.requiredFilms<=s.career.completed &&
                                    s.talentRoster.isAvailable(it,s.career.completed)}.maxBy { it.appeal }
                            else candidates.maxBy{rank(it.name,story.genre,style)}
                        }
                        val director=dirs.maxBy{rank(it.name,story.genre,style)}
                        val limit=Prices.at(d.recommended.roundToInt(),s.gameDay)
                        val p=FilmPlan("Project $i",story.genre,pick(LeadRole.ACTOR),director,limit,
                            otherLead=pick(LeadRole.ACTRESS),itemizedBudget=true,indexTerms=true,pricing=Prices.basis(s.gameDay)).scoped(story)
                        val movie=Production(p,false,seed,script=story)
                        val market=s.resourceMarket(movie)
                        val phase=CraftStage.PRE_PRODUCTION
                        var crew=CraftSourcingPlan(emptyMap()).autoPlan(phase,Long.MAX_VALUE,limit,market)
                        if(attempt==0 && policy in listOf(1,3,6)) {
                            for(role in FilmCraft.entries) {
                                if(crew.assignments[role]!=CraftInvestment.FREELANCE ||
                                    (policy!=3 && role !in productionCraftNeeds(movie))) continue
                                val upgrade=crew.assign(phase,listOf(role),CraftInvestment.OUTSOURCED,Long.MAX_VALUE,market)?:continue
                                if(policy!=6 || upgrade.cost+p.chargeableBase+rightsPrice+30<=minOf(limit,s.career.cash/2)) crew=upgrade
                            }
                        }
                        bid=p.chargeableBase+crew.cost+rightsPrice
                        budget=if(attempt==0) minOf(limit,maxOf(bid,1)) else bid
                        val reserve=if(cushion) p.bufferFor(0) else when(policy){6->maxOf(30,s.career.cash/4);3->0;else->10}
                        val bought=s.acquireStory(story,s.career.cash.toLong())
                        val green=if(bid>budget || bid+reserve>s.career.cash || !crew.completeWithin(Long.MAX_VALUE)) null
                            else bought?.greenlight(p.copy(budget=budget),story,null,s.gameDay+(0..2).sumOf(movie::duration),crew)
                        if(green==null) {
                            if(out!=null && recovery) out.println("$assets,$policy,blocked,$level,$seed,$i,${d.id},${story.genre},$limit,${rightsPrice},$bid,,,,,,,,,${s.career.cash},${s.gameDay},$attempt")
                            continue
                        }
                        s=green
                        chosen=story
                        break
                    }
                    if(chosen!=null) break
                }
                if(chosen!=null || round==1) break
                repeat(14){tick()}
            }
            if(chosen==null) {
                rejected++
                if(s.career.cash<=0 && s.streamingPayments.isEmpty() && s.theaters.isEmpty()
                    && (s.accounts.arrears>0 || s.overdue>0)) {
                    status="closed"
                    break
                }
                if(arm!=0 && !sold && s.career.cash<Prices.at(100,s.gameDay)) {
                    val extra=s.theaters.singleOrNull()?.let { s.marketCost(StudioEvents.resale(it),s.gameDay) } ?: 0
                    s=s.copy(theaters=emptyList(),career=s.career.copy(cash=s.career.cash+extra))
                    cash+=extra
                    val sale=s.sellCraftAsset(FilmCraft.CINEMATOGRAPHY,CraftAssetKind.EQUIPMENT)
                    if(sale!=null){cash+=sale.career.cash-s.career.cash;s=sale}
                    sold=true
                }
                repeat(30){tick()}
                continue
            }
            val story=chosen
            val detail=story.detail!!
            val rightsPrice=s.unattributedStoryRights(story)
            cash -= rightsPrice
            check(cash == s.career.cash.toLong() && seen.add(story))
            val first = s.gameDay
            while (true) {
                check(s.gameDay - first < 1500)
                val f = s.pending!!
                val event = ProductionEventSchedule.due(s.stage, f, s.gameDay, s.stageReadyDay, s.releaseDay)
                if (event != null) {
                    val room = (cash - s.activeCommitment() - s.parkedCommitments()).coerceIn(0,f.plan.lock(30).toLong()).toInt()
                    val ok=event.choices.filter { it.cost<=room }
                    val choice=when(policy){
                        4,6 -> event.practicalResponse(room,policy==6 && cash>2L*bid)
                        0 -> ok.minByOrNull{it.cost}
                        3 -> ok.maxByOrNull{it.quality}
                        else -> ok.maxByOrNull{it.quality*4-it.cost-it.delay*2}
                    }
                    if (choice == null) {
                        val minimum = event.choices.minOf { it.cost }
                        if (recovery) out?.println("event,${s.gameDay},${event.id},$minimum,$room,${s.activeCommitment()},$cash,${s.career.credibility},${s.overdue},${s.accounts.arrears}")
                        if(minimum<=f.plan.lock(30) && bridge(minimum)) continue
                        status="incident"
                        break@outer
                    }
                    s = s.copy(pending = f.copy(eventLedger=f.eventLedger.queue(event))).resolveProductionEvent(event,choice,room)
                    continue
                }
                if (s.stage == 3 && s.releaseDay == null) {
                    val cal = ReleaseSeasonPlanner.around(s.gameDay, "Telugu", 0)
                    val forecasts = (s.gameDay..s.gameDay+7).map { cal.forecast(it,"Telugu",f.releaseAppeal(),100,genre=story.genre) }
                    s = s.copy(releaseDay = recommendedReleaseDates(forecasts).first().day)
                    if (allowOtt) s = s.copy(ottDeal=OttValuation.openOffers(s).map { it.offer }
                        .filterNot { it.directStreaming }.maxByOrNull { it.guaranteedLakh })
                    continue
                }
                if (s.productionFundingGap()>0) { if(bridge(0)) continue else { status="funding";break@outer } }
                if (!s.productionStageReady(f) || (s.releaseDay ?: 0)>s.gameDay) { tick();continue }
                if (s.stage<3) {
                    s=checkNotNull(s.completeProductionStage(f,if(s.stage==1 && f.event) Response.COMPROMISE else s.response))
                    continue
                }
                val p=checkNotNull(s.premiereAt(f,s.response,when(policy){0->Rollout(Price.Affordable,Price.Affordable,3,Reach.Limited);3->Rollout(Price.Blockbuster,Price.Premium,7,Reach.Maximum);else->null}))
                cash+=p.cashMovements.sumOf { it.second }
                s=p.save
                check(s.settlePremiere(f)==null && cash==s.career.cash.toLong())
                check(p.film.cost==p.film.performance!!.costItems.values.sum())
                check(s.unattributedStoryRights(story)==0)
                repeat(120) {
                    if (s.history.last().exhibition?.complete==false || s.streamingPayments.isNotEmpty()) tick()
                }
                val h=s.history.last()
                check(h.exhibition?.complete!=false)
                val run=checkNotNull(h.exhibition)
                check(run.ledger!!.sold.indices.all { run.ledger.sold[it]<=run.ledger.cap[it] })
                check(run.track!!.paid==run.ledger.total)
                lastRelease=h.actualReleaseDay
                val events=f.eventLedger.decisions
                out?.println(listOf(assets,policy,"film",level,seed,i,detail.id,story.genre,budget,rightsPrice,bid,h.cost+rightsPrice,h.revenue,h.rights,h.gross,h.quality,h.delay,events.size,events.count { it.eventId.startsWith("CE-") },s.career.cash,s.gameDay,"released",0,0,0,0,0,0,0,0,0,0,false,0,0,0,0,f.plan.bufferFor(0),f.plan.ensemble?.fee).joinToString(","))
                break
            }
        }
        } catch (_: Horizon) { status="horizon" }
        if (out==null) check(s.history.size==count)
        out?.println("$assets,$policy,end,$level,$seed,${s.history.size},,,${initial},,,,,,,,,,,${s.career.cash},${s.gameDay},$status,$tax,$repayments,$venue,$arrearsDays,$rejected,$lastRelease,$purchase,$sold,${s.accounts.arrears+s.overdue},${s.loans.sumOf{it.outstanding}},${s.pending!=null},$bills,$local,$homeDays,${s.activeCommitment()+s.parkedCommitments()},0,0")
    }
}
