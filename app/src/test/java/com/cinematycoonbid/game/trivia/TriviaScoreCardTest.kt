package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class TriviaScoreCardTest {
    @Test fun responseAndScoreAccumulateWithoutDoubleCredit() {
        val player=TriviaScoreCard("A")
        assertFalse(player.publicScore().answered)
        assertTrue(runCatching{player.submit(4)}.isFailure)
        player.submit(2)
        assertTrue(player.publicScore().answered)
        assertTrue(runCatching{player.submit(3)}.isFailure)
        player.reveal(2)
        player.reveal(2)
        assertEquals(100,player.score)
        player.nextQuestion()
        assertEquals(-1,player.answer)
        player.submit(1)
        player.reveal(3)
        assertEquals(100,player.score)
        player.nextQuestion()
        player.reveal(2)
        assertEquals(100,player.score)
    }
}
