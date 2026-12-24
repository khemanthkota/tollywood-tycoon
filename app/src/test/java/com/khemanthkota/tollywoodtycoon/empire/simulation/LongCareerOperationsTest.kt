package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LongCareerOperationsTest {
    @Test fun missedInterestIsPaidWhenCashReturns() {
        val missed = FinanceLedger(0, listOf(StudioLoan("equipment", 120, 120, 1200, 12))).month()
        assertEquals(2, missed.overdue)
        assertEquals(120, missed.loans.single().outstanding)
        val recovered = missed.copy(cash = 100).month()
        assertEquals(0, recovered.overdue)
        assertEquals(109, recovered.loans.single().outstanding)
        assertEquals(85, recovered.cash)
    }

    @Test fun theaterBackedStudioCanPayItsRecurringBillsAndLoansThroughOneHundredTwentyYears() {
        for (difficulty in EconomicDifficulty.entries) {
            // Theaters are a slow income: a studio needs several, and enough capital to buy them, to live on them.
            val theaters = (1..2).map { StudioTheater("cinema $it", TheaterAcquisition.PURCHASE, 0, TheaterCity.MUMBAI) }
            val manager = StudioManager("floor", Department.PRODUCTION, 75, 85, 10)
            val studio = newStudioSave(74, difficulty).copy(managers = listOf(manager),
                craftAssets = CraftAssets().upgrade(FilmCraft.EDITING, CraftAssetKind.EQUIPMENT, CraftCapability.BASIC),
                theaters = theaters)
            val cashAfterSetup = studio.career.cash + 3000 - theaters.sumOf { it.upfront } -
                CraftAssetKind.EQUIPMENT.investment(FilmCraft.EDITING, CraftCapability.BASIC)
            var finance = FinanceLedger(cashAfterSetup).borrow("opening-loan", 120, 12, 50, difficulty)
            val openingCash = finance.cash
            var accounts = BusinessAccounts()
            var theaterIncome = 0L
            var overheadAndTax = 0L
            var debtService = 0L
            var annualTaxBills = 0

            for (day in 1..120 * 365) {
                val month = BusinessCalendar.monthBoundary(day)
                val occupancy = 60 + day % 31
                val income = wholeUnits(theaters.sumOf { it.dailyTakings(day, occupancy) }, day) - if (month) theaters.sumOf { it.monthly } else 0
                theaterIncome += income
                val beforeBills = finance.cash + income
                val business = BusinessCalendar.closeDay(day, beforeBills, accounts.record(income.toLong()),
                    manager.salary, operatingExpense = studio.monthlyOperatingCosts(day).total)
                accounts = business.accounts
                overheadAndTax += business.payrollPaid + business.facilityPaid + business.taxPaid + business.arrearsPaid
                if (business.taxPaid > 0) annualTaxBills++
                val afterBills = finance.copy(cash = business.cash)
                finance = if (month) afterBills.month() else afterBills
                debtService += business.cash - finance.cash
                assertEquals(0L, accounts.arrears)
                assertEquals(0, finance.overdue)
            }

            assertTrue(finance.loans.isEmpty())
            assertEquals(120, annualTaxBills)
            assertTrue(finance.cash > openingCash)
            assertEquals(openingCash + theaterIncome - overheadAndTax - debtService, finance.cash.toLong())
        }
    }
}
