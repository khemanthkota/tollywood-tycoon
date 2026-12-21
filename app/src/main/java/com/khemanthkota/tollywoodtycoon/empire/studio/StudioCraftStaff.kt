package com.khemanthkota.tollywoodtycoon.empire

internal fun Save.applyStaffChange(change: StaffChange): Save? {
    if (pending != null || slots.movies.isNotEmpty() || craftStaff != change.previous) return null
    if (change.cost > 0) {
        if (craftSpendingCash() < change.cost.toLong() + change.addedPayrollReserve) return null
    }
    return copy(
        craftStaff = change.staff,
        career = career.copy(cash = career.cash - change.cost),
        accounts = accounts.record(-change.cost.toLong())
    )
}
