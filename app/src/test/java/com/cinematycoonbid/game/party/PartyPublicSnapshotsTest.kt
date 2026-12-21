package com.cinematycoonbid.game

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class PartyPublicSnapshotsTest {
    @Test fun codewordsPublicBoardHidesUnopenedColors() {
        val board=CodewordsRules.newBoard(JSONArray((1..25).map{"Word $it"}),Random(4))
        board.getJSONObject(0).put("open",true)
        fun snap(secret:Boolean)=CodewordsRules.snapshot("123456",board,secret,"red","","",1,"correct",0,"Film",2,"red",true,
            listOf(CodewordsRules.PublicMember("id","P","redCaptain",true)))
        val public=snap(false)
        assertEquals(board.getJSONObject(0).getString("color"),public.getJSONArray("cards").getJSONObject(0).getString("color"))
        assertTrue(public.getJSONArray("cards").getJSONObject(1).isNull("color"))
        assertEquals(board.getJSONObject(1).getString("color"),snap(true).getJSONArray("cards").getJSONObject(1).getString("color"))
        assertFalse(public.getJSONArray("members").getJSONObject(0).has("token"))
    }
    @Test fun triviaOnlyRevealsCorrectAnswerAfterRevealAndSortsScores() {
        val q=TriviaQuestion("Tollywood","easy","Question",listOf("A","B","C","D"),2,"","text")
        fun snap(revealed:Boolean)=TriviaRoundRules.snapshot("123456",0,1,false,revealed,1000,750,q,
            listOf(TriviaRoundRules.PublicScore("Z",0,false),TriviaRoundRules.PublicScore("B",100,true),TriviaRoundRules.PublicScore("A",100,true)))
        val public=snap(false)
        assertTrue(public.isNull("correct"))
        assertEquals(250L,public.getLong("remainingMs"))
        assertEquals("A",public.getJSONArray("players").getJSONObject(0).getString("name"))
        assertFalse(public.getJSONArray("players").getJSONObject(0).has("answer"))
        assertEquals(2,snap(true).getInt("correct"))
    }
}
