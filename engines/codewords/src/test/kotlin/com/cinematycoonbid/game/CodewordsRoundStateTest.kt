package com.cinematycoonbid.game

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class CodewordsRoundStateTest {
    @Test fun boardCluesRevealAndResetAreIndependent() {
        val round=CodewordsRoundState()
        val board=CodewordsRules.newBoard(JSONArray((1..25).map{"Word $it"}),Random(2))
        val red=(0..24).first{board.getJSONObject(it).getString("color")=="red"}
        round.start(board,false)
        round.submitClue("Cinema",2)
        assertEquals("Cinema",round.snapshot("room",false,emptyList()).getString("clue"))
        round.guess(red)
        assertEquals(1,round.revealSeq)
        assertTrue(round.snapshot("room",false,emptyList()).getJSONArray("cards").getJSONObject(red).getBoolean("open"))
        assertTrue(runCatching{round.guess(red)}.isFailure)
        round.endTurn()
        assertEquals("blue",round.turn)
        assertEquals("",round.snapshot("room",false,emptyList()).getString("clue"))
        round.reset()
        assertEquals(0,round.revealSeq)
        assertTrue(round.autoAssign)
        assertEquals(0,round.snapshot("room",false,emptyList()).getJSONArray("cards").length())
    }
}
