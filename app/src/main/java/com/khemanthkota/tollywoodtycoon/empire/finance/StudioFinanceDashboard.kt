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
    val receivables = save.streamingPayments.sumOf { it.amount.toLong() }
    val loanPrincipal = save.loans.sumOf { it.outstanding.toLong() }
    val facilityDebt = save.owned.sumOf { it.debt.toLong() }
    val pastDue = save.accounts.arrears + save.overdue
    val liabilities = loanPrincipal + facilityDebt + pastDue
    val assets = save.craftAssets.liquidationValue + save.owned.sumOf { it.value.toLong() } + save.theaters.sumOf { StudioEvents.resale(it).toLong() }
    val production = save.activeCommitment() + save.parkedCommitments()
    val nextMonth = (save.gameDay + 1..save.gameDay + 32).first(BusinessCalendar::monthBoundary)
    val nextLoanPayment = FinanceLedger(save.career.cash, save.loans, save.overdue).nextPaymentDue()
    val upcomingCharges = save.upcomingBusinessCharges(nextMonth)
    val studioCosts = save.monthlyOperatingCosts(nextMonth)
    val nextTheaterBills = save.monthlyTheaterBills(nextMonth)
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
                    EmpirePanel(Modifier.fillMaxWidth(), accent = if (available < 0) EmpireCoral else EmpireMint) {
                        Text("Spendable now", style = MaterialTheme.typography.labelMedium)
                        Text("${CineCredits.lakh(available.coerceAtLeast(0))}", style = MaterialTheme.typography.headlineMedium,
                            color = if (available < 0) EmpireCoral else EmpireMint)
                        if (available < 0) Text("Funding shortfall ${CineCredits.lakh(-available)}", color = EmpireCoral)
                        Text("After production commitments and reserves", style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EmpireMetric("Total cash", "${CineCredits.lakh(save.career.cash)}", EmpireLilac, Modifier.weight(1f))
                            EmpireMetric("Committed", "${CineCredits.lakh(production)}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        }
                    }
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
                    Text("Upcoming bills", style = MaterialTheme.typography.titleSmall)
                    Text("Payroll ${CineCredits.lakh(payroll)} · ${empireCalendarDate(nextMonth)}")
                    if (nextLoanPayment > 0) Text("Bank payment due ${CineCredits.lakh(nextLoanPayment)} · ${empireCalendarDate(nextMonth)}")
                    if (studioCosts.total > 0) {
                        Text("Studio operations ${CineCredits.lakh(studioCosts.total)} · ${empireCalendarDate(nextMonth)}")
                        Text("Maintenance ${CineCredits.lakh(studioCosts.maintenance)} · Utilities ${CineCredits.lakh(studioCosts.utilities)} · Insurance ${CineCredits.lakh(studioCosts.insurance)}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (nextTheaterBills > 0) Text("Theater operating bills ${CineCredits.lakh(nextTheaterBills)} · ${empireCalendarDate(nextMonth)}")
                    if (upcomingCharges.tax > 0) Text("Estimated annual tax ${CineCredits.lakh(upcomingCharges.tax)} · ${empireCalendarDate(nextMonth)}")
                    if (upcomingCharges.arrears > 0) Text("Unpaid studio bills ${CineCredits.lakh(upcomingCharges.arrears)}")
                    save.streamingPayments.sortedBy { it.dueDay }.take(5).forEach {
                        Text("${empireCalendarDate(it.dueDay)} · ${it.buyer} owes ${CineCredits.lakh(it.amount)} for ${it.film}")
                    }
                    EmpireInfo("Available cash", "Cash you can spend after reserving production commitments and scheduled bills. A signed 200K CC streaming deal remains a receivable until the platform pays.")
                }
                "Monthly" -> {
                    CashStatement("Current month", journal.statement { CashJournal.month(it) == month })
                    val rentalEntries = journal.movements.filter { it.reason == "Automatic asset rentals" || it.reason == "Facility rental" }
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
                val activity = journal.movements.filter {
                    if (report == "Monthly") CashJournal.month(it.day) == month else CashJournal.year(it.day) == year
                }.groupBy { it.reason }
                if (activity.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Cash by category", style = MaterialTheme.typography.titleMedium)
                    activity.map { (reason, entries) -> reason to entries.sumOf { it.amount } }
                        .sortedByDescending { (_, net) -> kotlin.math.abs(net) }
                        .take(8)
                        .forEach { (reason, net) -> Text("$reason · ${if (net < 0) "−" else "+"}${CineCredits.lakh(kotlin.math.abs(net))}") }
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
