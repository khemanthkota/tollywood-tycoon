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

object SupplierNegotiation {
    fun discountBps(term: SupplierTerm, relationship: Int, negotiation: Double): Int {
        require(relationship in 0..100 && negotiation in 0.0..1.0)
        return (term.maxDiscountBps * relationship / 100.0 * negotiation).toInt()
    }

    fun priority(agreement: SupplierAgreement?, day: Int, relationship: Int): Int {
        require(relationship in 0..100)
        return relationship + if (agreement?.active(day) == true) 25 else 0
    }

    fun renewal(previous: SupplierAgreement, id: String, day: Int, term: SupplierTerm,
                relationship: Int, negotiation: Double, minimumSpend: Int): SupplierAgreement {
        require(!previous.cancelled && id != previous.id)
        require(day >= (previous.expiryDay - 30).coerceAtLeast(previous.startDay))
        require(previous.remainingCommitment == 0)
        return SupplierAgreement(id, previous.supplier, maxOf(day, previous.expiryDay),
            term, discountBps(term, relationship, negotiation), minimumSpend)
    }
}

data class SupplierBookingLedger(val bookings: Map<String, Int> = emptyMap()) {
    fun record(bookingId: String, fee: Int): SupplierBookingLedger {
        require(bookingId.isNotBlank() && fee >= 0)
        if (bookingId in bookings) {
            require(bookings[bookingId] == fee)
            return this
        }
        return copy(bookings = bookings + (bookingId to fee))
    }
    val total: Long get() = bookings.values.sumOf { it.toLong() }
}
