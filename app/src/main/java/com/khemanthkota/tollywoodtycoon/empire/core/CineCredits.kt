package com.khemanthkota.tollywoodtycoon.empire

/** Display only. Empire stores lakhs, party auctions store crores and ticket receipts use base units. */
internal object CineCredits {
    fun lakh(amount: Number?) = if (amount == null) "—" else "${amount}K CC"
    fun crore(amount: Number) = lakh(amount.toLong() * 100L)
    fun ticket(baseUnits: Double) = String.format(java.util.Locale.US, "%.2f CC", baseUnits / 100)
}
