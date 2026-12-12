package com.khemanthkota.tollywoodtycoon.empire

import java.io.File
import org.junit.Test
import kotlin.math.roundToInt

class MatchedEconomyTest {
    private val imported = StoryScript.entries.filter { it.detail != null }


    @Test fun matchedCareers() {
        val path = System.getenv("CE_MATCHED") ?: return
        File(path).printWriter().use { out ->
            out.println("policy,type,difficulty,seed,index,id,genre,price,rights,bid,cost,revenue,ott,gross,quality,delay,events,custom,cash,day,status")
            for (level in EconomicDifficulty.entries) {
                val seeds = System.getenv("CE_SEEDS")?.toInt() ?: 30
                for (seed in 60000 until 60000+seeds) {
                    for (policy in 0..6) run(level,seed,10,null,out,policy)
                    out.flush()
                }
                imported.forEachIndexed { index,story ->
                    if(story.detail!!.minimum<=50) run(level,40000+index,1,story,out,7)
                }
            }
        }
    }

    @Test fun combinedSmoke() {
        run(EconomicDifficulty.STANDARD,60000,1,null,null,4)
    }

    private fun run(level: EconomicDifficulty, seed: Int, count: Int, one: StoryScript?, out: java.io.PrintWriter?, policy: Int) {
        val start = if (one == null) 0 else StoryMarketplace.nextOfferDay(one, 0)!!
        var s = newMarketStudio(seed, level).copy(gameDay = start)
        var cash = s.career.cash.toLong()
        val initial = cash
        val seen = mutableSetOf<StoryScript>()
        var status = "complete"
        fun tick() {
            val next = checkNotNull(s.settleStudioDay(s.gameDay + 1))
            cash += next.cashMovements.sumOf { it.second }
            s = next.save
            check(cash == s.career.cash.toLong())
        }
        outer@ for (i in 0 until count) {

            val economy = policy==0 || policy==7
            var chosen: StoryScript? = null
            var bid = 0
            var budget = 0
            for (round in 0..1) {
                val slate = StoryMarketplace.slate(s.gameDay).filter { it.detail != null && it !in seen }
                val options = if(one!=null) listOf(one) else slate.shuffled(kotlin.random.Random(seed+i)).take(5)
                for(story in options) {
                    val d=story.detail!!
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
                        val limit=if(one!=null)50 else Prices.at(d.recommended.roundToInt(),s.gameDay)
                        val p=FilmPlan("Project $i",story.genre,pick(LeadRole.ACTOR),director,limit,
                            otherLead=pick(LeadRole.ACTRESS),itemizedBudget=true,pricing=Prices.basis(s.gameDay)).scoped(story)
                        val movie=Production(p,false,seed,script=story)
                        val market=s.resourceMarket(movie)
                        val phase=CraftStage.PRE_PRODUCTION
                        var crew=CraftSourcingPlan(emptyMap()).autoPlan(phase,Long.MAX_VALUE,limit,market)
                        if(attempt==0 && policy in listOf(1,3,6)) {
                            for(role in FilmCraft.entries) {
                                if(crew.assignments[role]!=CraftInvestment.FREELANCE ||
                                    (policy!=3 && role !in productionCraftNeeds(movie))) continue
                                val upgrade=crew.assign(phase,listOf(role),CraftInvestment.OUTSOURCED,Long.MAX_VALUE,market)?:continue
                                if(policy!=6 || upgrade.cost+p.chargeableBase+story.fee+30<=minOf(limit,s.career.cash/2)) crew=upgrade
                            }
                        }
                        bid=p.chargeableBase+crew.cost+story.fee
                        budget=if(one!=null) limit else if(attempt==0) minOf(limit,maxOf(bid,1)) else bid
                        val reserve=when(policy){6->maxOf(30,s.career.cash/4);3->0;else->10}
                        val bought=s.acquireStory(story,s.career.cash.toLong())
                        val green=if(bid>budget || bid+reserve>s.career.cash || !crew.completeWithin(Long.MAX_VALUE)) null
                            else bought?.greenlight(p.copy(budget=budget),story,null,s.gameDay+(0..2).sumOf(movie::duration),crew)
                        if(one!=null) {
                            val legacy=s.resourceMarket(movie.copy(plan=p.copy(pricing=0)))
                            val oldCrew=CraftSourcingPlan(emptyMap()).autoPlan(phase,Long.MAX_VALUE,limit,legacy)
                            val oldBid=if(oldCrew.completeWithin(Long.MAX_VALUE)) p.copy(pricing=0).chargeableBase+oldCrew.cost+story.fee else -1
                            out?.println("$policy,pair,$level,$seed,$i,${d.id},${story.genre},${d.recommended},${story.fee},$bid,$oldBid,${crew.cost},${p.remuneration},${d.days[1]},${d.locations},${d.minimum},,,${s.career.cash},${s.gameDay},${crew.completeWithin(Long.MAX_VALUE)}")
                        }
                        if(green==null) {
                            out?.println("$policy,blocked,$level,$seed,$i,${d.id},${story.genre},$limit,${story.fee},$bid,,,,,,,,,${s.career.cash},${s.gameDay},$attempt")
                            if(one!=null) break
                            continue
                        }
                        s=green
                        chosen=story
                        break
                    }
                    if(chosen!=null) break
                }
                if(chosen!=null || one!=null || round==1) break
                repeat(14){tick()}
            }
            if(chosen==null){status="rejected";break}
            val story=chosen
            val detail=story.detail!!
            cash -= story.fee
            check(cash == s.career.cash.toLong() && seen.add(story))
            val first = s.gameDay
            while (true) {
                check(s.gameDay - first < 1500)
                val f = s.pending!!
                val event = ProductionEventSchedule.due(s.stage, f, s.gameDay, s.stageReadyDay, s.releaseDay)
                if (event != null) {
                    val room = (cash - s.activeCommitment() - s.parkedCommitments()).coerceIn(0,30).toInt()
                    val ok=event.choices.filter { it.cost<=room }
                    val choice=when(policy){
                        4,6 -> event.practicalResponse(room,policy==6 && cash>2L*bid)
                        0,7 -> ok.minByOrNull{it.cost}
                        3 -> ok.maxByOrNull{it.quality}
                        else -> ok.maxByOrNull{it.quality*4-it.cost-it.delay*2}
                    }
                    if (choice == null) { status = "incident"; break@outer }
                    s = s.copy(pending = f.copy(eventLedger=f.eventLedger.queue(event))).resolveProductionEvent(event,choice,room)
                    continue
                }
                if (s.stage == 3 && s.releaseDay == null) {
                    val cal = ReleaseSeasonPlanner.around(s.gameDay, "Telugu", 0)
                    val forecasts = (s.gameDay..s.gameDay+7).map { cal.forecast(it,"Telugu",f.releaseAppeal(),100,genre=story.genre) }
                    s = s.copy(releaseDay = recommendedReleaseDates(forecasts).first().day)
                    if (seed%2 == 0) s = s.copy(ottDeal=OttValuation.openOffers(s).map { it.offer }
                        .filterNot { it.directStreaming }.maxByOrNull { it.guaranteedLakh })
                    continue
                }
                if (s.productionFundingGap()>0) { status="funding";break@outer }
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
                val events=f.eventLedger.decisions
                out?.println(listOf(policy,"film",level,seed,i,detail.id,story.genre,budget,story.fee,bid,h.cost+story.fee,h.revenue,h.rights,h.gross,h.quality,h.delay,events.size,events.count { it.eventId.startsWith("CE-") },s.career.cash,s.gameDay,"released").joinToString(","))
                break
            }
        }
        if (out==null) check(s.history.size==count)
        out?.println("$policy,end,$level,$seed,${s.history.size},,,${initial},,,,,,,,,,,${s.career.cash},${s.gameDay},$status")
    }
}
