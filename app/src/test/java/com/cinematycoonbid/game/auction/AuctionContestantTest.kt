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
        assertTrue(runCatching{AuctionContestant.rank(listOf(p,AuctionContestant("2","B")))}.isFailure)
    }
}
