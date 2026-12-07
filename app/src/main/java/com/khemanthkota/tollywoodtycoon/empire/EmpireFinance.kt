package com.khemanthkota.tollywoodtycoon.empire

data class StudioLoan(val id:String,val principal:Int,val outstanding:Int,val annualRateBps:Int,val monthsRemaining:Int) {
    init { require(principal>0 && outstanding in 0..principal && annualRateBps>=0 && monthsRemaining>=0) }
}
data class FinanceLedger(val cash:Int,val loans:List<StudioLoan> = emptyList(),val overdue:Int=0) {
    fun borrow(
        id: String,
        amount: Int,
        months: Int,
        credibility: Int,
        difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD
    ): FinanceLedger {
        require(id !in loans.map { it.id } && months in 3..60 && credibility in 0..100 && credibility>=40)
        val limit=(cash.coerceAtLeast(0).toLong()*credibility/100-loans.sumOf { it.outstanding.toLong() }).coerceAtLeast(0)
        require(amount>0 && amount<=limit && cash.toLong()+amount<=Int.MAX_VALUE)
        return copy(cash=cash+amount,loans=loans+StudioLoan(id,amount,amount,difficulty.loanRateBps(credibility),months))
    }
    internal fun productionBridge(
        id: String,
        shortfall: Long,
        filmCommitments: Long,
        guaranteedReceivables: Long,
        otherLiabilities: Long,
        credibility: Int,
        difficulty: EconomicDifficulty,
    ): FinanceLedger? {
        if (shortfall <= 0 || filmCommitments <= 0 || credibility !in 40..100 ||
            overdue > 0 || id in loans.map { it.id }) return null
        // Underwrite a limited share of the slate, with additional capacity against signed receivables.
        val productionCredit = minOf(filmCommitments / 4, 250L) * credibility / 100
        val existingDebt = loans.sumOf { it.outstanding.toLong() }
        val capacity = productionCredit + guaranteedReceivables / 2 - existingDebt - otherLiabilities
        val amount = minOf(shortfall, capacity, Int.MAX_VALUE.toLong() - cash, Int.MAX_VALUE.toLong())
        if (amount <= 0) return null
        val rate = difficulty.loanRateBps(credibility) + 400
        return copy(cash = cash + amount.toInt(), loans = loans + StudioLoan(id, amount.toInt(), amount.toInt(), rate, 12))
    }

    // Extend an existing loan without advancing cash or forgiving principal.
    internal fun restructure(id: String, extraMonths: Int): FinanceLedger? {
        val loan = loans.singleOrNull { it.id == id } ?: return null
        if (loan.outstanding <= 0 || extraMonths !in 6..24 ||
            loan.monthsRemaining > 60 - extraMonths ||
            loan.annualRateBps > Int.MAX_VALUE - 200) return null
        val revised = loan.copy(monthsRemaining = loan.monthsRemaining + extraMonths,
            annualRateBps = loan.annualRateBps + 200)
        if (revised.principalDue() + revised.interestDue() >= loan.principalDue() + loan.interestDue()) return null
        return copy(loans = loans.map { if (it.id == id) revised else it })
    }

    internal fun nextPaymentDue(): Long = overdue.coerceAtLeast(0).toLong() +
        loans.sumOf { it.principalDue() + it.interestDue() }

    private fun StudioLoan.principalDue(): Long {
        val periods = monthsRemaining.coerceAtLeast(1)
        return (outstanding.toLong() + periods - 1) / periods
    }

    private fun StudioLoan.interestDue(): Long =
        (outstanding.toLong() * annualRateBps + 119999) / 120000

    // Forecast only: monthly settlement remains the sole cash charge until
    // daily accrual is persisted and reconciled with the repayment ledger.
    internal fun dailyInterestLakh(): Double =
        loans.sumOf { it.outstanding.toDouble() * it.annualRateBps / 3_650_000.0 }

    internal fun projectedDelayInterestLakh(days: Int): Double =
        dailyInterestLakh() * days.coerceAtLeast(0)

    fun month():FinanceLedger {
        val overduePayment = minOf(overdue.coerceAtLeast(0), cash.coerceAtLeast(0))
        var balance = cash - overduePayment
        var arrears = overdue - overduePayment
        val next=loans.map { loan ->
            if(loan.outstanding==0) loan else {
                val principal = loan.principalDue()
                val interest = loan.interestDue()
                val paid=minOf(balance.coerceAtLeast(0).toLong(),principal+interest)
                balance-=paid.toInt()
                arrears+=(interest-paid).coerceAtLeast(0).toInt()
                loan.copy(outstanding=loan.outstanding-(paid-interest).coerceAtLeast(0).toInt(),monthsRemaining=(loan.monthsRemaining-1).coerceAtLeast(0))
            }
        }
        return copy(cash=balance,loans=next.filter { it.outstanding>0 },overdue=arrears)
    }
}
