package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.roundToInt

/** Independent, finite movie experiments. No CareerStore, wallet, bookings, or unlock state. */
internal data class EmpireSimulationSpec(
    val title: String,
    val actor: Talent,
    val actress: Talent,
    val director: Director,
    val genre: Genre,
    val story: StoryScript?,
    val targetBudget: Int = 500,
    val crew: CraftInvestment = CraftInvestment.OUTSOURCED,
    val releaseDay: Int = 180,
    val availableScreens: Int = 100,
    val competitors: Int = 0,
    val demandPercent: Int = 100,
    val holiday: Boolean = false,
    val openingPrice: Price = Price.Standard,
    val laterPrice: Price = Price.Standard,
    val reach: Reach = Reach.Maximum,
    val window: Int = 3,
    val incident: Response? = null,
    val extraExpense: Int = 0,
    val additionalDelay: Int = 0,
    val rightsFee: Int = 0,
    val directStreaming: Boolean = false,
    val seed: Int = 1,
    val repetitions: Int = 1,
    val campusAssets: CraftAssets? = null,
    val equipmentSettings: Map<FilmCraft,SandboxEquipmentSample> = emptyMap(),
    val stageQuality: Int = 0,
    val streamingWindowDays:Int=28,
)

internal data class EmpireSimulationSample(
    val quality: Int, val gross: Int, val studioShare: Int, val rights: Int,
    val cost: Int, val releaseDay: Int, val dailyGross: List<Int>, val tickets: Int,
) {
    val profit: Long get() = studioShare.toLong() + rights - cost
}

internal data class EmpireSimulationReport(val spec: EmpireSimulationSpec, val samples: List<EmpireSimulationSample>) {
    val meanProfit: Long get() = samples.sumOf { it.profit } / samples.size
    val profitable: Int get() = samples.count { it.profit >= 0 }
    val withinTarget: Int get() = samples.count { it.cost <= spec.targetBudget }
}

/** Independent paired trials: isolate movie choices under the baseline release environment. */
internal data class EmpireSimulationComparison(
    val baseline: EmpireSimulationReport,
    val challenger: EmpireSimulationReport,
) {
    init { require(baseline.samples.size == challenger.samples.size) }
    val deltas: List<Long> get() = baseline.samples.zip(challenger.samples) { a,b -> b.profit-a.profit }
    val averageDelta: Long get() = deltas.sum()/deltas.size
    val wins: Int get() = deltas.count { it>0 }
    val ties: Int get() = deltas.count { it==0L }
    val losses: Int get() = deltas.count { it<0 }
}

internal fun EmpireSimulationSpec.matchMarketFrom(reference: EmpireSimulationSpec): EmpireSimulationSpec = copy(
    releaseDay=reference.releaseDay,availableScreens=reference.availableScreens,
    competitors=reference.competitors,demandPercent=reference.demandPercent,holiday=reference.holiday,
    openingPrice=reference.openingPrice,laterPrice=reference.laterPrice,reach=reference.reach,window=reference.window,
    incident=reference.incident,additionalDelay=reference.additionalDelay,directStreaming=reference.directStreaming,
    seed=reference.seed,repetitions=reference.repetitions,
)

internal object EmpireSimulationEngine {
    fun compare(baseline:EmpireSimulationSpec,challenger:EmpireSimulationSpec):EmpireSimulationComparison {
        val control=baseline.copy(seed=challenger.seed,repetitions=challenger.repetitions)
        return EmpireSimulationComparison(run(control),run(challenger.matchMarketFrom(control)))
    }

