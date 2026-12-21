package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class FinanceModuleTest {
    @Test fun loanTermsAndMonthlyPaymentsRemainStable() {
        val ledger = FinanceLedger(1000).borrow("loan", 200, 12, 50)
        assertEquals(1200, ledger.cash)
        assertEquals(1300, ledger.loans.single().annualRateBps)
        assertEquals(20L, ledger.nextPaymentDue())
        val next = ledger.month()
        assertEquals(1180, next.cash)
        assertEquals(183, next.loans.single().outstanding)
        val accessible = ledger.borrow("second", 100, 12, 50, EconomicDifficulty.ACCESSIBLE)
        assertEquals(1050, accessible.loans.last().annualRateBps)
        assertEquals(ledger.loans.single(), accessible.loans.first())
    }

    @Test fun journalPreservesExistingSaveKeysAndReconciliation() {
        val journal = CashJournal().record(365, 800, 900,
            listOf("Rights receipt" to 201L, "Payroll" to -75L), "Other bills")
        assertEquals(listOf(201L, -75L, -26L), journal.movements.map { it.amount })
        assertEquals(201L to 101L, journal.statement { CashJournal.year(it) == 0 })
        val stored = journal.encode()
        assertTrue(stored.has("started"))
        assertTrue(stored.has("entries"))
        assertEquals(journal, CashJournal.decode(stored))
    }
}
