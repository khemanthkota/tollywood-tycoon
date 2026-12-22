package com.khemanthkota.tollywoodtycoon.empire

/** A presentation-only reconciliation of the existing reserve policy, before intermediate clamping. */
internal data class StudioCashPlan(
    val cash: Long,
    val activeFilms: Long,
    val parkedFilms: Long,
    val nextBillDay: Int,
    val charges: BusinessCharges,
    val loanPayment: Long,
    val studioOperations: Long,
    val theaterOperations: Long,
    val receiptsByBillDay: Long,
    val totalReceivables: Long,
) {
    val commitments: Long get() = activeFilms + parkedFilms
    val bills: Long get() = charges.total + loanPayment
    val reserved: Long get() = commitments + bills
    val afterReserves: Long get() = cash - reserved
    val spendable: Long get() = afterReserves.coerceAtLeast(0)
    val shortfall: Long get() = (-afterReserves).coerceAtLeast(0)
    val afterScheduledReceipts: Long get() = afterReserves + receiptsByBillDay
}

internal fun Save.studioCashPlan(): StudioCashPlan {
    val nextBillDay = (gameDay + 1..gameDay + 32).first(BusinessCalendar::monthBoundary)
    return StudioCashPlan(career.cash.toLong(), activeCommitment(), parkedCommitments(), nextBillDay,
        upcomingBusinessCharges(nextBillDay), FinanceLedger(career.cash, loans, overdue).nextPaymentDue(),
        monthlyOperatingCosts(nextBillDay).total, monthlyTheaterBills(nextBillDay),
        streamingPayments.filter { it.dueDay <= nextBillDay }.sumOf { it.amount.toLong() },
        streamingPayments.sumOf { it.amount.toLong() })
}

internal data class CashCategory(val reason: String, val received: Long, val paid: Long)

internal fun CashJournal.categoryTotals(period: (Int) -> Boolean): List<CashCategory> =
    movements.filter { period(it.day) }.groupBy { it.reason }.map { (reason, entries) ->
        CashCategory(reason, entries.filter { it.amount > 0 }.sumOf { it.amount },
            -entries.filter { it.amount < 0 }.sumOf { it.amount })
    }.sortedWith(compareByDescending<CashCategory> { it.received + it.paid }.thenBy { it.reason })
