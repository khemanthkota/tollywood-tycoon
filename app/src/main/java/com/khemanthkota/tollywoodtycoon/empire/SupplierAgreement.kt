package com.khemanthkota.tollywoodtycoon.empire

enum class SupplierTerm(val days: Int, val maxDiscountBps: Int) {
    SIX_MONTHS(180, 800), ONE_YEAR(365, 1200), TWO_YEARS(730, 1500), THREE_YEARS(1095, 1500)
}

data class SupplierAgreement(
    val id: String,
    val supplier: String,
    val startDay: Int,
    val term: SupplierTerm,
    val discountBps: Int,
    val minimumSpend: Int,
    val committedSpend: Int = 0,
    val cancellationBps: Int = 1000,
    val cancelled: Boolean = false
) {
    init {
        require(id.isNotBlank() && supplier.isNotBlank() && startDay >= 0)
        require(startDay <= Int.MAX_VALUE - term.days)
        require(discountBps in 0..term.maxDiscountBps)
        require(minimumSpend >= 0 && committedSpend >= 0 && cancellationBps in 0..10000)
    }
    val expiryDay: Int get() = startDay + term.days
    fun active(day: Int): Boolean = !cancelled && day >= startDay && day < expiryDay
    fun quote(base: Int, day: Int): Int {
        require(base >= 0)
        return if (active(day)) (base.toLong() * (10000 - discountBps) / 10000).toInt() else base
    }
    fun recordBooking(acceptedFee: Int, day: Int): SupplierAgreement {
        require(active(day) && acceptedFee >= 0)
        require(committedSpend.toLong() + acceptedFee <= Int.MAX_VALUE)
        return copy(committedSpend = committedSpend + acceptedFee)
    }
    val remainingCommitment: Int get() = (minimumSpend - committedSpend).coerceAtLeast(0)
    fun cancellationFee(day: Int): Int = if (active(day))
        ((remainingCommitment.toLong() * cancellationBps + 9999) / 10000).toInt() else 0
    fun cancel(day: Int): Pair<SupplierAgreement, Int> {
        require(active(day))
        return copy(cancelled = true) to cancellationFee(day)
    }
}
