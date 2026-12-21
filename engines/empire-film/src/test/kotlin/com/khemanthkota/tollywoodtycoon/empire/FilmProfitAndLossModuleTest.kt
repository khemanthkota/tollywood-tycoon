package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilmProfitAndLossModuleTest {
    @Test fun settlingAnOttReceivableChangesCashWithoutRecognizingRevenueAgain() {
        val film = film()
        val payment = StreamingPayment(film.title, "StreamVista", dueDay = 56, amount = 80)
        val pending = FilmProfitAndLoss.summarize(listOf(film), listOf(payment)).single()
        assertEquals(500L, pending.theatricalGross)
        assertEquals(225L, pending.studioBoxOfficeShare)
        assertEquals(80L, pending.recognizedRights)
        assertEquals(305L, pending.recognizedRevenue)
        assertEquals(200L, pending.productionCost)
        assertEquals(105L, pending.recognizedProfit)
        assertEquals(53L, pending.roiPercent)
        assertEquals(80L, pending.outstandingRights)
        assertEquals(225L, pending.collectedRevenue)
        assertEquals(25L, pending.collectedNet)

        val settled = settleStreaming(listOf(payment), day = 56)
        assertEquals(80, settled.received)
        val after = FilmProfitAndLoss.summarize(listOf(film), settled.remaining).single()
        assertEquals(pending.recognizedRevenue, after.recognizedRevenue)
        assertEquals(pending.recognizedProfit, after.recognizedProfit)
        assertEquals(pending.roiPercent, after.roiPercent)
        assertEquals(0L, after.outstandingRights)
        assertEquals(305L, after.collectedRevenue)
        assertEquals(105L, after.collectedNet)
    }

    @Test fun aPaymentCannotBeMatchedToAFilmReleasedAfterItsDueDate() {
        val original = film()
        val remake = film().copy(actualReleaseDay = 110)
        val pending = StreamingPayment(original.title, "StreamVista", dueDay = 56, amount = 80)
        val reports = FilmProfitAndLoss.summarize(listOf(original, remake), listOf(pending))

        assertEquals(80L, reports[0].outstandingRights)
        assertEquals(0L, reports[1].outstandingRights)
    }

    @Test fun overlappingLegacyPaymentsDoNotCreateDuplicateReceivables() {
        val original = film()
        val remake = film().copy(actualReleaseDay = 15)
        val payment = StreamingPayment(original.title, "StreamVista", dueDay = 56, amount = 80)
        val reports = FilmProfitAndLoss.summarize(listOf(original, remake), listOf(payment))

        reports.forEach {
            assertEquals(105L, it.recognizedProfit)
            assertNull(it.outstandingRights)
            assertNull(it.collectedRevenue)
        }
    }

    @Test fun unsoldAndZeroCostLegacyResultsRemainReadable() {
        val legacy = film().copy(gross = 90, rights = 0, revenue = 40, actualReleaseDay = -1, ottSold = false)
        val reports = FilmProfitAndLoss.summarize(listOf(legacy, legacy.copy(cost = 0)), emptyList())
        assertEquals(-160L, reports[0].recognizedProfit)
        assertEquals(-80L, reports[0].roiPercent)
        assertEquals(-160L, reports[0].collectedNet)
        assertNull(reports[1].roiPercent)
    }

    private fun film() = FilmFinancialSnapshot("Premiere", 500, 80, 305, 200, actualReleaseDay = 0, ottSold = true)
}
