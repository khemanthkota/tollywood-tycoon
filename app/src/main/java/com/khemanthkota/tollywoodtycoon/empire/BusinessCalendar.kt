package com.khemanthkota.tollywoodtycoon.empire

// Game currency: lakh. Twelve accounting periods per 365-day year.
internal data class BusinessAccounts(val taxableProfit: Long = 0, val arrears: Long = 0, val lastTax: Long = 0) {
    fun record(profit: Long) = copy(taxableProfit = Math.addExact(taxableProfit, profit))
}
internal data class BusinessDay(
    val cash: Int, val accounts: BusinessAccounts,
    val arrearsPaid: Long = 0, val payrollPaid: Long = 0, val facilityPaid: Long = 0, val taxPaid: Long = 0,
)
internal data class BusinessCharges(val payroll: Int, val operating: Long, val tax: Long, val arrears: Long, val taxableResult: Long) {
    val total: Long get() = Math.addExact(arrears, Math.addExact(operating, Math.addExact(payroll.toLong(), tax)))
}

internal object BusinessCalendar {
    fun monthBoundary(day: Int): Boolean {
        require(day > 0)
        return day.toLong()*12/365 != (day.toLong()-1)*12/365
    }
    fun employeeCost(salaries: Int, annualBonus: Boolean): Int {
        require(salaries >= 0)
        return Math.toIntExact(salaries.toLong() + salaries.toLong()*15/100 + if(annualBonus) salaries.toLong() else 0L)
    }
    fun charges(day: Int, accounts: BusinessAccounts, salaries: Int, operatingExpense: Long): BusinessCharges {
        require(operatingExpense >= 0)
        val annual = day % 365 == 0
        val payroll = if (monthBoundary(day)) employeeCost(salaries, annual) else 0
        val profit = Math.subtractExact(Math.subtractExact(accounts.taxableProfit, payroll.toLong()), operatingExpense)
        val tax = if (annual) profit.coerceAtLeast(0) / 4 else 0L
        return BusinessCharges(payroll, operatingExpense, tax, accounts.arrears, profit)
    }

    fun closeDay(day: Int, cash: Int, accounts: BusinessAccounts, salaries: Int, reserved: Long = 0, operatingExpense: Long = 0): BusinessDay {
        require(reserved >= 0)
        val charges = charges(day, accounts, salaries, operatingExpense)
        val annual = day % 365 == 0
        val due = charges.total
        val paid = minOf(due,(cash.toLong()-reserved).coerceAtLeast(0))
        val arrearsPaid = minOf(accounts.arrears, paid)
        val payrollPaid = minOf(charges.payroll.toLong(), paid - arrearsPaid)
        val facilityPaid = minOf(operatingExpense, paid - arrearsPaid - payrollPaid)
        return BusinessDay(Math.toIntExact(cash.toLong() - paid),
            BusinessAccounts(if (annual) 0 else charges.taxableResult, due - paid, if (annual) charges.tax else accounts.lastTax),
            arrearsPaid, payrollPaid, facilityPaid, paid - arrearsPaid - payrollPaid - facilityPaid)

    }
}