    private class Prepared(val spec:EmpireSimulationSpec,val day:Int,val plan:FilmPlan,
        val calendar:ReleaseMarketCalendar,val raw:FilmResult,val cost:Int,val seed:Int) {
        val picture=raw.picture()
        val review=kotlin.random.Random(seed xor 0x5A17).let { rng ->
            (picture.q+rng.nextInt(-20,21)+rng.nextInt(-20,21)).coerceIn(0,100)
        }
        var track=Track(Rollout(spec.openingPrice,spec.laterPrice,spec.window,spec.reach),picture.runtime,review=review)
        val gross=mutableListOf<Int>()
        var tickets=0
        fun forecast(date:Int)=calendar.forecast(date,"Telugu",plan.castAppeal,spec.availableScreens,genre=spec.genre)
        fun order(date:Int):Order {
            val f=forecast(date)
            val pressure=f.demandMultiplier*spec.demandPercent/100.0/(1+f.rivals.sumOf { it.appeal/100.0 }*.35)
            return Order(picture.copy(review=review),track,pressure)
        }
        fun sample():EmpireSimulationSample=if(spec.directStreaming)
            EmpireSimulationSample(raw.quality,0,0,raw.rights,cost,day,emptyList(),0)
        else EmpireSimulationSample(raw.quality,(track.paid/100000.0).roundToInt(),
            (track.net/100000.0).roundToInt(),raw.rights,cost,day,gross.toList(),tickets)
    }

    private fun marketCalendar(spec:EmpireSimulationSpec,day:Int):ReleaseMarketCalendar {
        val rivals=List(spec.competitors) { i ->
            AnnouncedRelease("sandbox-$i","Rival ${i+1}",day,"Telugu",70,8)
        }
        return ReleaseMarketCalendar(
            holidays=if(spec.holiday) List(3) { MarketHoliday(day+it,"Scenario festival","Telugu",.55) } else emptyList(),
            releases=rivals,startWeekday=3)

    }

    /** Initialize the immutable release conditions exactly once when a calendar film premieres. */
    fun openLive(spec:EmpireSimulationSpec):SandboxLiveRelease {
        require(spec.repetitions==1)
        val p=prepare(spec,0)
        val due=p.day+if(spec.directStreaming)0 else spec.streamingWindowDays
        return SandboxLiveRelease(p.day,p.raw.quality,p.cost,p.raw.rights,due,p.raw.rights==0||due==p.day,
            p.picture.copy(review=p.review),p.plan.castAppeal,if(spec.directStreaming)null else p.track)
    }

    /** Process a single day using one common cinema circuit. Past rows are never recalculated. */
    fun collectLiveDay(date:Int,entries:Map<String,Pair<EmpireSimulationSpec,SandboxLiveRelease>>):Map<String,SandboxLiveRelease> =
        playMarketDay(date, entries, emptyList()).first

