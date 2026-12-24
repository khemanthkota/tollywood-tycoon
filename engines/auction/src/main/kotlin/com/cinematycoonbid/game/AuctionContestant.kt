package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Game-owned budget, contracts and movie submission; no socket or credential fields. */
class AuctionContestant(val id:String,val name:String) {
    var budget=100; private set
    private val contracts=JSONArray()
    private var movie:JSONObject?=null
    val submitted get()=movie!=null

    fun award(lot:JSONObject,amount:Int):Boolean {
        if(amount<0||amount>budget)return false
        val contract=JSONObject(lot.toString()).put("price",amount)
        contracts.put(contract)
        budget-=amount
        return true
    }
    fun submit(message:JSONObject) { movie=AuctionRules.submittedMovie(contracts,budget,message) }
    fun publicState():JSONObject=JSONObject().put("id",id).put("name",name).put("budget",budget)
        .put("contracts",JSONArray((0 until contracts.length()).map{AuctionRules.publicEntry(contracts.getJSONObject(it))}))
        .put("movie",if(submitted)JSONObject().put("submitted",true) else JSONObject.NULL)
    private fun score():JSONObject=AuctionRules.score(name,100-budget,movie)

    fun save():JSONObject=JSONObject().put("id",id).put("name",name).put("budget",budget)
        .put("contracts",JSONArray(contracts.toString())).put("movie",movie?:JSONObject.NULL)

    companion object {
        fun restore(saved:JSONObject)=AuctionContestant(saved.getString("id"),saved.getString("name")).apply {
            budget=saved.getInt("budget");movie=saved.optJSONObject("movie")
            saved.getJSONArray("contracts").let{for(i in 0 until it.length())contracts.put(it.getJSONObject(i))}
        }
        /** Without [final], every player must submit. With it, a player with no movie is ranked last with the loss they made. */
        fun rank(players:Collection<AuctionContestant>,final:Boolean=false):JSONArray {
            if(!final&&players.any{!it.submitted})error("Wait for all players")
            return JSONArray().apply {
                players.map{it.score()}.sortedWith(compareBy<JSONObject>{it.getBoolean("noMovie")}.thenByDescending{it.getDouble("profit")}).forEach{put(it)}
            }
        }
    }
}
