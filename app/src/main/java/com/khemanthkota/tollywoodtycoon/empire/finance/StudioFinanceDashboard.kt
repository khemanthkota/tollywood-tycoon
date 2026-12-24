package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpireInfo(label: String, explanation: String) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Text("ⓘ $label")
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(label) },
        text = { Text(explanation) },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } }
    )
}

@Composable
internal fun StudioFinanceDashboard(save: Save, available: Long, journal: CashJournal, payroll: Int, onClose: () -> Unit) {
    val plan = save.studioCashPlan()
    val receivables = plan.totalReceivables
    val playerAssets = save.owned.filter { it.owner == "player" }
    val loanPrincipal = save.loans.sumOf { it.outstanding.toLong() }
    val facilityDebt = playerAssets.sumOf { it.debt.toLong() }
    val pastDue = save.accounts.arrears + save.overdue
    val liabilities = loanPrincipal + facilityDebt + pastDue
    val assets = save.craftAssets.levels.entries.sumOf { (role, kinds) -> kinds.keys.sumOf { save.craftResaleValue(role, it).toLong() } } + playerAssets.sumOf { it.value.toLong() } + save.theaters.sumOf { save.marketCost(StudioEvents.resale(it), save.gameDay).toLong() }
    val nextMonth = plan.nextBillDay
    val studioCosts = save.monthlyOperatingCosts(nextMonth)
    var report by remember { mutableStateOf("Balance") }
    val lastCompletedMonth = CashJournal.month(nextMonth) - 1
    val month = CashJournal.month(save.gameDay + 1)
    val year = CashJournal.year(save.gameDay + 1)
    AlertDialog(onDismissRequest = onClose, title = { Text("Studio finances") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Balance", "Monthly", "Annual").forEach { name ->
                    FilterChip(selected = report == name, onClick = { report = name },
                        modifier = Modifier.weight(1f), label = { Text(name, maxLines = 1) })
                }
            }
            when (report) {
                "Balance" -> {
                    StudioCashBalanceCard(plan, available)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EmpirePanel(Modifier.weight(1f), accent = EmpireLilac) {
                            Text("Rights due", style = MaterialTheme.typography.labelSmall)
                            Text("${CineCredits.lakh(receivables)}", color = EmpireLilac, style = MaterialTheme.typography.titleMedium)
                        }
                        EmpirePanel(Modifier.weight(1f), accent = EmpireCoral) {
                            Text("Liabilities", style = MaterialTheme.typography.labelSmall)
                            Text("${CineCredits.lakh(liabilities)}", color = EmpireCoral, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (liabilities > 0) {
                        Text("Bank principal ${CineCredits.lakh(loanPrincipal)} · Facility debt ${CineCredits.lakh(facilityDebt)} · Past due ${CineCredits.lakh(pastDue)}")
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Estimated net worth ${CineCredits.lakh(save.career.cash + assets + receivables - liabilities)}")
                        EmpireHelpIcon("Net worth", "Cash and estimated asset value plus unpaid rights, minus recorded loans, debt and overdue bills. Asset valuations can change.")
                    }
                    Text("Films ${save.career.completed} · Credibility ${save.career.credibility} · Audience ${save.career.audience}")
                    EmpirePanel(Modifier.fillMaxWidth(), accent = MaterialTheme.colorScheme.primary) {
                        Text("Next scheduled bills", style = MaterialTheme.typography.titleSmall)
                        Text(CineCredits.lakh(plan.bills), style = MaterialTheme.typography.headlineSmall)
                        Text(empireCalendarDate(nextMonth), style = MaterialTheme.typography.labelMedium)
                        FinanceAmount("Payroll and benefits", payroll.toLong())
                        if (plan.loanPayment > 0) FinanceAmount("Bank payments (including overdue)", plan.loanPayment)
                        if (plan.studioOperations > 0) {
                            FinanceAmount("Studio operations", plan.studioOperations)
                            Text("Maintenance ${CineCredits.lakh(studioCosts.maintenance)} · Utilities ${CineCredits.lakh(studioCosts.utilities)} · Insurance ${CineCredits.lakh(studioCosts.insurance)}",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (plan.theaterOperations > 0) FinanceAmount("Theater bills", plan.theaterOperations)
                        if (plan.charges.tax > 0) FinanceAmount("Estimated annual tax", plan.charges.tax)
                        if (plan.charges.arrears > 0) FinanceAmount("Unpaid studio bills", plan.charges.arrears)
                    }
                    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
                        Text("Scheduled cash outlook", style = MaterialTheme.typography.titleSmall)
                        FinanceAmount("Rights due by bill date", plan.receiptsByBillDay)
                        FinanceAmount("After reserves and scheduled receipts", plan.afterScheduledReceipts,
                            if (plan.afterScheduledReceipts < 0) EmpireCoral else EmpireMint)
                        Text("Assumes signed rights pay on time. Excludes future ticket sales, new spending and other uncertain receipts or costs.",
                            style = MaterialTheme.typography.bodySmall)
                        if (save.streamingPayments.isNotEmpty()) {
                            HorizontalDivider()
                            save.streamingPayments.sortedBy { it.dueDay }.take(5).forEach {
                                Text("${empireCalendarDate(it.dueDay)} · ${it.buyer} · ${CineCredits.lakh(it.amount)} · ${it.film}",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            if (save.streamingPayments.size > 5) Text("+${save.streamingPayments.size - 5} more scheduled payments",
                                style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                "Monthly" -> {
                    CashStatement("Current month", journal.statement { CashJournal.month(it) == month })
                    val rentalEntries = journal.movements.filter { it.reason in setOf("Bonus rent collected", "Automatic asset rentals", "Facility rental") }
                    Text("Rental receipts this month ${CineCredits.lakh(rentalEntries.filter { CashJournal.month(it.day) == month }.sumOf { it.amount })}")
                    if (lastCompletedMonth >= 0) Text("Previous month rental receipts ${CineCredits.lakh(rentalEntries.filter { CashJournal.month(it.day) == lastCompletedMonth }.sumOf { it.amount })}")
                    Text("Active rental bookings ${save.owned.count { it.owner == "player" && it.renter != null && it.bookedUntil > save.gameDay }}")
                    Text("Rental receipts are gross income, before maintenance and tax.", style = MaterialTheme.typography.bodySmall)
                    if (lastCompletedMonth >= 0) CashStatement("Previous month", journal.statement {
                        CashJournal.month(it) == lastCompletedMonth
                    })
                }
                "Annual" -> {
                    CashStatement("Current financial year", journal.statement { CashJournal.year(it) == year })
                    if (year > 0) CashStatement("Previous financial year", journal.statement { CashJournal.year(it) == year - 1 })
                    Text("Current taxable result ${CineCredits.lakh(save.accounts.taxableProfit)}")
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Last annual tax assessed ${CineCredits.lakh(save.accounts.lastTax)}")
                        EmpireHelpIcon("Annual tax", "Tax is assessed at the annual close on positive taxable profit. A bill can remain overdue if cash is already reserved.")
                    }
                }
            }
            if (report != "Balance") Text(
                journal.started?.let { "Cash records available from ${empireCalendarDate(it)}." }
                    ?: "Cash records start with your next saved activity."
            )
            if (report != "Balance") {
                val activity = journal.categoryTotals {
                    if (report == "Monthly") CashJournal.month(it) == month else CashJournal.year(it) == year
                }
                if (activity.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Cash by category", style = MaterialTheme.typography.titleMedium)
                    activity.take(8).forEach { category ->
                        Text(category.reason, style = MaterialTheme.typography.labelMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (category.received > 0) Text("+${CineCredits.lakh(category.received)}",
                                color = EmpireMint, modifier = Modifier.weight(1f))
                            if (category.paid > 0) Text("−${CineCredits.lakh(category.paid)}",
                                color = EmpireCoral, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            HorizontalDivider()
            Text("Recent cash activity", style = MaterialTheme.typography.titleMedium)
            if (journal.movements.isEmpty()) Text("No recorded cash movements.")
            journal.movements.asReversed().take(8).forEach {
                Text("${empireCalendarDate(it.day)} · ${it.reason} · ${if (it.amount > 0) "+" else "−"}${CineCredits.lakh(kotlin.math.abs(it.amount))}")
            }
        }
    }, confirmButton = { TextButton(onClick = onClose) { Text("Close") } })
}

@Composable
internal fun StudioCashBalanceCard(plan: StudioCashPlan, available: Long) {
    EmpirePanel(Modifier.fillMaxWidth(), accent = if (plan.shortfall > 0) EmpireCoral else EmpireMint) {
        Text("Spendable now", style = MaterialTheme.typography.labelMedium)
        Text(CineCredits.lakh(available.coerceAtLeast(0)), style = MaterialTheme.typography.headlineMedium,
            color = if (plan.shortfall > 0) EmpireCoral else EmpireMint)
        if (plan.shortfall > 0) {
            Text("Funding shortfall · ${CineCredits.lakh(plan.shortfall)}", color = EmpireCoral,
                style = MaterialTheme.typography.titleSmall)
        }
        Text("Total cash less production commitments and scheduled bills", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        FinanceAmount("Total cash", plan.cash)
        FinanceAmount("Active film reserve", plan.activeFilms)
        FinanceAmount("Parked film reserves", plan.parkedFilms)
        FinanceAmount("Scheduled bills reserve", plan.bills)
        val denominator = maxOf(plan.cash, plan.reserved, 1L).toFloat()
        LinearProgressIndicator(progress = { (plan.reserved.toFloat() / denominator).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(), color = if (plan.shortfall > 0) EmpireCoral else EmpireLilac)
        Text("Reserved or needed · ${CineCredits.lakh(plan.reserved)}", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun FinanceAmount(label: String, value: Long, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text(CineCredits.lakh(value), color = color, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun CashStatement(label: String, totals: Pair<Long, Long>) {
    val (received, paid) = totals
    Text(label, style = MaterialTheme.typography.titleMedium)
    val maximum = maxOf(received, paid, 1)
    Text("Received ${CineCredits.lakh(received)}")
    LinearProgressIndicator(progress = { received.toFloat() / maximum }, modifier = Modifier.fillMaxWidth())
    Text("Paid ${CineCredits.lakh(paid)}")
    LinearProgressIndicator(progress = { paid.toFloat() / maximum }, modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.tertiary)
    val net = received - paid
    Text("Net cash flow · ${if (net < 0) "−" else "+"}${CineCredits.lakh(kotlin.math.abs(net))}",
        color = if (net < 0) EmpireCoral else EmpireMint, style = MaterialTheme.typography.titleMedium)
    Text("Cash flow is not accounting profit.", style = MaterialTheme.typography.labelSmall)
}

@Composable
internal fun FilmPerformanceSummary(film: FilmResult, finances: FilmProfitAndLoss, difficulty: EconomicDifficulty) {
    val details = film.performance
    film.exhibition?.let {
        Text(if (it.complete) "Theatrical run complete"
            else "Theatrical run · Day ${it.daysCollected} of ${ExhibitionRun.DURATION} · Figures to date")
    }
    difficulty.planningRating(film.quality)?.let { Text("Production · $it") }
    film.commercialOutcome?.let { Text("Commercial result · ${it.label}") }
    if (EmpireMastery.isHit(film)) Text("Qualifies for genre mastery")
    if (difficulty != EconomicDifficulty.EXPERT) {
        EmpireInfo("Production quality", "Craft, casting and production decisions shape your film. A well-made film can still lose money if studio receipts fall short of its cost.")
    }
    if (details != null) {
        val budgetDifference = finances.fullCost - details.approvedBudget
        val budgetStatus = when {
            budgetDifference == 0L -> "On budget"
            budgetDifference > 0 -> "Over by ${CineCredits.lakh(budgetDifference)}"
            else -> "Under by ${CineCredits.lakh(-budgetDifference)}"
        }
        Text("Approved budget ${CineCredits.lakh(details.approvedBudget)} · $budgetStatus")
        if (difficulty != EconomicDifficulty.EXPERT) {
            details.storyFit?.let { Text("Lead story fit · ${performanceLabel(it)}") }
            Text("Lead drawing power ${details.leadAppeal}/100")
        }
        if (details.directStreaming) {
            Text("The film premiered exclusively on streaming.")
        } else {
            details.audienceResponse?.takeIf { film.exhibition?.complete != false }?.let { Text("Audience word of mouth · ${performanceLabel(it)}") }
            details.demandPercent?.let { Text("Release demand ${it}% of baseline") }
            details.screenCount?.let { Text("Available screens $it · ${details.competingReleases ?: 0} competing releases") }
            details.occupancyPercent?.let { Text("Opening theater occupancy ${it}%") }
        }
    } else {
        Text("This release predates detailed audience and distribution tracking.")
    }
    Text("Recorded production delays ${film.delay} days")
    if (finances.profitAfterRights < 0) {
        val additional = finances.additionalGrossToBreakEven(details?.studioSharePercent)
        if (additional != null && details?.directStreaming != true) {
            Text("Break-even gap · about ${CineCredits.lakh(additional)} more box-office gross at the same revenue split and rights income")
        } else {
            Text("Break-even gap · ${CineCredits.lakh(-finances.profitAfterRights)} more producer revenue")
        }
    }
}

internal fun performanceLabel(name: String) = name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }
