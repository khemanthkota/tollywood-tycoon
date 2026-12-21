package com.khemanthkota.tollywoodtycoon.empire
import kotlin.math.*

internal fun FilmResult.picture():Picture {
 val info=performance!!
 val cast=(info.leadAppeal+(credits?.leadActress?.appeal?:0)/4).coerceIn(0,100)
 val ad=productionDecisions.filter{it.eventId.startsWith("market_")}.sumOf{it.quality}
 return Picture(cast,credits?.let{buyer(it.director.name)}?:0,quality,ad,posterStory?.detail?.runtime?:120,info.studioSharePercent)
}
private fun FilmResult.order(t:Track,day:Int,f:ReleaseForecast):Order{
 val dist=exhibition?.distribution
 val pressure=f.demandMultiplier* (genre?.let{AudienceTrends.multiplier(it,day)}?:1.0)/(1+f.rivals.sumOf{it.appeal/100.0}*.35)
 return Order(picture().copy(runtime=t.runtime,review=t.review.takeIf{it>=0}?:quality),t,pressure,(dist?.promotionThrough?:-1)>=day,dist?.requestedPublicScreens?:100)
}
internal fun FilmResult.post(t:Track,b:DayBook):FilmResult{
 val old=exhibition!!;val i=t.age
 check(i==old.daysCollected && i in 0..27)
 val ledger=old.ledger?.let{it.saveSales().restoreSales()}?:Sales()
 ledger.sold[i]=b.sold;ledger.cash[i]=b.gross;ledger.shows[i]=b.shows;ledger.screens[i]=b.screens;ledger.cap[i]=b.capacity;ledger.adv[i]=b.advanced
 ledger.hire[i]=b.home;ledger.fees+=b.fee
 if(b.capacity>0)ledger.dates++
 val next=b.next()
 check(next.paid==ledger.total)
 val g=(next.paid/1e5).roundToInt()
 val e=old.copy(daysCollected=i+1,recordedDailyGross=old.recordedDailyGross+(g-gross),distribution=old.distribution?.copy(lastScreens=b.screens))

 return copy(gross=g,revenue=revenue+(next.net/1e5).roundToInt()-(t.net/1e5).roundToInt(),exhibition=e.copy(track=next,ledger=ledger))
}
internal fun Save.startShow(film:FilmResult,forecast:ReleaseForecast,bonus:TheatricalOttBonus?,strategy:Rollout?):FilmResult{
 if((pending?.plan?.pricing ?: 0)==0||film.credits==null||film.performance==null||film.performance!!.directStreaming)
     return ExhibitionRun.open(film,forecast,bonus)
 val m=film.picture()
 val noise=kotlin.random.Random(rosterSeed xor film.title.hashCode() xor gameDay)
 val critic=(m.q + noise.nextInt(-20,21)+noise.nextInt(-20,21)).coerceIn(0,100)
 val key=checkNotNull(pending).immutableID(rosterSeed)
 val t=Track(strategy?:m.suggest(),m.runtime,review=critic,batch=true,pid=key)
 val f=ReleaseSeasonPlanner.year(gameDay/365,"Telugu",0).forecast(gameDay,"Telugu",60,100)
 val run=ExhibitionRun(film.gross,film.revenue-film.rights,distribution=LiveDistribution(max(1,f.availableScreens),100,0),ottBonus=bonus)
 val raw=film.copy(gross=0,revenue=film.rights,exhibition=run)
 return raw.copy(exhibition=run.copy(track=t,ledger=Sales()))
}
internal fun Save.dailyShows(day:Int,f:ReleaseForecast):Map<Int,DayBook>{
 val orders=mutableMapOf<Int,Order>()
 history.forEachIndexed{i,film->
 val t=film.exhibition?.track
 if(t!=null&&t.age<28){
 check(day-film.actualReleaseDay==t.age+if(t.batch)1 else 0)
 orders[i]=film.order(t,if(t.batch)day-1 else day,f)
 }}
 if(orders.isEmpty())return emptyMap()
 val date=day-1
 val cal=ReleaseSeasonPlanner.year(date/365,"Telugu",0).forecast(date,"Telugu",60,100)
 val idx=orders.keys.sortedBy{val m=history[it];m.exhibition!!.track!!.pid.ifEmpty{"legacy:"+m.actualReleaseDay+":"+m.posterStory+":"+m.credits?.director?.name+":"+m.title}}
  val canonical=idx.indices.associateWith{val i=idx[it];val m=history[i];m.order(m.exhibition!!.track!!,date,cal)}
 val result=Circuit.play(date,cal.availableScreens,cal.holidays.isNotEmpty(),canonical,rate=Prices.rate)
 return result.mapKeys{idx[it.key]}
}
internal fun Save.changePrice(index:Int,price:Price):Save?{
 val film=history.getOrNull(index)?:return null;val run=film.exhibition?:return null
 val t=run.track?:return null
 if(t.age>=28)return null
 val n=run.copy(track=t.copy(plan=t.plan.copy(opening=price,later=price)))
 return copy(history=history.mapIndexed{i,h->if(i==index)h.copy(exhibition=n) else h})
}


internal fun Production.immutableID(roster:Int):String=java.util.UUID.nameUUIDFromBytes(listOf(roster,seed,script?.name,originalPremise,plan.cast.name,plan.otherLead?.name,plan.director.name).joinToString("|").toByteArray()).toString()
