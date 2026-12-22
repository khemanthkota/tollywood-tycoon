package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Test

class ManualTestingFinanceTest {
    @Test fun cashPlanReportsFullUnfundedReserveAndOnlyReceiptsDueByBillDate() {
        val save = newStudioSave(42).copy(gameDay = 364,
            career = Career(cash = 42, seed = 42),
            accounts = BusinessAccounts(taxableProfit = 101, arrears = 6),
            managers = listOf(StudioManager("floor", Department.PRODUCTION, 75, 85, 20)),
            loans = listOf(StudioLoan("bank", 130, 130, 1200, 1)),
            overdue = 5,
            streamingPayments = listOf(StreamingPayment("Earlier film", "Buyer A", 365, 40),
                StreamingPayment("Another film", "Buyer B", 366, 90)))
        val plan = save.studioCashPlan()
        assertEquals(365, plan.nextBillDay)
        assertEquals(201L, plan.bills)
        assertEquals(159L, plan.shortfall)
        assertEquals(0L, plan.spendable)
        assertEquals(40L, plan.receiptsByBillDay)
        assertEquals(130L, plan.totalReceivables)
        assertEquals(-119L, plan.afterScheduledReceipts)
        assertEquals(43, save.productionReserves().payroll)
        assertEquals(0, save.productionReserves().cash)
    }

    @Test fun categoryTotalsDoNotHideOffsettingCashMovements() {
        val journal = CashJournal(listOf(CashMovement(5, "Assets", 100), CashMovement(5, "Assets", -90),
            CashMovement(5, "Theaters", 20), CashMovement(40, "Assets", -500)))
        val totals = journal.categoryTotals { CashJournal.month(it) == 0L }
        assertEquals(listOf(CashCategory("Assets", 100, 90), CashCategory("Theaters", 20, 0)), totals)
        assertEquals(journal.statement { CashJournal.month(it) == 0L },
            totals.sumOf { it.received } to totals.sumOf { it.paid })
    }

    @Test fun splitCashEntriesReconcileAndReportInTheClosingPeriod() {
        val journal = CashJournal().record(365, 800, 900,
            listOf("Rights receipt" to 201L, "Payroll" to -75L), "Other bills")
        assertEquals(listOf(201L, -75L, -26L), journal.movements.map { it.amount })
        assertEquals(201L to 101L, journal.statement { CashJournal.year(it) == 0 })
        assertEquals(0L to 0L, journal.statement { CashJournal.year(it) == 1 })
    }

    @Test fun reportedOperatingPaymentsReconcileWithCashWhenPartiallyPaid() {
        val day = BusinessCalendar.closeDay(365, 91, BusinessAccounts(400, arrears = 10), 20,
            reserved = 30, operatingExpense = 25)
        assertEquals(30, day.cash)
        assertEquals(61L, day.arrearsPaid + day.payrollPaid + day.facilityPaid + day.taxPaid)
        assertEquals(10L, day.arrearsPaid)
        assertEquals(43L, day.payrollPaid)
        assertEquals(8L, day.facilityPaid)
        assertEquals(0L, day.taxPaid)
    }

    @Test fun highQualityLossRequiresAdditionalGrossAtSameRevenueSplit() {
        val report = FilmProfitAndLoss(315, 142, 201, 555, 201)
        assertEquals(-212L, report.recognizedProfit)
        assertEquals(-413L, report.collectedNet)
        assertEquals(472L, report.additionalGrossToBreakEven(45))
        assertEquals(471L, report.additionalGrossToBreakEven(null))
    }
}
