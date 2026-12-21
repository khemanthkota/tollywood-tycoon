package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** Exact daily receipts are saved in rupees; the UI converts to lakh only for display. */
internal data class SandboxBoxOfficeDay(
    val day:Int,val gross:Long,val studioShare:Long,val tickets:Int,val capacity:Int,val screens:Int,val shows:Int,
    val ticketPrice:Price?=null,val screenRequest:Int=100,val promoted:Boolean=false,val distributor:SandboxDistributor?=null
) {
    val occupancy:Int get()=if(capacity==0)0 else (100.0*tickets/capacity).roundToInt()
    fun encode()=JSONArray(listOf(day,gross,studioShare,tickets,capacity,screens,shows,ticketPrice?.name ?: "",screenRequest,promoted,distributor?.name ?: ""))
    companion object {
        fun decode(a:JSONArray)=SandboxBoxOfficeDay(a.getInt(0),a.getLong(1),a.getLong(2),a.getInt(3),a.getInt(4),a.getInt(5),a.getInt(6),a.optString(7).takeIf{it.isNotBlank()}?.let(Price::valueOf),a.optInt(8,100),a.optBoolean(9),a.optString(10).takeIf{it.isNotBlank()}?.let(SandboxDistributor::valueOf))
    }
}
internal data class SandboxLiveRelease(
    val releaseDay:Int,val quality:Int,val cost:Int,val rights:Int,val rightsDueDay:Int,
    val rightsPaid:Boolean,val picture:Picture,val castAppeal:Int,val track:Track?,
    val days:List<SandboxBoxOfficeDay> = emptyList(),
    val priceOverride:Price?=null,val screenRequest:Int=100,val promotionUntil:Int=0,val promotionSpend:Int=0,
    val distributor:SandboxDistributor=SandboxDistributor.STANDARD,val ottBuyer:String?=null,
    val ottQuotes:Map<String,SandboxOttQuote> = emptyMap()
) {
    init {
        require(releaseDay>=0&&rightsDueDay>=releaseDay&&days.size<=ExhibitionRun.DURATION)
        require(days.withIndex().all { (index,row)->row.day==releaseDay+index })
        require(if(track==null)days.isEmpty() else track.age==days.size)
        require(screenRequest in 0..100&&promotionUntil>=0&&promotionSpend>=0)
    }
    val direct get()=track==null
    val theatricalComplete get()=direct||days.size==ExhibitionRun.DURATION
    val complete get()=theatricalComplete&&(rights==0||rightsPaid)
    val grossLakh get()=((track?.paid ?: 0L)/100000.0).roundToInt()
    val studioShareLakh get()=((track?.net ?: 0L)/100000.0).roundToInt()
    val recognizedRights get()=if(rightsPaid)rights else 0
    val totalCost:Int get()=Math.addExact(cost,promotionSpend)
    val profit get()=studioShareLakh.toLong()+recognizedRights-totalCost
    fun effectivePrice():Price?=priceOverride ?: track?.let{it.plan.price(it.age)}
    fun promotedOn(day:Int):Boolean=promotionUntil>0&&day in promotionUntil-LiveDistribution.PROMOTION_DAYS until promotionUntil
    fun canPromote(day:Int):Boolean=!theatricalComplete&&day==releaseDay+days.size&&
        day>=promotionUntil&&ExhibitionRun.DURATION-days.size>=LiveDistribution.PROMOTION_DAYS
    val effectiveScreenCap get()=minOf(screenRequest,distributor.screenCap)
    fun distributionPicture():Picture=distributor.share?.let{picture.copy(share=it)} ?: picture
    val totalTickets get()=days.sumOf{it.tickets}
    fun sample():EmpireSimulationSample {
        var cumulative=0L
        var previous=0
        val daily=days.map { row ->
            cumulative+=row.gross
            val total=(cumulative/100000.0).roundToInt()
            (total-previous).also { previous=total }
        }
        return EmpireSimulationSample(quality,grossLakh,studioShareLakh,recognizedRights,totalCost,releaseDay,daily,totalTickets)
    }
    fun encode()=JSONObject().apply{
        put("day",releaseDay);put("quality",quality);put("cost",cost);put("rights",rights)
        put("due",rightsDueDay);put("paid",rightsPaid);put("appeal",castAppeal)
        put("picture",JSONArray(listOf(picture.fame,picture.director,picture.q,picture.ads,picture.runtime,picture.share,picture.review,picture.overseas)))
        track?.let{put("track",it.encode())}
        priceOverride?.let{put("priceOverride",it.name)}
        put("screenRequest",screenRequest);put("promotionUntil",promotionUntil);put("promotionSpend",promotionSpend)
        put("distributor",distributor.name);ottBuyer?.let{put("ottBuyer",it)}
        put("ottQuotes",JSONObject().apply{ottQuotes.forEach{(buyer,quote)->put(buyer,quote.encode())}})
        put("days",JSONArray().apply { days.forEach { put(it.encode()) } })
    }
    companion object {
        fun decode(j:JSONObject):SandboxLiveRelease {
            val p=j.getJSONArray("picture");val rows=j.getJSONArray("days")
            return SandboxLiveRelease(j.getInt("day"),j.getInt("quality"),j.getInt("cost"),j.getInt("rights"),
                j.getInt("due"),j.getBoolean("paid"),Picture(p.getInt(0),p.getInt(1),p.getInt(2),p.getInt(3),p.getInt(4),p.getInt(5),p.getInt(6),p.getBoolean(7)),
                j.getInt("appeal"),j.optJSONObject("track")?.let(Track::decode),
                List(rows.length()){SandboxBoxOfficeDay.decode(rows.getJSONArray(it))},
                j.optString("priceOverride").takeIf{it.isNotBlank()}?.let(Price::valueOf),j.optInt("screenRequest",100),
                j.optInt("promotionUntil"),j.optInt("promotionSpend"),
                SandboxDistributor.valueOf(j.optString("distributor",SandboxDistributor.STANDARD.name)),j.optString("ottBuyer").takeIf{it.isNotBlank()},
                j.optJSONObject("ottQuotes")?.let{quotes->quotes.keys().asSequence().associateWith{SandboxOttQuote.decode(quotes.getJSONObject(it))}} ?: emptyMap())
        }
    }
}

/** All actions apply before the next collection day and never modify historical receipts. */
internal sealed interface SandboxDistributionAction {
    data class SetPrice(val price:Price?):SandboxDistributionAction
    data class SetScreens(val percent:Int):SandboxDistributionAction
    data class SetDistributor(val distributor:SandboxDistributor):SandboxDistributionAction
    data class CounterOtt(val buyer:String):SandboxDistributionAction
    data class AcceptOtt(val buyer:String):SandboxDistributionAction
    object Promote:SandboxDistributionAction
}
