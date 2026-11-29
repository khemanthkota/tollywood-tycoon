package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
    onAutoPlan: () -> Unit,
    onDismiss: () -> Unit,
) {
    val choices = plan.assignments
    var planningStage by remember(stage) { mutableStateOf(stage) }
    var openDepartment by remember(planningStage) { mutableStateOf<Department?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Department sourcing") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val uncommitted = (craftBudget - plan.cost).coerceAtLeast(0)
                Text("₹${uncommitted}L available after current commitments.")
                EmpireInfo("Department sourcing", "Use permanent crew within studio capacity or compare outside quotes. For example, a freelance editor adds a film cost while permanent crew wages run through studio payroll.")
                val autoPlan = plan.autoPlan(stage, craftBudget, filmBudget, market)
                TextButton(enabled = autoPlan != plan, onClick = onAutoPlan) {
                    Text("Auto-plan ${autoPlan.assignments.size - choices.size} roles · ₹${autoPlan.cost - plan.cost}L")
                }
                Text("Auto-planning fills open roles and keeps existing assignments.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CraftStage.entries.drop(stage.ordinal).forEach { phase ->
                        FilterChip(
                            selected = planningStage == phase,
                            onClick = { planningStage = phase },
                            label = { Text(phase.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }) },
                        )
                    }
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
                        Text("In-house roles: $internalUsed/${EmpireProductionCrafts.IN_HOUSE_DEPARTMENT_CAPACITY} this stage")
                        if (roles.size > 1) {
                            Text("Assign all roles below", style = MaterialTheme.typography.labelMedium)
                            CraftSourceChoices(stage, plan, roles, craftBudget, market, onAssign)
                        }
                        roles.forEach { role ->
                            val roleName = role.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }
                            Text(roleName, style = MaterialTheme.typography.labelLarge)
                            val booked = choices[role]?.let { plan.quote(role, it, market) }
                            Text(
                                if (booked != null) {
                                    val provider = booked.supplier ?: choices.getValue(role).sourceLabel
                                    "$provider booked · ₹${booked.fee}L"
                                } else "Covered by base production budget",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            CraftSourceChoices(stage, plan, listOf(role), craftBudget, market, onAssign)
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
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (roles.any { it in plan.assignments }) {
            TextButton(onClick = { onAssign(roles, null) }) { Text("Use base crew") }
        }
        CraftInvestment.sourceOptions.forEach { investment ->
            val quotes = roles.map { plan.quote(it, investment, market) }
            val allAvailable = quotes.all { it != null }
            val amount = quotes.sumOf { it?.fee ?: 0 }
            val supplier = quotes.singleOrNull()?.supplier
            FilterChip(
                selected = roles.all { plan.assignments[it] == investment },
                onClick = { onAssign(roles, investment) },
                enabled = allAvailable && plan.assign(stage, roles, investment, craftBudget, market) != null,
                label = {
                    if (!allAvailable) Text("${investment.sourceLabel} unavailable")
                    else Column {
                        Text("${investment.sourceLabel} · ₹${amount}L")
                        if (supplier != null && investment != CraftInvestment.IN_HOUSE) {
                            Text(supplier, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
            )
        }
    }
}
