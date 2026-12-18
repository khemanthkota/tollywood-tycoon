package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** Exact daily receipts are saved in rupees; the UI converts to lakh only for display. */
internal data class SandboxBoxOfficeDay(
    val day:Int,val gross:Long,val studioShare:Long,val tickets:Int,val capacity:Int,val screens:Int,val shows:Int
) {
    val occupancy:Int get()=if(capacity==0)0 else (100.0*tickets/capacity).roundToInt()
    fun encode()=JSONArray(listOf(day,gross,studioShare,tickets,capacity,screens,shows))
    companion object {
        fun decode(a:JSONArray)=SandboxBoxOfficeDay(a.getInt(0),a.getLong(1),a.getLong(2),a.getInt(3),a.getInt(4),a.getInt(5),a.getInt(6))
    }
}
internal data class SandboxLiveRelease(
    val releaseDay:Int,val quality:Int,val cost:Int,val rights:Int,val rightsDueDay:Int,
    val rightsPaid:Boolean,val picture:Picture,val castAppeal:Int,val track:Track?,
    val days:List<SandboxBoxOfficeDay> = emptyList()
) {
    init {
        require(releaseDay>=0&&rightsDueDay>=releaseDay&&days.size<=ExhibitionRun.DURATION)
        require(days.withIndex().all { (index,row)->row.day==releaseDay+index })
        require(if(track==null)days.isEmpty() else track.age==days.size)
    }
    val direct get()=track==null
    val theatricalComplete get()=direct||days.size==ExhibitionRun.DURATION
    val complete get()=theatricalComplete&&(rights==0||rightsPaid)
    val grossLakh get()=((track?.paid ?: 0L)/100000.0).roundToInt()
    val studioShareLakh get()=((track?.net ?: 0L)/100000.0).roundToInt()
    val recognizedRights get()=if(rightsPaid)rights else 0
    val profit get()=studioShareLakh.toLong()+recognizedRights-cost
    val totalTickets get()=days.sumOf{it.tickets}
    fun sample():EmpireSimulationSample {
        var cumulative=0L
        var previous=0
        val daily=days.map { row ->
            cumulative+=row.gross
            val total=(cumulative/100000.0).roundToInt()
            (total-previous).also { previous=total }
        }
        return EmpireSimulationSample(quality,grossLakh,studioShareLakh,recognizedRights,cost,releaseDay,daily,totalTickets)
    }
    fun encode()=JSONObject().apply{
        put("day",releaseDay);put("quality",quality);put("cost",cost);put("rights",rights)
        put("due",rightsDueDay);put("paid",rightsPaid);put("appeal",castAppeal)
        put("picture",JSONArray(listOf(picture.fame,picture.director,picture.q,picture.ads,picture.runtime,picture.share,picture.review,picture.overseas)))
        track?.let{put("track",it.encode())}
        put("days",JSONArray().apply { days.forEach { put(it.encode()) } })
    }
    companion object {
        fun decode(j:JSONObject):SandboxLiveRelease {
            val p=j.getJSONArray("picture");val rows=j.getJSONArray("days")
            return SandboxLiveRelease(j.getInt("day"),j.getInt("quality"),j.getInt("cost"),j.getInt("rights"),
                j.getInt("due"),j.getBoolean("paid"),Picture(p.getInt(0),p.getInt(1),p.getInt(2),p.getInt(3),p.getInt(4),p.getInt(5),p.getInt(6),p.getBoolean(7)),
                j.getInt("appeal"),j.optJSONObject("track")?.let(Track::decode),
                List(rows.length()){SandboxBoxOfficeDay.decode(rows.getJSONArray(it))})
        }
    }
}
