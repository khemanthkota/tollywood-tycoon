package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class EmpireLearningTest {
    @Test fun questionnaireHasSixteenDistinctQuestionsPerLevel() {
        assertEquals(LearningLevel.entries.toSet(), learningQuestions.keys)
        assertTrue(learningQuestions.values.all { it.size == 16 })
        val questions = learningQuestions.values.flatten()
        assertEquals(48, questions.map { it.prompt }.distinct().size)
        assertTrue(questions.all { it.options.distinct().size == 3 && it.options.none(String::isBlank) && it.rationale.isNotBlank() })
    }

    @Test fun eachPracticeHasAnAffordablePathThatMeetsTheGoals() {
        assertEquals(LearningLevel.entries.toSet(), practiceScenarios.map { it.level }.toSet())
        practiceScenarios.forEach { scenario ->
            var run = PracticeRun(scenario)
            scenario.steps.forEach { step ->
                val choice = run.availableChoices.first()
                run = requireNotNull(run.select(step, choice))
                assertTrue(run.cash >= 0)
            }
            assertNull(run.currentStep)
            assertTrue(scenario.title, run.metGoal)
        }
    }

    @Test fun unaffordableAndStaleSelectionsCannotChangePractice() {
        val scenario = practiceScenarios.single { it.level == LearningLevel.BEGINNER }
        val start = PracticeRun(scenario)
        val preparation = scenario.steps.first()
        val revised = requireNotNull(start.select(preparation, preparation.choices[1]))
        assertEquals(25, revised.cash)
        assertNull(revised.select(preparation, preparation.choices.first()))
        val promotion = requireNotNull(revised.currentStep)
        assertNull(revised.select(promotion, promotion.choices[1]))
        assertNotNull(revised.select(promotion, promotion.choices.first()))
    }

    @Test fun directStreamingExcludesTheaterBookingsAndKeepsTheGuaranteeSeparate() {
        val scenario = practiceScenarios.single { it.level == LearningLevel.ADVANCED }
        val first = scenario.steps.first()
        val prepared = requireNotNull(PracticeRun(scenario).select(first, first.choices.first()))
        val rights = requireNotNull(prepared.currentStep)
        val direct = rights.choices.single { it.delivery == PracticeDelivery.STREAMING }
        val run = requireNotNull(prepared.select(rights, direct))

        assertEquals(prepared.cash - direct.cost, run.cash)
        assertEquals(68, run.guarantee)
        assertFalse(run.availableChoices.any { it.requiresDelivery == PracticeDelivery.THEATRICAL })
        val digital = run.availableChoices.single { it.requiresDelivery == PracticeDelivery.STREAMING }
        assertTrue(requireNotNull(run.select(requireNotNull(run.currentStep), digital)).metGoal)
    }
}
