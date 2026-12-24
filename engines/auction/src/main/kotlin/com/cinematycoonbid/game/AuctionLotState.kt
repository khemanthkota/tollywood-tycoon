package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Auction lots, bid clock and sold/unsold history are separate from connection authorization. */
class AuctionLotState {
    var lot:JSONObject?=null; private set
    var highId:String?=null; private set
    var highAmount=0; private set
    var deadline=0L; private set
    val history=JSONArray()
    private val usedLots=mutableSetOf<String>()

    fun reset(){
        clearLot();usedLots.clear()
        while(history.length()>0)history.remove(0)
    }
    private fun clearLot(){lot=null;highId=null;highAmount=0;deadline=0}
    fun open(id:String,kind:String,name:String,automatic:Boolean,seconds:Int,now:Long,rating:Int=AuctionRules.DEFAULT_RATING,traits:String="") {
        if(lot!=null)error("Finish current auction first")
        if(kind !in listOf("director","actor","actress")||name.isEmpty())error("Enter a valid celebrity")
        val key=kind+"|"+name
        if(!usedLots.add(key))error("This exact contract has already been auctioned. Choose another contract or celebrity.")
        lot=JSONObject().put("id",id).put("kind",kind).put("name",name)
            .put("rating",rating.takeIf{it in 1..100}?:AuctionRules.DEFAULT_RATING).put("traits",traits.take(80))
        highId=null;highAmount=0
        deadline=if(automatic)now+seconds*1000L else 0
    }
    fun bid(playerId:String,budget:Int,expectedLotId:String?,expectedAmount:Int?,automatic:Boolean,now:Long) {
        if(lot==null)error("Bidding unavailable")
        if(deadline>0&&now>=deadline)error("Auction closed")
        if(playerId==highId)error("You already lead this auction")
        val amount=highAmount+1
        if((expectedLotId!=null&&expectedLotId!=lot?.optString("id"))||(expectedAmount!=null&&expectedAmount!=amount))
            error("The lot or price changed. Review the current bid.")
        if(budget<amount)error("Insufficient budget")
        highId=playerId;highAmount=amount
        if(automatic&&deadline-now<5000)deadline=now+5000
    }
    fun resume(pausedMillis:Long){if(deadline>0)deadline+=pausedMillis.coerceAtLeast(0)}
    fun remaining(now:Long):Long?=if(deadline>0)(deadline-now).coerceAtLeast(0) else null
    fun close(outcome:String){
        val closed=lot?:return
        history.put(JSONObject().put("lot",closed.getString("name")).put("outcome",outcome))
        if(outcome=="Unsold")usedLots.remove(closed.getString("kind")+"|"+closed.getString("name"))
        clearLot()
    }
    fun save(now:Long):JSONObject=JSONObject().put("lot",lot?:JSONObject.NULL).put("highId",highId?:JSONObject.NULL).put("highAmount",highAmount)
        .put("remaining",remaining(now)?:0L).put("timed",deadline>0).put("history",JSONArray(history.toString())).put("used",JSONArray(usedLots.toList()))
    /** The clock restarts from [now] with at least ten seconds, so returning players can still bid. */
    fun restore(saved:JSONObject,now:Long) {
        reset()
        lot=saved.optJSONObject("lot");highId=if(saved.isNull("highId"))null else saved.getString("highId");highAmount=saved.getInt("highAmount")
        deadline=if(saved.getBoolean("timed"))now+saved.getLong("remaining").coerceAtLeast(10_000) else 0
        saved.getJSONArray("history").let{for(i in 0 until it.length())history.put(it.get(i))}
        saved.getJSONArray("used").let{for(i in 0 until it.length())usedLots.add(it.getString(i))}
    }
}
