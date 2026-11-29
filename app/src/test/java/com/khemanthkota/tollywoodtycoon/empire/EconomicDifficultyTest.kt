package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class EconomicDifficultyTest {
    @Test fun theSameFilmSettlesAtTheSelectedStudioShare() {
        val plan = FilmPlan("Festival Road", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 150)
        val results = EconomicDifficulty.entries.associateWith { difficulty ->
            val career = Career.newStudio(42, difficulty)
            assertEquals(difficulty.openingCash + 500, career.cash)

            val (next, film) = EmpireEngine.finish(career, EmpireEngine.start(career, plan))
            assertEquals((film.gross * (difficulty.boxOfficeSharePercent / 100.0)).roundToInt() + film.rights, film.revenue)
            assertEquals(career.cash + film.profit, next.cash)
            assertEquals(difficulty, next.difficulty)
            film
        }
        assertEquals(1, results.values.map { it.gross }.distinct().size)
        assertEquals(1, results.values.map { it.rights }.distinct().size)
        assertTrue(results.getValue(EconomicDifficulty.ACCESSIBLE).profit > results.getValue(EconomicDifficulty.STANDARD).profit)
        assertTrue(results.getValue(EconomicDifficulty.STANDARD).profit > results.getValue(EconomicDifficulty.EXPERT).profit)
    }

    @Test fun difficultyChangesNewLoanRatesAndPreservesExistingTerms() {
        val standard = FinanceLedger(1000).borrow("existing", 200, 12, 50)
        val accessible = standard.borrow("new", 100, 12, 50, EconomicDifficulty.ACCESSIBLE)
        val expert = standard.borrow("new", 100, 12, 50, EconomicDifficulty.EXPERT)

        assertEquals(1300, standard.loans.single().annualRateBps)
        assertEquals(standard.loans.single(), accessible.loans.first())
        assertEquals(standard.loans.single(), expert.loans.first())
        assertEquals(1050, accessible.loans.last().annualRateBps)
        assertEquals(1600, expert.loans.last().annualRateBps)
        assertEquals(EconomicDifficulty.STANDARD, EconomicDifficulty.fromSave(""))
        assertEquals(EconomicDifficulty.STANDARD, EconomicDifficulty.fromSave("unknown"))
    }
}
