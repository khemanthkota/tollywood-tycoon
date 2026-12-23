package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Auction cast, budget and result math; caller owns authentication and room state. */
object AuctionRules {
    fun submittedMovie(contracts: JSONArray, budget: Int, m: JSONObject): JSONObject {
        val ids=m.optJSONArray("ids")?:JSONArray();val selected=mutableListOf<JSONObject>();val used=mutableSetOf<Int>()
        for(i in 0 until ids.length()) {val n=ids.optInt(i,-1);if(n<0||n>=contracts.length()||!used.add(n))error("Invalid cast");selected.add(contracts.getJSONObject(n))}
        if(selected.count{it.optString("kind")=="director"}!=1||selected.none{it.optString("kind")=="actor"}||selected.none{it.optString("kind")=="actress"})error("Select exactly one director and at least one actor and actress")
        val uniqueCast=selected.map{it.optString("kind")+"|"+it.optString("name").replace(Regex(" · Contract [2-6]$"),"")}.toSet();if(uniqueCast.size!=selected.size)error("Do not select duplicate contracts for the same celebrity in one role")
        val cast=selected.sumOf{it.optInt("price")};val production=m.optInt("production",-1)
        if(production<kotlin.math.ceil(cast*.3).toInt()||production>budget)error("Invalid production budget")
        return JSONObject().put("castCost",cast).put("production",production).put("title",m.optString("title","Untitled Film").trim().take(70))
            .put("cast",JSONArray(selected.map{JSONObject(it.toString())}))
    }
    private class Star(entry: JSONObject) {
        val name: String = entry.optString("name")
        val rating = entry.optInt("rating", DEFAULT_RATING)
        val traits = entry.optString("traits").split(' ').filter { it.isNotBlank() }
    }
    /** Ratings stay on the host. Players, TVs and guests see the star's name and price only. */
    fun publicEntry(entry: JSONObject): JSONObject = JSONObject(entry.toString()).apply { remove("rating"); remove("traits") }

    private fun overlap(a: Star, b: Star) = a.traits.count { it in b.traits }
    /** Same 32-bit text hash as the one-phone auction, so a cast has the same release luck in both. */
    private fun hash(text: String): Long {
        var h = -2128831035
        for (c in text) h = (h xor c.code) * 16777619
        return h.toLong() and 0xffffffffL
    }
    /**
     * Fictional box office, matching evaluate() in scripts/auction/standalone.js.
     * The highest-rated actor and actress lead, so the order in which contracts were won does not matter.
     */
    fun boxOffice(cast: JSONArray, production: Int): Double {
        val entries = (0 until cast.length()).map { cast.getJSONObject(it) }
        fun stars(kind: String) = entries.filter { it.optString("kind") == kind }.map(::Star).sortedByDescending { it.rating }
        val director = stars("director").first(); val actors = stars("actor"); val actresses = stars("actress")
        val hero = actors.first(); val heroine = actresses.first()
        val synergy = minOf(10.0, 2.2 * overlap(director, hero) + 1.3 * overlap(director, heroine) + .8 * overlap(hero, heroine))
        val score = maxOf(12.0, 32 + 2.35 * (hero.rating - 75) + .55 * (heroine.rating - 75) + 2.2 * synergy)
        val extras = actors.drop(1).sumOf { maxOf(0.0, (it.rating - 70) * .14 + overlap(director, it) * .5) } +
            actresses.drop(1).sumOf { maxOf(0.0, (it.rating - 70) * .09 + overlap(director, it) * .3) }
        val release = .9 + (hash((listOf(director) + actors + actresses).joinToString("|") { it.name }) % 2100) / 10000.0
        val directorFactor = maxOf(.55, 1 + (director.rating - 82) * .028)
        return minOf(260.0, (score + minOf(25.0, extras)) * 1.10 * (.65 + minOf(.35, production / 25.0 * .35)) * release * directorFactor)
    }
    private fun round(value: Double) = kotlin.math.round(value * 100.0) / 100.0

    /** [spent] is everything the player paid in the auction, including stars left out of the movie. */
    fun score(name: String, spent: Int, movie: JSONObject?): JSONObject {
        val total = spent + (movie?.getInt("production") ?: 0)
        val collections = round(movie?.let { boxOffice(it.getJSONArray("cast"), it.getInt("production")) } ?: 0.0)
        val profit = round(collections - total)
        return JSONObject().put("name",name).put("title",movie?.optString("title","Untitled Film") ?: "No movie").put("noMovie",movie==null)
            .put("totalCost",total).put("collections",collections).put("profit",profit)
            .put("roi",round(if(total>0)profit/total*100.0 else 0.0))
    }
    /** Used for a name typed by the host that is not in the built-in rosters. */
    const val DEFAULT_RATING = 80
}
