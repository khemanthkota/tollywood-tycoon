package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

// Component-level pilot: projected film profits and actual calendar accounting.
// Not a full Save lifecycle or deferred receipts simulation.
class CareerFinancialSimulationTest {
    @Test fun independentCareerAccountingPilot() {
        for (difficulty in EconomicDifficulty.entries) for (seed in 1463..1467) {
            var career = Career.newStudio(seed, difficulty)
            var accounts = BusinessAccounts()
            val opening = career.cash.toLong()
            var ledger = 0L
            var releases = 0
            var profitable = 0
            var waits = 0
            for (day in 1..25 * 365) {
                if (day % 90 == 0) {
                    val genre = Genre.entries[(day / 90) % Genre.entries.size]
                    val plan = FilmPlan("Pilot $day", genre, Talent.NEWCOMER, Director.DEBUT, 240,
                        otherLead = Talent.SRAVYA_GUMMADI)
                    if (career.cash >= plan.budget + 100 && plan.budget >= plan.minimumCost) {
                        val film = EmpireEngine.start(career, plan, originalPremise = "A crew reopens a cinema.")
                        val (next, result) = EmpireEngine.finishWithRights(career, film,
                            Response.COMPROMISE.takeIf { film.event }, emptyMap(), RightsBook())
                        assertEquals(result.revenue - result.cost, result.profit)
                        assertEquals(career.cash.toLong() + result.profit, next.cash.toLong())
                        ledger += result.profit
                        accounts = accounts.record(result.profit.toLong())
                        career = next
                        releases++
                        if (result.profit > 0) profitable++
                    } else waits++
                }
                val closed = BusinessCalendar.closeDay(day, career.cash, accounts, 10)
                ledger -= closed.arrearsPaid + closed.payrollPaid + closed.facilityPaid + closed.taxPaid
                career = career.copy(cash = closed.cash)
                accounts = closed.accounts
                assertEquals(opening + ledger, career.cash.toLong())
                assertTrue(career.cash >= 0)
                assertTrue(accounts.arrears >= 0)
                if (day % 365 == 0 && day / 365 in setOf(1, 5, 10, 25)) {
                    println("seed=$seed difficulty=$difficulty year=${day / 365} releases=$releases profitable=$profitable waits=$waits cash=${career.cash} arrears=${accounts.arrears}")
                }
            }
        }
    }
}
