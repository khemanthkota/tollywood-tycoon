package com.cinematycoonbid.game

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class CodewordsRulesTest {
    private fun board() = CodewordsRules.newBoard(JSONArray(List(25) { "Movie ${it+1}" }), Random(7))
    private fun indexes(board: JSONArray, color: String) = (0 until 25).filter { board.getJSONObject(it).getString("color")==color }

    @Test fun boardHasBalancedColorsAndHiddenPublicKey() {
        val b=board()
        assertEquals(9,indexes(b,"red").size)
        assertEquals(8,indexes(b,"blue").size)
        assertEquals(7,indexes(b,"neutral").size)
        assertEquals(1,indexes(b,"assassin").size)
        assertTrue((0 until 25).all { CodewordsRules.visibleCards(b,false).getJSONObject(it).isNull("color") })
        assertFalse(CodewordsRules.visibleCards(b,true).getJSONObject(0).isNull("color"))
        assertTrue(runCatching{CodewordsRules.newBoard(JSONArray(List(25){"Duplicate"}),Random(7))}.isFailure)
    }
    @Test fun revealsVisibleColorAndCorrectWrongAndBlackTransitions() {
        val b=board()
        val index=indexes(b,"red").first()
        val good=CodewordsRules.reveal(b,index,"red")
        assertEquals("correct",good.kind);assertEquals("red",good.turn);assertEquals("",good.winner)
        assertEquals("red",CodewordsRules.visibleCards(b,false).getJSONObject(index).getString("color"))
        assertTrue(runCatching{CodewordsRules.reveal(b,index,"red")}.isFailure)
        val wrong=CodewordsRules.reveal(b,indexes(b,"neutral").first(),"red")
        assertEquals("blue",wrong.turn);assertTrue(wrong.clearClue)
        val black=CodewordsRules.reveal(b,indexes(b,"assassin").first(),"blue")
        assertEquals("black",black.kind);assertEquals("red",black.winner)
    }
    @Test fun revealingOpponentsLastCardWinsForOpponent() {
        val b=board();val blue=indexes(b,"blue")
        blue.dropLast(1).forEach { b.getJSONObject(it).put("open",true) }
        val result=CodewordsRules.reveal(b,blue.last(),"red")
        assertEquals("blue",result.winner);assertEquals("opponent",result.kind)
        assertEquals("redCaptain",CodewordsRules.automaticRole(emptyList()))
        assertEquals("blueCaptain",CodewordsRules.automaticRole(listOf("redCaptain")))
    }
}