    fun playMarketDay(
        date: Int, entries: Map<String, Pair<EmpireSimulationSpec, SandboxLiveRelease>>,
        studios: List<SandboxStudio>
    ): Pair<Map<String, SandboxLiveRelease>, List<SandboxStudio>> {
        // Negative order IDs keep studio bookings separate from player project indices.
        val rivals = studios.mapIndexedNotNull { index, studio ->
            val film = studio.film ?: return@mapIndexedNotNull null
            if (film.daysToOpen > 0) null else
                -1 - index to Order(film.picture, film.track, screenLimit = film.screenCap)
        }.toMap()
        var receipts = emptyMap<Int, DayBook>()
        val result=entries.mapValues { (_,pair)->
            val r=pair.second
            if(!r.rightsPaid&&date+1>=r.rightsDueDay)r.copy(rightsPaid=true) else r
        }.toMutableMap()
        val active=entries.keys.filter { id->
            val r=entries.getValue(id).second
            !r.theatricalComplete&&date==r.releaseDay+r.days.size
        }
        // Refuse a skipped collection day rather than silently changing past revenue.
        require(entries.values.none { (_,r)->!r.theatricalComplete&&date>r.releaseDay+r.days.size })
        val forecasts=active.associateWith { id->
            val (spec,r)=entries.getValue(id)
            marketCalendar(spec,r.releaseDay).forecast(date,"Telugu",r.castAppeal,spec.availableScreens,genre=spec.genre)
        }
        fun collect(group:List<String>,screens:Int,holiday:Boolean, market:Boolean = false){
            if(group.isEmpty() && rivals.isEmpty())return
            val orders=group.mapIndexed { index,id->
                val (spec,r)=entries.getValue(id)
                val f=forecasts.getValue(id)
                val pressure=f.demandMultiplier*spec.demandPercent/100.0/(1+f.rivals.sumOf { it.appeal/100.0 }*.35)
                index to Order(r.distributionPicture(),requireNotNull(r.track),pressure,promo=r.promotedOn(date),screenLimit=r.effectiveScreenCap,priceOverride=r.priceOverride)
            }.toMap()
            val bookings=Circuit.play(date,screens,holiday,if(market) orders + rivals else orders,rate=Prices.rate)
            if (market) receipts = bookings
            group.forEachIndexed { index,id->
                val b=bookings.getValue(index)
                val r=result.getValue(id)
                result[id]=r.copy(track=b.next(),days=r.days+SandboxBoxOfficeDay(date,b.gross,b.producer,b.sold,b.capacity,b.screens,b.shows,r.effectivePrice(),r.effectiveScreenCap,r.promotedOn(date),r.distributor))
            }
        }
        val eligible=active.filter { entries.getValue(it).let{(spec,r)->spec.availableScreens>0&&r.effectiveScreenCap>0} }
        collect(eligible,eligible.minOfOrNull{forecasts.getValue(it).availableScreens} ?: 100,eligible.any{forecasts.getValue(it).holidays.isNotEmpty()}, market = true)
        active.filterNot{it in eligible}.forEach{collect(listOf(it),0,forecasts.getValue(it).holidays.isNotEmpty())}
        return result to studios.mapIndexed { index, studio -> studio.finishDay(receipts[-1 - index]) }
    }

    private fun prepare(spec:EmpireSimulationSpec,index:Int):Prepared {
        require(spec.actor.role == LeadRole.ACTOR && spec.actress.role == LeadRole.ACTRESS)
        require(spec.story == null || spec.story.genre == spec.genre)
        require(spec.title.isNotBlank() && spec.targetBudget in 0..10_000_000)
        require(spec.repetitions in 1..50 && spec.releaseDay in 0..36_500)
        require(spec.availableScreens in 0..100 && spec.competitors in 0..8 && spec.demandPercent in 0..200)
        require(spec.extraExpense in 0..10_000_000 && spec.rightsFee in 0..10_000_000 && spec.additionalDelay in 0..3650)
        require(spec.stageQuality in -6..6)
        require(spec.streamingWindowDays in listOf(0,28,56,90))
        require(spec.crew == CraftInvestment.FREELANCE || spec.crew == CraftInvestment.OUTSOURCED)
        val day = spec.releaseDay + spec.additionalDelay + (spec.incident?.delay ?: 0)
        val base = FilmPlan(spec.title.take(80), spec.genre, spec.actor, spec.director, 500,
            otherLead=spec.actress,itemizedBudget=true,indexTerms=true,pricing=Prices.basis(day)).scoped(spec.story)
        // The target is a comparison only. Funding never blocks a simulation; use a safe internal
        // headroom for the shared engine's bounded Int accounting, not a persistent cash balance.
        val plan=base.copy(budget=base.minimumCost,originalBudget=base.minimumCost)
        val assets=spec.campusAssets ?: CraftAssets()
        val ready=assets.sandboxReadyRoles()
        val operationAdjustment=sandboxEquipmentQualityAdjustment(spec.equipmentSettings,spec.campusAssets,spec.genre)
        val choices=FilmCraft.entries.associateWith { role ->
            when {
                role in contractedTalentCrafts -> CraftInvestment.CONTRACTED_TALENT
                role in ready -> CraftInvestment.IN_HOUSE
                else -> spec.crew
            }
        }
        val calendar=marketCalendar(spec,day)
        fun forecast(date:Int)=calendar.forecast(date,"Telugu",plan.castAppeal,spec.availableScreens,genre=spec.genre)
        val market=forecast(day)
        val rights=if(spec.rightsFee>0 || spec.directStreaming)
            RightsBook().accept(RightsOffer("Scenario streaming deal",RightsCategory.OTT,spec.rightsFee,
                directStreaming=spec.directStreaming)) else RightsBook()
        val seed=spec.seed+index*104729
        val career=Career(cash=100_000_000,completed=maxOf(15,spec.actor.requiredFilms,spec.actress.requiredFilms,spec.director.requiredFilms),
            seed=seed,rivals=emptyList())
        val started=EmpireEngine.start(career,plan,script=spec.story,
            originalPremise=if(spec.story==null) spec.title.take(80) else null).copy(event=spec.incident!=null)
        val quoteMarket=CraftQuoteMarket.forProduction(day,started)
        val fees=choices.filterKeys { it !in contractedTalentCrafts }.mapValues { (role,source) ->
            // No vendor-availability checks: use the engine's indicative rates.
            quoteMarket.fee(role,source)
        }
        val movie=started.copy(craftFees=fees)
        val raw=EmpireEngine.finishWithRights(career,movie,spec.incident,choices,rights,market,craftAssets=assets,sandboxOperationQuality=operationAdjustment,sandboxStageQuality=spec.stageQuality).second
        val storyFee=spec.story?.let { Prices.at(it.fee,day) } ?: 0
        val cost=raw.cost+storyFee+spec.extraExpense
        return Prepared(spec,day,plan,calendar,raw,cost,seed)
    }

