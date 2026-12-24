package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

internal enum class BudgetProductionScale(val label: String, val target: Int, val guidance: String) {
    MICRO("Micro-budget", 0, "Use the story quote and available crew"),
    INDEPENDENT("Independent", 150, "75–200K CC · Emerging talent and selective outsourcing"),
    COMMERCIAL("Commercial", 500, "200–1000K CC · Larger crew and wider release"),
    LARGE("Large-scale", 1500, "1000K CC+ · Major talent and complex production");

    companion object {
        fun forBudget(lakh: Int) = when {
            lakh < 75 -> MICRO
            lakh < 200 -> INDEPENDENT
            lakh < 1000 -> COMMERCIAL
            else -> LARGE
        }
    }
}

@Composable
internal fun EmpireBudgetPlanner(
    estimate: MovieBudgetEstimate,
    film: FilmPlan,
    financingRoom: Long,
    releaseServices: Int,
    onBudget: ((String) -> Unit)? = null,
    draftBudget: String? = null,
    onOptimize: (() -> Unit)? = null,
    onAdoptEstimate: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    forecast: MovieRevenueForecast? = null,
    completeQuote: Boolean = true,
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val difference = film.budget.toLong() - estimate.total
    val colors = MaterialTheme.colorScheme
    val castListed = film.remuneration + film.chemistryTestCost + (film.ensemble?.fee ?: 0)
    val castCost = (castListed - castListed * film.studioRebate / 100).coerceAtMost(estimate.base)
    val rows = listOf(
        Triple("Cast, director and rehearsals", castCost, colors.primary),
        Triple(if (film.itemizedBudget) "Core operations" else "Other costs in original budget",
            (estimate.base - castCost).coerceAtLeast(0), colors.secondary),
        Triple("Crew bookings", estimate.crew - releaseServices, colors.tertiary),
        Triple("Marketing and release", releaseServices, colors.tertiaryContainer),
        Triple("Production decisions", estimate.decisions, colors.error),
        Triple("Emergency commitment", estimate.reserve, colors.onSurfaceVariant),
        Triple("Optional contingency", estimate.buffer, colors.onSurfaceVariant),
        Triple("Paid story rights", estimate.paidRights, colors.outline),
    ).filter { it.second > 0 }
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Movie budget", style = MaterialTheme.typography.titleMedium)
            Text(if (completeQuote) "${CineCredits.lakh(estimate.total)} estimated total" else "${CineCredits.lakh(estimate.total)} partial estimate · crew unconfirmed", style = MaterialTheme.typography.headlineSmall)
            val targetUsage = (estimate.total.toDouble() / film.budget.coerceAtLeast(1)).toFloat()
            Text("Estimated budget usage · ${(targetUsage * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            LinearProgressIndicator(progress = { targetUsage.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = if (difference < 0) colors.error else EmpireMint)
            Text("Break-even means studio revenue, not total ticket sales.", style = MaterialTheme.typography.labelSmall)
            if(compact) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    EmpireMetric("Target","${CineCredits.lakh(film.budget)}",colors.primary,Modifier.weight(1f))
                    EmpireMetric("Break-even revenue","${CineCredits.lakh(estimate.committed)}",EmpireMint,Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    EmpireMetric("Remaining estimate*","${CineCredits.lakh(estimate.remaining)}",colors.onSurface,Modifier.weight(1f))
                    EmpireMetric("Story rights paid","${CineCredits.lakh(estimate.paidRights)}",colors.onSurface,Modifier.weight(1f))
                }
                if(estimate.buffer>0) Text("Optional cushion ${CineCredits.lakh(estimate.buffer)} · not yet spent",style=MaterialTheme.typography.labelSmall)
            }
            if(!compact || expanded) {
                film.ensemble?.let { q ->
                    Text("Ensemble · ${q.named} supporting + ${q.background} background · ${CineCredits.lakh(q.fee)}")
                }
                if(!compact) {
                    if(estimate.buffer>0) Text("Optional cushion ${CineCredits.lakh(estimate.buffer)} · not yet spent")
                    Text("${CineCredits.lakh(estimate.remaining)} estimated commitments excluding paid story rights")
                    Text("${CineCredits.lakh(estimate.paidRights)} story rights paid")
                    Text("${CineCredits.lakh(film.budget)} target · ${BudgetProductionScale.forBudget(film.budget).label}", style=MaterialTheme.typography.labelLarge)
                    if(completeQuote) Text("Break-even · ${CineCredits.lakh(estimate.committed)} in studio revenue")
                }
                if(film.originalBudget!=film.budget) Text("Original target · ${CineCredits.lakh(film.originalBudget)}")
                Text("Studio cash available after other commitments · ${CineCredits.lakh((financingRoom + estimate.remaining).coerceAtLeast(0))}")
                if(!completeQuote) Text("Review missing crews or wait for availability before setting the budget.")
            }
            forecast?.let { range ->
                val profit = range.profitRange(estimate.committed)
                EmpirePanel(Modifier.fillMaxWidth()) {
                    Text("Theatrical outlook", style = MaterialTheme.typography.titleMedium)
                    Text("Estimated studio receipts · ${CineCredits.lakh(range.low)}–${CineCredits.lakh(range.high)}",
                        style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EmpireMetric("Low result", "${if (profit.first < 0) "−" else "+"}${CineCredits.lakh(kotlin.math.abs(profit.first))}",
                            if (profit.first < 0) EmpireCoral else EmpireMint, Modifier.weight(1f))
                        EmpireMetric("High result", "${if (profit.last < 0) "−" else "+"}${CineCredits.lakh(kotlin.math.abs(profit.last))}",
                            if (profit.last < 0) EmpireCoral else EmpireMint, Modifier.weight(1f))
                    }
                    Text(when {
                        profit.last < 0 -> "Both estimates fall below break-even."
                        profit.first >= 0 -> "Both estimates cover movie costs."
                        else -> "Forecast spans a loss and a possible profit."
                    }, style = MaterialTheme.typography.bodySmall)
                    Text("Estimated movie result after committed movie costs, before streaming rights and separate studio overhead. Actual results can fall outside this range.",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            if (draftBudget != null && forecast == null) Text("Complete your crew plan to see a theater revenue estimate.")
            if (rows.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))) {
                    rows.forEach { (_, amount, color) ->
                        Box(Modifier.weight(amount.toFloat()).height(8.dp).background(color))
                    }
                }
            }
            if(compact && rows.isNotEmpty()) {
                Text(if(expanded) "Cost breakdown" else "Largest cost categories",style=MaterialTheme.typography.labelMedium)
                val shown=if(expanded) rows else rows.sortedByDescending { it.second }.take(3)
                shown.forEach { (label, amount, color) ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.padding(top=4.dp).height(9.dp).weight(.05f).background(color,RoundedCornerShape(3.dp)))
                        Text(label,Modifier.weight(.75f),style=MaterialTheme.typography.labelSmall)
                        Text("${CineCredits.lakh(amount)}",style=MaterialTheme.typography.labelMedium)
                    }
                }
                Text("*Excludes paid story rights; not a cash-payment ledger.",style=MaterialTheme.typography.labelSmall)
            }
            Text(
                if (difference < 0) "${CineCredits.lakh(-difference)} over target" else "${CineCredits.lakh(difference)} within target",
                color = if (difference < 0) colors.error else colors.primary,
            )
            if (financingRoom < 0) {
                Text("Studio cash falls short by ${CineCredits.lakh(-financingRoom)} after other commitments.", color = colors.error)
            }
            if (draftBudget != null && onBudget != null) {
                Text("Choose a starting budget or enter your own.")
                BudgetProductionScale.entries.filter { it.target>0 }.forEach { scale ->
                    TextButton(onClick = { onBudget(scale.target.toString()) }) {
                        Text("${scale.label} · ${CineCredits.lakh(scale.target)}")
                    }
                    Text(scale.guidance, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(draftBudget, { onBudget(it.filter(Char::isDigit).take(8)) },
                    label = { Text("Total budget (K CC)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
            }
            if (completeQuote && difference < 0 && onAdoptEstimate != null && financingRoom >= 0) {
                TextButton(onClick = onAdoptEstimate) { Text("Set target to ${CineCredits.lakh(estimate.total)}") }
            }
            if (onOptimize != null) TextButton(onClick = onOptimize) { Text("Review crew savings") }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide cost breakdown" else "Show cost breakdown")
            }
            if (expanded) {
                if(!compact) rows.forEach { (label, amount, color) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("●", color = color)
                        Text("$label · ${CineCredits.lakh(amount)}")
                    }
                }
                Text("The reserve covers possible production costs. Studio payroll and other bills are separate.")
                if (onBudget != null) Text("Minimum before crew and reserve · ${CineCredits.lakh(film.minimumCost.toLong() + estimate.paidRights)}")
            }
        }
    }
}
