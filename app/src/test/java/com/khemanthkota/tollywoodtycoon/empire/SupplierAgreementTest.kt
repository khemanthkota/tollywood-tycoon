package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class SupplierAgreementTest {
    private fun agreement() = SupplierAgreement("a", "Supplier", 10, SupplierTerm.ONE_YEAR, 1200, 100)

    @Test fun discountAndExpiry() {
        val a = agreement()
        assertEquals(100, a.quote(100, 9))
        assertEquals(88, a.quote(100, 10))
        assertEquals(88, a.quote(100, 374))
        assertEquals(100, a.quote(100, 375))
    }

    @Test fun commitmentAndCancellation() {
        val a = agreement().recordBooking(40, 20)
        assertEquals(60, a.remainingCommitment)
        val (cancelled, fee) = a.cancel(21)
        assertEquals(6, fee)
        assertFalse(cancelled.active(21))
        assertEquals(100, cancelled.quote(100, 21))
    }

    @Test fun renewalStartsAfterExpiry() {
        val a = agreement().recordBooking(100, 20)
        val b = SupplierNegotiation.renewal(a, "b", 350, SupplierTerm.ONE_YEAR, 100, 1.0, 100)
        assertEquals(375, b.startDay)
        assertEquals(1200, b.discountBps)
        assertFalse(b.active(374))
        assertTrue(b.active(375))
    }

    @Test fun priorityOnlyWhileActive() {
        assertEquals(75, SupplierNegotiation.priority(agreement(), 20, 50))
        assertEquals(50, SupplierNegotiation.priority(agreement(), 375, 50))
    }
}
