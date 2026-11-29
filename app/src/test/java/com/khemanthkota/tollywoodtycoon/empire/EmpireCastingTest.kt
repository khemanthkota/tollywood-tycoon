package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class EmpireCastingTest {
    @Test fun legacyPlanKeepsOriginalCostAndAppeal() {
        val plan = FilmPlan("Legacy", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 115)
        assertEquals(115, plan.minimumCost)
        assertEquals(30, plan.castAppeal)
        assertEquals(72.0, plan.castSkill, 0.001)
    }
    @Test fun ensembleFeesAndPerformanceIncludeAllMembers() {
        val plan = FilmPlan("Ensemble", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 600,
            actress = Talent.ESTABLISHED, supportingCast = listOf(Talent.STAR))
        assertEquals(435, plan.castFees)
        assertEquals(515, plan.minimumCost)
        assertEquals(62, plan.castAppeal)
        assertEquals(232.0 / 3, plan.castSkill, 0.001)
        val career = Career()
        val result = EmpireEngine.finish(career, EmpireEngine.start(career, plan)).second
        assertEquals(Talent.ESTABLISHED, result.actress)
        assertEquals(listOf(Talent.STAR), result.supportingCast)
        assertEquals(600, result.cost)
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsBudgetBelowEnsembleMinimum() {
        EmpireEngine.start(Career(), FilmPlan("Underfunded", Genre.ACTION, Talent.NEWCOMER,
            Director.DEBUT, 514, actress = Talent.ESTABLISHED, supportingCast = listOf(Talent.STAR)))
    }
}
