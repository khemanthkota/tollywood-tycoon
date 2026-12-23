package com.cinematycoonbid.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the question bank that ships in the app. Selection rules are covered in the trivia engine tests. */
class TriviaQuestionsTest {
    private fun asset(path: String) = listOf(File("src/main/assets/$path"), File("app/src/main/assets/$path")).first { it.isFile }.inputStream()
    private val bank by lazy { TriviaRoundRules.loadBank(::asset) }

    @Test
    fun theBundledBankCanServeEveryIndustryAndDifficulty() {
        assertEquals(10, bank.categories.size)
        for (industry in listOf("all", "tollywood", "bollywood", "hollywood", "kollywood", "mollywood", "sandalwood")) {
            for (difficulty in listOf("balanced", "easy", "medium", "hard", "expert")) {
                val round = TriviaSelector.select(bank, industry, difficulty, 41).questions
                assertEquals("$industry $difficulty", 10, round.map { it.category }.toSet().size)
                assertTrue(industry == "all" || round.all { it.industry == industry })
            }
        }
    }

    @Test
    fun duplicatePromptsWithTheSameAnswerAreNotShipped() {
        val keys = bank.byId.values.map { triviaKeyForTest(it.prompt + "|" + it.answer) }
        assertEquals(keys.size, keys.toSet().size)
    }
    private fun triviaKeyForTest(text: String) = text.lowercase().replace(Regex("[^\\p{L}\\p{N}|]+"), " ")
}
