package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Auction lots, bid clock and sold/unsold history are separate from connection authorization. */
class AuctionLotState {
    var lot:JSONObject?=null; private set
    var highId:String?=null; private set
    var highAmount=0; private set
    /** End of the clock. With three calls this covers all of them, and every bid starts the calls again. */
    var deadline=0L; private set
    private var callMillis=0L
    private var pausedLeft:Long?=null
    val paused get()=pausedLeft!=null
    /** Seconds for one call, or 0 when this lot does not use three calls. */
    val callSeconds get()=(callMillis/1000).toInt()
    val history=JSONArray()
    private val usedLots=mutableSetOf<String>()

    fun reset(){
        clearLot();usedLots.clear()
        while(history.length()>0)history.remove(0)
    }
    private fun clearLot(){lot=null;highId=null;highAmount=0;deadline=0;callMillis=0;pausedLeft=null}
    fun open(id:String,kind:String,name:String,automatic:Boolean,seconds:Int,now:Long,rating:Int=AuctionRules.DEFAULT_RATING,traits:String="",
             threeCalls:Boolean=false,films:String="",wiki:String="") {
        if(lot!=null)error("Finish current auction first")
        if(kind !in listOf("director","actor","actress")||name.isEmpty())error("Enter a valid celebrity")
        val key=kind+"|"+name
        if(!usedLots.add(key))error("This exact contract has already been auctioned. Choose another contract or celebrity.")
        lot=JSONObject().put("id",id).put("kind",kind).put("name",name)
            .put("rating",rating.takeIf{it in 1..100}?:AuctionRules.DEFAULT_RATING).put("traits",traits.take(80))
            .put("films",films.take(120)).put("wiki",wiki.take(80))
        highId=null;highAmount=0
        callMillis=if(threeCalls)seconds*1000L else 0
        // The reveal plays before the first call starts. Bids are welcome during it.
        deadline=if(threeCalls)now+REVEAL_MILLIS+CALLS*callMillis else if(automatic)now+seconds*1000L else 0
    }
    fun bid(playerId:String,budget:Int,expectedLotId:String?,expectedAmount:Int?,automatic:Boolean,now:Long) {
        if(lot==null)error("Bidding unavailable")
        if(paused)error("The host paused the auction")
        if(expired(now))error("Auction closed")
        if(playerId==highId)error("You already lead this auction")
        val amount=expectedAmount?:(highAmount+1)
        if((expectedLotId!=null&&expectedLotId!=lot?.optString("id"))||amount<=highAmount)
            error("The lot or price changed. Review the current bid.")
        if(budget<amount)error("Insufficient budget")
        highId=playerId;highAmount=amount
        if(callMillis>0)deadline=now+CALLS*callMillis
        else if(automatic&&deadline-now<5000)deadline=now+5000
    }
    fun resume(pausedMillis:Long){if(deadline>0)deadline+=pausedMillis.coerceAtLeast(0)}
    fun remaining(now:Long):Long?=if(deadline>0)pausedLeft?:(deadline-now).coerceAtLeast(0) else null
    fun expired(now:Long)=deadline>0&&!paused&&now>=deadline
    fun pause(now:Long){if(!paused)pausedLeft=remaining(now)}
    fun unpause(now:Long){pausedLeft?.let{deadline=now+it};pausedLeft=null}
    /** 0, 1 or 2 for going once, going twice and the final call. Null without three calls. */
    fun call(now:Long):Int?=if(callMillis==0L)null else (CALLS-((remaining(now)?:0)+callMillis-1)/callMillis).toInt().coerceIn(0,CALLS-1)
    /** Different stars and contracts shown so far, including the current one. */
    fun revealed():Int {
        val seen=(0 until history.length()).map{history.getJSONObject(it)}.map{it.optString("kind")+"|"+it.optString("lot")}.toMutableSet()
        lot?.let{seen.add(it.getString("kind")+"|"+it.getString("name"))}
        return seen.size
    }
    fun close(outcome:String){
        val closed=lot?:return
        history.put(JSONObject().put("lot",closed.getString("name")).put("kind",closed.getString("kind")).put("wiki",closed.optString("wiki"))
            .put("outcome",outcome).put("price",if(outcome=="Unsold")0 else highAmount).put("winner",if(outcome=="Unsold")"" else highId))
        if(outcome=="Unsold")usedLots.remove(closed.getString("kind")+"|"+closed.getString("name"))
        clearLot()
    }
    fun save(now:Long):JSONObject=JSONObject().put("lot",lot?:JSONObject.NULL).put("highId",highId?:JSONObject.NULL).put("highAmount",highAmount)
        .put("remaining",remaining(now)?:0L).put("timed",deadline>0).put("callMillis",callMillis).put("paused",paused).put("history",JSONArray(history.toString())).put("used",JSONArray(usedLots.toList()))
    /** The clock restarts from [now] with at least ten seconds, so returning players can still bid. */
    fun restore(saved:JSONObject,now:Long) {
        reset()
        lot=saved.optJSONObject("lot");highId=if(saved.isNull("highId"))null else saved.getString("highId");highAmount=saved.getInt("highAmount")
        deadline=if(saved.getBoolean("timed"))now+saved.getLong("remaining").coerceAtLeast(10_000) else 0
        callMillis=saved.optLong("callMillis");if(saved.optBoolean("paused"))pausedLeft=remaining(now)
        saved.getJSONArray("history").let{for(i in 0 until it.length())history.put(it.get(i))}
        saved.getJSONArray("used").let{for(i in 0 until it.length())usedLots.add(it.getString(i))}
    }
    companion object {
        const val CALLS=3
        const val REVEAL_MILLIS=4_000L
    }
}
