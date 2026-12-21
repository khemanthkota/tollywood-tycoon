package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Auction cast, budget and result math; caller owns authentication and room state. */
internal object AuctionRules {
    fun submittedMovie(contracts: JSONArray, budget: Int, m: JSONObject): JSONObject {
        val ids=m.optJSONArray("ids")?:JSONArray();val selected=mutableListOf<JSONObject>();val used=mutableSetOf<Int>()
        for(i in 0 until ids.length()) {val n=ids.optInt(i,-1);if(n<0||n>=contracts.length()||!used.add(n))error("Invalid cast");selected.add(contracts.getJSONObject(n))}
        if(selected.count{it.optString("kind")=="director"}!=1||selected.none{it.optString("kind")=="actor"}||selected.none{it.optString("kind")=="actress"})error("Select exactly one director and at least one actor and actress")
        val uniqueCast=selected.map{it.optString("kind")+"|"+it.optString("name").replace(Regex(" · Contract [2-6]$"),"")}.toSet();if(uniqueCast.size!=selected.size)error("Do not select duplicate contracts for the same celebrity in one role")
        val cast=selected.sumOf{it.optInt("price")};val production=m.optInt("production",-1)
        if(production<kotlin.math.ceil(cast*.3).toInt()||production>budget)error("Invalid production budget")
        return JSONObject().put("castCost",cast).put("production",production).put("title",m.optString("title","Untitled Film").trim().take(70))
    }
    fun score(name: String, movie: JSONObject): JSONObject {
        val cast=movie.getInt("castCost");val production=movie.getInt("production");val total=cast+production
        // Fictional deterministic LAN game economy, not actual box office.
        val collections=kotlin.math.round((production*2.0+cast*1.25+22.0)*100.0)/100.0
        val profit=kotlin.math.round((collections-total)*100.0)/100.0
        return JSONObject().put("name",name).put("title",movie.optString("title","Untitled Film"))
                        .put("totalCost",total).put("collections",collections).put("profit",profit)
                        .put("roi",kotlin.math.round((if(total>0)profit/total*100.0 else 0.0)*100.0)/100.0)
    }
}
