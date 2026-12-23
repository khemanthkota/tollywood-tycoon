package com.cinematycoonbid.game

import java.io.File
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class TriviaSelectorTest {
    private val levels = listOf("easy", "medium", "hard")
    private fun question(category: Int, n: Int, industry: String = "tollywood", topics: List<String> = listOf("film-$category-$n")) = TriviaQuestion(
        industry, levels[n % 3], "Prompt alpha$category$n beta$n$category gamma$category$n?",
        listOf("Right $category $n", "Left $category $n", "Up $category $n", "Down $category $n"), 0,
        id = "c$category-$n", category = "cat$category", language = "te", topics = topics)
    private fun bank(size: Int = 6, build: (Int, Int) -> TriviaQuestion = { c, n -> question(c, n) }) =
        TriviaBank(List(10) { TriviaCategory("cat$it", "Category $it") }, (0 until 10).flatMap { c -> (0 until size).map { build(c, it) } })

    private fun asset(path: String) = listOf(File("../../app/src/main/assets/$path"), File("app/src/main/assets/$path")).first { it.isFile }.inputStream()
    private val shipped by lazy { TriviaRoundRules.loadBank(::asset) }

    @Test fun everyRoundHasOneQuestionPerCategoryAndTheTargetDifficultyMix() {
        val bank = bank()
        repeat(200) { seed ->
            val round = TriviaSelector.select(bank, "tollywood", "balanced", seed).questions
            assertEquals(10, round.size)
            assertEquals(10, round.map { it.category }.toSet().size)
            assertEquals(listOf(3, 4, 3), levels.map { level -> round.count { it.difficulty == level } })
            round.forEach { assertEquals(bank.byId.getValue(it.id).answer, it.answer) }
        }
        assertTrue((0..20).map { seed -> TriviaSelector.select(bank, "tollywood", "balanced", seed).questions.map { it.category } }.toSet().size > 10)
    }
    @Test fun noQuestionRepeatsUntilItsPoolIsExhaustedEvenAcrossARestart() {
        val bank = bank(); var history = TriviaHistory(); val played = mutableListOf<String>()
        repeat(6) { round ->
            val result = TriviaSelector.select(bank, "all", "balanced", round, history)
            played += result.questions.map { it.id }
            history = TriviaRoundRules.historyFromJson(TriviaRoundRules.historyToJson(result.history))
        }
        assertEquals(60, played.toSet().size)
        assertEquals(10, TriviaSelector.select(bank, "all", "balanced", 99, history).questions.size)
    }
    @Test fun aMissingCategoryIsReportedAndNeverReplaced() {
        val bank = bank { c, n -> question(c, n, if (c == 4) "hollywood" else "tollywood") }
        val result = TriviaSelector.select(bank, "tollywood", "balanced", 1)
        assertEquals(listOf("Category 4"), result.missing)
        assertTrue(result.questions.isEmpty())
    }
    @Test fun sharedMoviesAreAvoidedWhileAnAlternativeExists() {
        val bank = bank { c, n -> question(c, n, topics = listOf(if (n < 3) "same film" else "film-$c-$n")) }
        repeat(100) { seed ->
            val round = TriviaSelector.select(bank, "all", "balanced", seed)
            assertFalse(round.relaxed)
            assertTrue(round.questions.count { "same film" in it.topics } <= 1)
        }
        val unavoidable = TriviaSelector.select(bank { c, n -> question(c, n, topics = listOf("same film")) }, "all", "balanced", 1)
        assertEquals(10, unavoidable.questions.map { it.category }.toSet().size)
        assertTrue(unavoidable.relaxed)
    }
    @Test fun languageAndIndustryFiltersAreRespected() {
        for (industry in listOf("tollywood", "bollywood", "hollywood", "kollywood", "mollywood", "sandalwood"))
            assertTrue(TriviaSelector.select(shipped, industry, "balanced", 7).questions.let { q -> q.size == 10 && q.all { it.industry == industry } })
        assertTrue(TriviaSelector.select(shipped, "all", "balanced", 7, language = "ta").questions.let { q -> q.size == 10 && q.all { it.language == "ta" } })
        assertEquals(10, TriviaSelector.select(shipped, "unknown", "balanced", 7).missing.size)
    }
    @Test fun unusableQuestionsNeverEnterTheBank() {
        val good = question(0, 0)
        val rejected = listOf(good.copy(id = "a", prompt = "Is Right 0 0 the answer?"), good.copy(id = "b", options = listOf("A", "a", "B", "C")),
            good.copy(id = "c", correct = -1), good.copy(id = "d", difficulty = "expert"), good.copy(id = "e", options = listOf("A", "B", "C")))
        assertEquals(setOf(good.id), TriviaBank(listOf(TriviaCategory("cat0", "Zero")), rejected + good).byId.keys)
    }
    @Test fun kotlinAndJavaScriptProduceIdenticalRounds() {
        val fixture = JSONArray(checkNotNull(javaClass.getResource("/selection-fixture.json")).readText())
        for (i in 0 until fixture.length()) {
            val case = fixture.getJSONObject(i); val rounds = case.getJSONArray("rounds"); var history = TriviaHistory()
            for (r in 0 until rounds.length()) {
                val result = TriviaSelector.select(shipped, case.getString("industry"), case.getString("difficulty"), case.getInt("seed") + r, history)
                history = result.history
                val expected = rounds.getJSONArray(r).let { a -> (0 until a.length()).map(a::getString) }
                val actual = result.questions.map { q -> val source = shipped.byId.getValue(q.id); q.id + ":" + q.options.joinToString("") { source.options.indexOf(it).toString() } + ":" + q.correct }
                assertEquals("${case.getString("industry")} round $r", expected, actual)
            }
        }
    }
    @Test fun tenThousandShippedRoundsKeepTheRules() {
        var history = TriviaHistory(); val positions = IntArray(4)
        val industries = listOf("all", "tollywood", "bollywood", "hollywood", "kollywood", "mollywood", "sandalwood")
        repeat(10_000) { n ->
            val result = TriviaSelector.select(shipped, industries[n % 7], "balanced", n * 7919, history)
            history = result.history
            assertEquals(10, result.questions.map { it.category }.toSet().size)
            assertFalse(result.relaxed)
            val topics = result.questions.flatMap { it.topics.toSet() }
            assertEquals("Repeated movie or person", topics.size, topics.toSet().size)
            result.questions.forEach { positions[it.correct]++ }
        }
        positions.forEach { assertTrue("$it", it in 24_000..26_000) }
    }
}
