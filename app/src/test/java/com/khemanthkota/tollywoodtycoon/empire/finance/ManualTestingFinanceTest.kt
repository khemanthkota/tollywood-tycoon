package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Test

class ManualTestingFinanceTest {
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
