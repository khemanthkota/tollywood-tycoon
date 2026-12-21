package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AuctionRulesTest {
    private fun contract(kind:String,name:String,price:Int)=JSONObject().put("kind",kind).put("name",name).put("price",price)
    private val cast=JSONArray(listOf(contract("director","D",10),contract("actor","A",12),contract("actress","B",8),contract("actor","A · Contract 2",9)))
    private fun request(ids:List<Int>,production:Int)=JSONObject().put("ids",JSONArray(ids)).put("production",production).put("title","Film")

    @Test fun validatesCastAndBudgetThenScoresWithOriginalEconomy() {
        val movie=AuctionRules.submittedMovie(cast,70,request(listOf(0,1,2),9))
        assertEquals(30,movie.getInt("castCost"))
        assertEquals(9,movie.getInt("production"))
        val score=AuctionRules.score("Player",movie)
        assertEquals(39,score.getInt("totalCost"))
        assertEquals(77.5,score.getDouble("collections"),0.001)
        assertEquals(38.5,score.getDouble("profit"),0.001)
        assertEquals(98.72,score.getDouble("roi"),0.001)
    }
    @Test fun rejectsMissingDuplicateInvalidAndOverBudgetContracts() {
        for (m in listOf(request(listOf(0,1),9),request(listOf(0,1,2,3),12),request(listOf(0,1,2),8),request(listOf(0,1,2),71),request(listOf(0,1,1,2),12),request(listOf(0,1,99),9))) {
            assertTrue(runCatching{AuctionRules.submittedMovie(cast,70,m)}.isFailure)
        }
    }
}
