package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class TriviaRoundRulesTest {
    @Test fun correctAnswersEarnExactly100Points() {
        assertEquals(100,TriviaRoundRules.pointsFor(2,2))
        assertEquals(0,TriviaRoundRules.pointsFor(1,2))
        assertEquals(0,TriviaRoundRules.pointsFor(-1,2))
    }
    @Test fun readsOnlyTheLanQuestionBank() {
        val bank=TriviaRoundRules.loadBank { path ->
            assertEquals("data/trivia-lan-bank.json",path)
            """[{"industry":"tollywood","difficulty":"hard","question":"Question?","options":["A","B","C","D"],"correct":1}]""".byteInputStream()
        }
        assertEquals(1,bank.size);assertEquals(1,bank.single().correct)
        assertEquals(listOf("A","B","C","D"),bank.single().options)
    }
}
