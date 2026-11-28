package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FranchiseFilmsTest {
    private val hit = FilmResult("First Film", 90, 600, 100, 500, 200, 0, actualReleaseDay = 100)

    @Test fun remakesAndSequelsStayWithTheirOriginalFranchise() {
        val sequel = requireNotNull(listOf(hit).develop(0, FollowUpKind.SEQUEL))
        val sequelFilm = hit.copy(title = "First Film II", actualReleaseDay = 200, franchise = sequel)
        val remake = requireNotNull(listOf(hit, sequelFilm).develop(1, FollowUpKind.REMAKE))
        assertEquals(0, remake.franchiseIndex)
        assertEquals(1, remake.sourceIndex)
        assertTrue(sequel.recognition > remake.recognition)
        assertNull(listOf(hit.copy(actualReleaseDay = -1)).develop(0, FollowUpKind.SEQUEL))
        assertNull(listOf(hit).develop(4, FollowUpKind.SEQUEL))
    }

    @Test fun followUpDevelopmentUsesBudgetAndReceptionChangesOpeningDemand() {
        val sequel = requireNotNull(listOf(hit).develop(0, FollowUpKind.SEQUEL))
        val failed = requireNotNull(listOf(hit.copy(quality = 35, revenue = 40)).develop(0, FollowUpKind.SEQUEL))
        val plan = FilmPlan("Follow-up", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
        val studio = Career()
        val linked = plan.copy(franchise = sequel)
        assertEquals(plan.minimumCost + FollowUpKind.SEQUEL.developmentCost, linked.minimumCost)
        assertTrue(runCatching { EmpireEngine.start(studio, linked.copy(budget = linked.minimumCost - 1)) }.isFailure)
        val successfulFilm = EmpireEngine.finish(studio, Production(linked, false, 42)).second
        val weakFilm = EmpireEngine.finish(studio, Production(linked.copy(franchise = failed), false, 42)).second
        assertTrue(successfulFilm.gross > weakFilm.gross)
        assertEquals(sequel, successfulFilm.franchise)
        assertEquals(linked.budget, successfulFilm.cost)
    }
}
