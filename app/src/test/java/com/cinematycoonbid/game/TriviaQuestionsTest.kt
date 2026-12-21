package com.cinematycoonbid.game

import java.io.File
import java.util.Random
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TriviaQuestionsTest {
    private fun question(index: Int, level: String = "medium") =
        TriviaQuestion("tollywood", level, "Which director made film $index?", listOf("Narayana", "Shekar", "Meena", "Gita"), 2)

    @Test
    fun expertRoundsUseExpertQuestionsAndPreserveCorrectOptionsAfterShuffling() {
        val bank = List(10) { question(it + 1, "expert") } + List(10) { question(it + 11, "hard") }
        val round = selectTriviaRound(bank, "tollywood", "expert", Random(41))
        assertEquals(10, round.size)
        assertTrue(round.all { it.difficulty == "expert" && it.answer == "Meena" })
        assertTrue(round.any { it.correct != 2 })
    }

    @Test
    fun aSparsePoolUsesNearbyDifficultyAndKeepsTheSelectedIndustry() {
        val medium = question(1)
        val nearby = List(9) { question(it + 2, if (it % 2 == 0) "easy" else "hard") }
        val bank = listOf(medium, question(12, "expert"), question(13).copy(industry = "hollywood")) + nearby
        val round = selectTriviaRound(bank, "tollywood", "medium", Random(41))
        assertEquals(10, round.size)
        assertEquals(medium.prompt, round.first().prompt)
        assertTrue(round.none { it.difficulty == "expert" || it.industry != "tollywood" })
    }

    @Test
    fun duplicatePromptsAndExposedAnswersCannotEnterScoredRounds() {
        val valid = question(1)
        val duplicate = valid.copy(prompt = "WHICH DIRECTOR made film 1!")
        val leak = question(2).copy(prompt = "Which film did Meena direct?")
        val badOptions = question(3).copy(options = listOf("Gita", "Meena", "Meena", "Shekar"))
        val round = selectTriviaRound(listOf(valid, duplicate, leak, badOptions), "all", "medium", Random(41))
        assertEquals(1, round.size)
        assertEquals("Meena", round.single().answer)
    }

    @Test
    fun theBundledBankCanServeEveryIndustryAndDifficulty() {
        val asset = listOf(File("src/main/assets/data/trivia-lan-bank.json"), File("app/src/main/assets/data/trivia-lan-bank.json"))
            .first { it.isFile }
        val rows = JSONArray(asset.readText())
        val bank = (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            val options = row.getJSONArray("options")
            TriviaQuestion(row.getString("industry"), row.getString("difficulty"), row.getString("question"),
                (0 until options.length()).map(options::getString), row.getInt("correct"))
        }
        for (industry in bank.map { it.industry }.toSet() + "all") {
            for (difficulty in listOf("easy", "medium", "hard", "expert")) {
                assertEquals("$industry $difficulty", 10, selectTriviaRound(bank, industry, difficulty, Random(41)).size)
            }
        }
    }
}