    /** Ordinary single-film runs use exactly the same exhibition path as shared slates. */
    fun run(spec:EmpireSimulationSpec):EmpireSimulationReport =
        EmpireSimulationReport(spec,List(spec.repetitions.also { require(it in 1..50) }) { i ->
            play(listOf(prepare(spec,i))).single()
        })

    /** All overlapping films are orders in one Circuit.play call per day.
     * Pool size follows the most restrictive active forecast; zero-screen and streaming films never compete. */
    fun runSlate(specs:List<EmpireSimulationSpec>):List<EmpireSimulationSample> {
        require(specs.all { it.repetitions==1 })
        return play(specs.map { prepare(it,0) })
    }

    private fun play(films:List<Prepared>):List<EmpireSimulationSample> {
        // Process only actual exhibition dates, even when projects span many years.
        val dates=films.filterNot { it.spec.directStreaming }.flatMap { movie ->
            (movie.day until movie.day+ExhibitionRun.DURATION).toList()
        }.distinct().sorted()
        for(date in dates){
            val active=films.indices.filter { index ->
                val m=films[index]
                !m.spec.directStreaming && date>=m.day && date<m.day+ExhibitionRun.DURATION
            }
            val eligible=active.filter { films[it].spec.availableScreens>0 }
            val excluded=active.filterNot { it in eligible }
            fun book(group:List<Int>,screens:Int,holiday:Boolean){
                if(group.isEmpty())return
                val orders=group.associateWith { films[it].order(date) }
                val bookings=Circuit.play(date,screens,holiday,orders,rate=Prices.rate)
                for(index in group){
                    val movie=films[index]
                    val result=bookings.getValue(index)
                    val previous=(movie.track.paid/100000.0).roundToInt()
                    movie.track=result.next()
                    movie.gross+=(movie.track.paid/100000.0).roundToInt()-previous
                    movie.tickets+=result.sold
                }
            }
            if(eligible.isNotEmpty()){
                val forecasts=eligible.map { films[it].forecast(date) }
                book(eligible,forecasts.minOf { it.availableScreens },forecasts.any { it.holidays.isNotEmpty() })
            }
            // Preserve the day-by-day track for films with no allocated theatrical screens.
            for(index in excluded)book(listOf(index),0,films[index].forecast(date).holidays.isNotEmpty())
        }
        return films.map { it.sample() }
    }
}
