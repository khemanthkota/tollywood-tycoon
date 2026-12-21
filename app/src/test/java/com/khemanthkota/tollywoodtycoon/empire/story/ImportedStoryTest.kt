package com.khemanthkota.tollywoodtycoon.empire

import java.io.File
import org.junit.Test
import kotlin.math.roundToInt

class ImportedStoryTest {
    private val imported = StoryScript.entries.filter { it.detail != null }

    @Test fun idsAndContractsSurviveSaveRoundTrips() {
        check(imported.size == 1000)
        val library = StoryLibrary(StoryScript.entries.toSet(), imported.associateWith { it.fee })
        check(StoryLibraryPersistence.decode(StoryLibraryPersistence.encode(library)) == library)
        check(StoryScript.LAST_CONVOY.ordinal == 0)
        val ids = mutableSetOf<String>()
        for (story in imported) {
            val row = story.detail!!
            check(row.roles.size >= 3 && row.roles.first().contains("antagonist"))
            val descriptions = SupportingRole.entries.map { supportingCharacter(it, story.genre, story)!!.description }
            check(descriptions.toSet() == row.roles.take(3).toSet())
            check(row.days.all { it > 0 } && row.locations > 0 && row.background >= 0)
            check(row.minimum <= row.recommended && row.recommended <= row.premium)
            check(row.id.replace('-', '_') == story.name)
            for (stage in EventStage.entries) {
                for (event in row.selected(stage, 42)) {
                    check(ids.add(event.id))
                    val queued = EventLedger().queue(event)
                    check(EmpireEventPersistence.decode(EmpireEventPersistence.encode(queued)) == queued)
                    check(EmpireEventCatalog.find(event.id) == event)
                    val settled = queued.resolve(event, event.choices.first().id, 1, 10000)
                    check(runCatching { settled.queue(event) }.isFailure)
                }
            }
        }
        check(ids.isNotEmpty())
    }

    @Test fun nativeReleaseSmokeTest() {
        for (level in EconomicDifficulty.entries) run(level, 30001, 1, imported[1], null)
    }

    // Opt in with an absolute destination outside the repository. No test files in source.
    @Test fun economicSweep() {
        val path = System.getenv("CE_STORY_AUDIT") ?: return
        File(path).printWriter().use { out ->
            out.println("type,difficulty,seed,index,id,genre,price,rights,bid,cost,revenue,ott,gross,quality,delay,events,custom,cash,day,status")
            for (level in EconomicDifficulty.entries) {
                imported.forEachIndexed { i, story -> run(level, 30000 + i, 1, story, out) }
                for (seed in 60000 until 60100) run(level, seed, 10, null, out)
                imported.forEachIndexed { i, story ->
                    if (story.detail!!.minimum <= 50) run(level, 40000+i, 1, story, out, true)
                }
                for (seed in 60000 until 60100) run(level, seed+10000, 10, null, out, true)
                out.flush()
            }
        }
    }

    private fun run(level: EconomicDifficulty, seed: Int, count: Int, one: StoryScript?, out: java.io.PrintWriter?, economy: Boolean = false) {
        val start = if (one == null) 0 else StoryMarketplace.nextOfferDay(one, 0)!!
        var s = newStudioSave(seed, level).copy(gameDay = start)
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
            val slate = StoryMarketplace.slate(s.gameDay).filter { it.detail != null && it !in seen }
            val candidates = slate.filter { it.detail!!.recommended >= if (economy) 100.0 else 240.0 }.sortedBy { it.fee }
            val pool = candidates.ifEmpty { slate }
            val story = one ?: pool[(seed+i) % minOf(6, pool.size)]
            val detail = story.detail!!
            val generation = s.generationalRoster()
            val cast = generation.performers.filter { s.talentRoster.isAvailable(it, s.career.completed) }
            fun pick(role: LeadRole) = cast.filter { it.role == role }.minBy { if (economy) it.fee * 1000 - it.skill else it.fee - it.skill }
            val director = generation.directors.filter { it.requiredFilms <= s.career.completed }.minBy { if (economy) it.fee * 1000 - it.skill else it.fee - it.skill }
            val budget = if (economy && one != null) 50 else detail.recommended.roundToInt()
            val plan = FilmPlan("Project $i", story.genre, pick(LeadRole.ACTOR), director, budget,
                otherLead = pick(LeadRole.ACTRESS), itemizedBudget = true)
            val movie = Production(plan, false, seed, script = story)
            val budgetRoom = s.productionReserves().let { it.cash.toLong() - story.fee - it.payroll - plan.chargeableBase }
            if (budgetRoom < 0) { status = "funding"; break }
            val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION, budgetRoom, budget, s.resourceMarket(movie))
            val bid = plan.chargeableBase + crew.cost + story.fee
            val purchased = s.acquireStory(story, s.career.cash.toLong())
            val green = if (economy && one != null && bid > budget) null else purchased?.greenlight(plan, story, null, s.gameDay + (0..2).sumOf(movie::duration), crew)
            if (green == null) {
                status = "rejected"
                out?.println("blocked,$level,$seed,$i,${detail.id},${story.genre},$budget,${story.fee},$bid,,,,,,,,,${s.career.cash},${s.gameDay},$status")
                break
            }
            s = green
            cash -= story.fee
            check(cash == s.career.cash.toLong() && seen.add(story))
            val first = s.gameDay
            while (true) {
                check(s.gameDay - first < 1500)
                val f = s.pending!!
                val event = ProductionEventSchedule.due(s.stage, f, s.gameDay, s.stageReadyDay, s.releaseDay)
                if (event != null) {
                    val room = (cash - s.activeCommitment() - s.parkedCommitments()).coerceIn(0,30).toInt()
                    val choice = event.choices.filter { it.cost <= room }.maxByOrNull { if (economy) it.quality - it.cost*4 else it.quality*4-it.cost }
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
                val p=checkNotNull(s.settlePremiere(f))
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
                val events=f.eventLedger.decisions
                out?.println(listOf("film",level,seed,i,detail.id,story.genre,budget,story.fee,bid,h.cost+story.fee,h.revenue,h.rights,h.gross,h.quality,h.delay,events.size,events.count { it.eventId.startsWith("CE-") },s.career.cash,s.gameDay,"released").joinToString(","))
                break
            }
        }
        if (out==null) check(s.history.size==count)
        out?.println("end,$level,$seed,${s.history.size},,,${initial},,,,,,,,,,,${s.career.cash},${s.gameDay},$status")
    }
}
