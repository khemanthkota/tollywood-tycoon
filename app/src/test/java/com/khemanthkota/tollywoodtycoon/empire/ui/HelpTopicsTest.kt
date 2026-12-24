package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HelpTopicsTest {
    private val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first(File::isDirectory)
    private val book = HelpBook.parse(File(assets, HelpBook.ASSET).readText())

    @Test fun everyGameHasAQuickStartAndAnswers() {
        for (game in listOf("auction", "empire", "trivia", "codewords", "party")) {
            assertTrue(game, book.guides.getValue(game).steps.size >= 3)
            assertTrue(game, book.topics.count { it.game == game } >= 9)
        }
        assertEquals(book.guides.keys, book.topics.map { it.game }.toSet())
        assertEquals(book.topics.size, book.topics.map { it.game to it.question }.toSet().size)
        assertTrue(book.topics.all { it.answer.length in 15..320 })
    }

    @Test fun everyBuildingIsExplained() {
        for (building in EmpireCampusBuilding.entries) {
            assertNotNull(building.name, book.answer("building-${building.name}"))
            assertEquals("What is the ${building.label} building for?", book.search(building.label + " building", "empire").first().question)
        }
        assertNotNull(book.answer("building-RESEARCH"))
    }

    /** Help must not describe a button that no longer exists. */
    @Test fun everyExplainedWebButtonExists() {
        val pages = mapOf("auction" to listOf("game.html"), "trivia" to listOf("trivia.html"), "codewords" to listOf("cinema-codewords.html"), "party" to listOf("party-modes.html"))
        val checked = book.topics.filter { it.control.isNotEmpty() }
        assertTrue(checked.size > 25)
        for (topic in checked) assertTrue("${topic.game}: ${topic.control}",
            pages.getValue(topic.game).any { File(assets, it).readText().contains("id=\"${topic.control}\"") })
    }

    @Test fun numbersInTheHelpMatchTheGame() {
        fun answer(question: String) = book.topics.single { it.question == question }.answer
        val condition = answer("What does the condition % mean?")
        assertTrue(condition.contains("$GOOD_CONDITION%") && condition.contains("$CLOSED_CONDITION%"))
        assertTrue(book.answer("building-RESEARCH")!!.contains("${LabProject.entries.size} pieces"))
        assertTrue(answer("Why should I own buildings?").contains("five levels") && CraftCapability.entries.size == 5)
        assertTrue(answer("Why do prices keep rising?").contains("${(Prices.rate * 100).toInt()}%"))
    }

    @Test fun playersFindAnswersInTheirOwnWords() {
        fun first(text: String) = book.search(text, "empire").first().question
        assertEquals("What does Auto-rent do?", first("auto rent"))
        assertEquals("What does Greenlight do?", first("what does greenlight mean?"))
        assertEquals("What do managers do?", first("manager"))
        assertTrue(book.search("broke", "empire").any { it.question.startsWith("I ran out of money") })
        assertTrue(book.search("zzzz", "empire").isEmpty())
        assertTrue(book.search("  ", "empire").isEmpty())
    }
}
