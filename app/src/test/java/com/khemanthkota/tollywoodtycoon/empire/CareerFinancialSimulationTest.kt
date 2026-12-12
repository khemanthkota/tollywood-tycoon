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
            var loans = emptyList<StudioLoan>()
            var overdue = 0
            var payments = emptyList<StreamingPayment>()
            val opening = career.cash.toLong()
            var ledger = 0L
            var releases = 0
            var profitable = 0
            var waits = 0
            for (day in 1..25 * 365) {
                val streaming = settleStreaming(payments, day)
                payments = streaming.remaining
                career = career.copy(cash = Math.addExact(career.cash, streaming.received))
                ledger += streaming.received
                accounts = accounts.record(streaming.received.toLong())
                assertEquals(0, settleStreaming(payments, day).received)
                if (day == 1 && career.cash >= 200) {
                    val borrowed = FinanceLedger(career.cash, loans, overdue).borrow("pilot-$seed", 100, 12, 60, difficulty)
                    ledger += borrowed.cash.toLong() - career.cash
                    career = career.copy(cash = borrowed.cash)
                    loans = borrowed.loans
                }
                if (BusinessCalendar.monthBoundary(day)) {
                    val paid = FinanceLedger(career.cash, loans, overdue).month()
                    ledger += paid.cash.toLong() - career.cash
                    career = career.copy(cash = paid.cash)
                    loans = paid.loans
                    overdue = paid.overdue
                }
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
                        val offer = PostReleaseStreaming.offers(result, day, day + 7, false).firstOrNull()
                        if (offer != null) payments = payments + PostReleaseStreaming.payment(result, offer, day, day + 7)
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
                    println("seed=$seed difficulty=$difficulty year=${day / 365} releases=$releases profitable=$profitable waits=$waits cash=${career.cash} arrears=${accounts.arrears} debt=${loans.sumOf { it.outstanding }} overdue=$overdue pendingOTT=${payments.sumOf { it.amount }}")
                }
            }
        }
    }
}
