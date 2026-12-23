package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AuctionRulesTest {
    private fun contract(kind:String,name:String,price:Int)=JSONObject().put("kind",kind).put("name",name).put("price",price)
    private val cast=JSONArray(listOf(contract("director","D",10),contract("actor","A",12),contract("actress","B",8),contract("actor","A · Contract 2",9)))
    private fun request(ids:List<Int>,production:Int)=JSONObject().put("ids",JSONArray(ids)).put("production",production).put("title","Film")

    @Test fun validatesCastAndBudgetThenCountsEverythingSpent() {
        val movie=AuctionRules.submittedMovie(cast,70,request(listOf(0,1,2),9))
        assertEquals(30,movie.getInt("castCost"))
        assertEquals(9,movie.getInt("production"))
        val score=AuctionRules.score("Player",39,movie) // 9 spent on a star left out of the movie
        assertEquals(48,score.getInt("totalCost"))
        val collections=score.getDouble("collections")
        assertTrue(collections>0)
        assertEquals(collections-48,score.getDouble("profit"),0.011)
        assertFalse(score.getBoolean("noMovie"))
    }
    @Test fun rejectsMissingDuplicateInvalidAndOverBudgetContracts() {
        for (m in listOf(request(listOf(0,1),9),request(listOf(0,1,2,3),12),request(listOf(0,1,2),8),request(listOf(0,1,2),71),request(listOf(0,1,1,2),12),request(listOf(0,1,99),9))) {
            assertTrue(runCatching{AuctionRules.submittedMovie(cast,70,m)}.isFailure)
        }
    }
    private fun star(kind:String,name:String,rating:Int,traits:String)=contract(kind,name,5).put("rating",rating).put("traits",traits)
    /** Figures produced by evaluate() in the one-phone auction page. */
    @Test fun boxOfficeMatchesTheOnePhoneAuction() {
        listOf(
            Triple(listOf(star("director","S. S. Rajamouli",99,"epic action mass"), star("actor","Prabhas",97,"epic action mass"), star("actress","Anushka Shetty",93,"epic drama action")), 25, 205.40592230400003),
            Triple(listOf(star("director","Teja",78,"romance drama content"), star("actor","Ashok Galla",74,"action romance comedy"), star("actress","Sakshi Vaidya",75,"romance action drama")), 5, 32.572762504128),
            Triple(listOf(star("director","Sukumar",94,"action content mass"), star("actor","Allu Arjun",96,"mass action comedy"), star("actor","Nani",90,"content family romance"), star("actress","Rashmika Mandanna",94,"mass romance family"), star("actress","Sreeleela",88,"mass romance comedy")), 10, 127.98710371286403),
            Triple(listOf(star("director","Maruthi",82,"comedy family romance"), star("actor","Prabhas",97,"epic action mass"), star("actress","Eesha Rebba",78,"content romance drama")), 60, 99.49558740000003),
        ).forEach { (stars,production,expected) -> assertEquals(expected,AuctionRules.boxOffice(JSONArray(stars),production),0.000001) }
    }
    @Test fun ratingsDecideTheResultButStayPrivate() {
        fun gross(rating:Int)=AuctionRules.boxOffice(JSONArray(listOf(star("director","D",85,"action"),star("actor","A",rating,"action"),star("actress","B",85,"action"))),20)
        assertTrue(gross(97)>gross(80)&&gross(80)>gross(75))
        val public=AuctionRules.publicEntry(star("actor","A",97,"action"))
        assertFalse(public.has("rating")||public.has("traits"))
        assertEquals("A",public.getString("name"))
    }
    @Test fun leadDoesNotDependOnTheOrderStarsWereWon() {
        val d=star("director","D",85,"action");val a=star("actor","A",97,"action");val b=star("actor","C",75,"drama");val f=star("actress","B",85,"action")
        assertEquals(AuctionRules.boxOffice(JSONArray(listOf(d,a,b,f)),20),AuctionRules.boxOffice(JSONArray(listOf(d,b,a,f)),20),0.0)
    }
}
