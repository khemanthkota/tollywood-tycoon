package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmpireCraftSourcing(
    stage: CraftStage,
    plan: CraftSourcingPlan,
    craftBudget: Long,
    filmBudget: Int,
    market: CraftQuoteMarket,
    difficulty: EconomicDifficulty,
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
    onAutoPlan: () -> Unit,
    onDismiss: () -> Unit,
) {
    val choices = plan.assignments
    var previewOpen by remember { mutableStateOf(false) }
    var planningStage by remember(stage) { mutableStateOf(stage) }
    var openDepartment by remember(planningStage) { mutableStateOf<Department?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Department sourcing") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val remainingRoles = FilmCraft.entries.filter { it.stage.ordinal >= stage.ordinal }
                val bookedRoles = remainingRoles.count { it in choices }
                Text("$bookedRoles / ${remainingRoles.size} assignments covered · ₹${plan.cost}L booked")
                LinearProgressIndicator(progress = { bookedRoles.toFloat() / remainingRoles.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth())
                val uncommitted = (craftBudget - plan.cost).coerceAtLeast(0)
                Text("₹${uncommitted}L available after current commitments.")
                EmpireInfo("Department sourcing", "Use permanent crew within studio capacity or compare outside quotes. For example, a freelance editor adds a film cost while permanent crew wages run through studio payroll.")
                val autoPlan = plan.autoPlan(stage, craftBudget, filmBudget, market)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = autoPlan != plan, onClick = { previewOpen = !previewOpen }) {
                        Text("Auto-plan ${autoPlan.assignments.size - choices.size} roles · ₹${autoPlan.cost - plan.cost}L")
                    }
                    EmpireHelpIcon("Auto-plan", "Fill open roles within the budget shown. Can accept paid quotes. Saved choices and overrides keep their terms.")
                }
                if (previewOpen) {
                    val additions = autoPlan.assignments.filterKeys { it !in choices }
                    Text("${additions.size} new choices · ${FilmCraft.entries.count { it.stage.ordinal >= stage.ordinal && it !in autoPlan.assignments }} still open")
                    additions.forEach { (role, source) ->
                        Text("${role.name.lowercase().replace('_', ' ')} · ${source.sourceLabel} · ₹${autoPlan.fees[role] ?: 0}L",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onAutoPlan(); previewOpen = false }) { Text("Confirm crew plan") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CraftStage.entries.drop(stage.ordinal).forEach { phase ->
                        FilterChip(
                            selected = planningStage == phase,
                            onClick = { planningStage = phase },
                            label = { Text(phase.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }) },
                        )
                    }
                }
                market.stageStarts[planningStage]?.let { start ->
                    Text("Planned stage start · ${empireCalendarDate(start)}", style = MaterialTheme.typography.labelMedium)
                }
                EmpireProductionCrafts.departments(planningStage).forEach { (department, roles) ->
                    HorizontalDivider()
                    val name = department.name.lowercase().replaceFirstChar { it.titlecase() }
                    val assignedCount = roles.count { it in choices }
                    val expanded = openDepartment == department
                    TextButton(
                        onClick = { openDepartment = if (expanded) null else department },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("$name · $assignedCount/${roles.size} assigned · ${if (expanded) "Hide" else "Show"}")
                    }
                    if (expanded) {
                        val internalUsed = EmpireProductionCrafts.inHouseUsed(choices, department, planningStage)
                        val ownedCapacity = if (market.requiresOwnedCrew) roles.count { market.quote(it, CraftInvestment.IN_HOUSE) != null }
                            else EmpireProductionCrafts.IN_HOUSE_DEPARTMENT_CAPACITY
                        Text("In-house roles: $internalUsed/$ownedCapacity this stage")
                        val outsideTalent = roles.filter { !market.itemized || it !in contractedTalentCrafts }
                        if (outsideTalent.size > 1) {
                            Text("Assign these crew jobs together", style = MaterialTheme.typography.labelMedium)
                            CraftSourceChoices(stage, plan, outsideTalent, craftBudget, market, difficulty, onAssign)
                        }
                        roles.forEach { role ->
                            val roleName = role.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }
                            Text(roleName, style = MaterialTheme.typography.labelLarge)
                            val booked = choices[role]?.let { plan.quote(role, it, market) }
                            Text(
                                if (booked != null) {
                                    val provider = booked.supplier ?: choices.getValue(role).sourceLabel
                                    "$provider booked · ₹${booked.fee}L"
                                } else if (market.requiresOwnedCrew) "Crew still needed" else "Covered by base production budget",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            val recommended = plan.recommend(stage, role, craftBudget, market)
                            if (difficulty != EconomicDifficulty.EXPERT && recommended != null && recommended != choices[role]) {
                                val target = market.qualityTarget(role)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onAssign(listOf(role), recommended) }) {
                                        Text("Accept director: ${recommended.sourceLabel}")
                                    }
                                    EmpireHelpIcon("Director recommendation for $roleName",
                                        "The director considers genre, script, crew availability and the current budget." +
                                            (difficulty.planningRating(target)?.let { " Target: $it." } ?: "") +
                                            " Choose another option to override it.")
                                }
                            }
                            CraftSourceChoices(stage, plan, listOf(role), craftBudget, market, difficulty, onAssign)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CraftSourceChoices(
    stage: CraftStage,
    plan: CraftSourcingPlan,
    roles: List<FilmCraft>,
    craftBudget: Long,
    market: CraftQuoteMarket,
    difficulty: EconomicDifficulty,
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!market.requiresOwnedCrew && roles.any { it in plan.assignments }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onAssign(roles, null) }) { Text("Use base crew") }
                EmpireHelpIcon("Use base crew", "Keep this craft in the film's base package. This releases the selected booking, adds no sourcing fee, and prevents the stage default from replacing your choice.")
            }
        }
        if (market.requiresOwnedCrew && roles.size == 1 && roles.single() in market.exemptions) {
            EmpireGameplayAction("Skip for this story",
                "Your story and genres do not need this craft. Skipping costs nothing and leaves it out of the craft score.",
                onClick = { onAssign(roles, CraftInvestment.EXEMPT) })
        }
        if (market.itemized && roles.all { it in contractedTalentCrafts }) {
            Text("Already covered by your cast or director contract.")
        }
        CraftInvestment.sourceOptions.filter { !market.itemized || roles.none { it in contractedTalentCrafts } }.forEach { investment ->
            val quotes = roles.map { plan.quote(it, investment, market) }
            val allAvailable = quotes.all { it != null }
            val amount = quotes.sumOf { it?.fee ?: 0 }
            val supplier = quotes.singleOrNull()?.supplier
            val canBook = allAvailable && plan.assign(stage, roles, investment, craftBudget, market) != null
            val score = roles.map { market.qualitySignal(it, investment) }.average().toInt()
            val rating = difficulty.planningRating(score)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = roles.all { plan.assignments[it] == investment },
                    onClick = { onAssign(roles, investment) },
                    enabled = canBook,
                    label = {
                        Column {
                            Text(if (allAvailable) listOfNotNull(investment.sourceLabel, "₹${amount}L", rating).joinToString(" · ")
                                else "${investment.sourceLabel} unavailable")
                            if (supplier != null) Text(supplier, style = MaterialTheme.typography.labelSmall)
                        }
                    },
                )
                val availability = when {
                    !allAvailable && investment == CraftInvestment.IN_HOUSE && market.requiresOwnedCrew ->
                        "This role needs studio staff who are free for the booking. Check your staff and other films."
                    !allAvailable -> "No supplier is available for this booking."
                    !canBook -> "The budget or stage crew capacity prevents this assignment."
                    else -> "Available to book now for the selected stage."
                }
                val terms = if (investment == CraftInvestment.IN_HOUSE) {
                    "No movie rental charge. Wages and overhead are paid through monthly studio accounts."
                } else {
                    "Accepting locks the supplier and movie-specific fee. Open quotes refresh weekly."
                }
                EmpireHelpIcon(investment.sourceLabel,
                    "$availability Cost ₹${amount}L. " + (rating?.let { "$it. " } ?: "") + terms)
            }
        }
    }
}
