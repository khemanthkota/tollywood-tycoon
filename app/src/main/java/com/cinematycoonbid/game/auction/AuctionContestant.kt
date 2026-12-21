package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Game-owned budget, contracts and movie submission; no socket or credential fields. */
internal class AuctionContestant(val id:String,val name:String) {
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
        .put("contracts",JSONArray(contracts.toString()))
        .put("movie",if(submitted)JSONObject().put("submitted",true) else JSONObject.NULL)
    private fun score():JSONObject=AuctionRules.score(name,movie?:error("Wait for all players"))

    companion object {
        fun rank(players:Collection<AuctionContestant>):JSONArray {
            if(players.any{!it.submitted})error("Wait for all players")
            return JSONArray().apply {
                players.map{it.score()}.sortedByDescending{it.getDouble("profit")}.forEach{put(it)}
            }
        }
    }
}
