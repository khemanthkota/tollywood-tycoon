package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AuctionContestantTest {
    private fun contract(kind:String,name:String)=JSONObject().put("id",name).put("kind",kind).put("name",name)
    @Test fun settlementSubmissionAndRankingKeepPrivateMovieDetailsHidden() {
        val p=AuctionContestant("1","A")
        assertFalse(p.award(contract("actor","Unowned"),101))
        assertEquals(100,p.budget)
        assertTrue(p.award(contract("director","D"),10))
        assertTrue(p.award(contract("actor","X"),20))
        assertTrue(p.award(contract("actress","Y"),10))
        assertEquals(60,p.budget)
        val original=p.publicState()
        assertEquals(3,original.getJSONArray("contracts").length())
        original.getJSONArray("contracts").remove(0)
        assertEquals(3,p.publicState().getJSONArray("contracts").length())
        val m=JSONObject().put("ids",JSONArray(listOf(0,1,2))).put("production",20).put("title","Film")
        p.submit(m)
        assertTrue(p.submitted)
        val publicMovie=p.publicState().getJSONObject("movie")
        assertTrue(publicMovie.getBoolean("submitted"))
        assertFalse(publicMovie.has("title"))
        assertFalse(p.publicState().has("token"))
        assertEquals("Film",AuctionContestant.rank(listOf(p)).getJSONObject(0).getString("title"))
        val broke=AuctionContestant("2","B")
        assertTrue(broke.award(contract("actor","Z").put("rating",99),100))
        assertFalse(broke.publicState().toString().contains("rating"))
        assertTrue(runCatching{AuctionContestant.rank(listOf(broke,p))}.isFailure)
        val ranked=AuctionContestant.rank(listOf(broke,AuctionContestant("3","Idle"),p),final=true)
        assertEquals("A",ranked.getJSONObject(0).getString("name"))
        assertEquals("Idle",ranked.getJSONObject(1).getString("name"))
        val loss=ranked.getJSONObject(2)
        assertTrue(loss.getBoolean("noMovie"))
        assertEquals(-100.0,loss.getDouble("profit"),0.0)
    }
}
