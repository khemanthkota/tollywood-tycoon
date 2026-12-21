package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class TriviaRoundStateTest {
    @Test fun lifecycleRevealsOnlyOnDemandAndKeepsTimeBoundaries() {
        val round=TriviaRoundState()
        val q=TriviaQuestion("Tollywood","easy","Question",listOf("A","B","C","D"),2)
        round.start(listOf(q,q),15)
        assertTrue(round.next(1000))
        assertEquals(16000L,round.deadline)
        assertTrue(round.answerAvailable(15999))
        assertFalse(round.answerAvailable(16000))
        assertTrue(round.snapshot("room",15999,emptyList()).isNull("correct"))
        assertEquals(2,round.reveal(16000))
        assertEquals(24000L,round.advanceAt)
        assertEquals(2,round.snapshot("room",16000,emptyList()).getInt("correct"))
        assertTrue(round.next(24000))
        assertEquals(1,round.index)
        assertEquals(0L,round.advanceAt)
        round.reveal(39000)
        assertFalse(round.next(47000))
        assertTrue(round.finished)
        round.reset()
        assertEquals(-1,round.index)
        assertFalse(round.finished)
        assertEquals(0L,round.deadline)
    }
}
