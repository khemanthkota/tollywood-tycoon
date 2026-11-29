package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
    choices: Map<FilmCraft, CraftInvestment>,
    craftBudget: Long,
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
    onDismiss: () -> Unit,
) {
    var planningStage by remember(stage) { mutableStateOf(stage) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Department sourcing") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val uncommitted = (craftBudget - EmpireProductionCrafts.assess(choices).extraCost).coerceAtLeast(0)
                Text("₹${uncommitted}L available after current commitments.")
                Text("In-house crews have limited capacity. Freelancers add specialist support. Outside vendors handle the full role at a higher fee.")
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
                    Text(department.name.lowercase().replaceFirstChar { it.titlecase() }, style = MaterialTheme.typography.titleMedium)
                    val internalUsed = EmpireProductionCrafts.inHouseUsed(choices, department)
                    Text("In-house roles: $internalUsed/${EmpireProductionCrafts.IN_HOUSE_DEPARTMENT_CAPACITY} across this film")
                    if (roles.size > 1) {
                        Text("Assign all roles below", style = MaterialTheme.typography.labelMedium)
                        CraftSourceChoices(stage, choices, roles, craftBudget, onAssign)
                    }
                    roles.forEach { role ->
                        val name = if (role == FilmCraft.CINEMATOGRAPHY) "Cinematography and camera operation"
                            else role.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }
                        Text(name, style = MaterialTheme.typography.labelLarge)
                        Text(choices[role]?.sourceLabel ?: "Covered by base production budget", style = MaterialTheme.typography.bodySmall)
                        CraftSourceChoices(stage, choices, listOf(role), craftBudget, onAssign)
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
    choices: Map<FilmCraft, CraftInvestment>,
    roles: List<FilmCraft>,
    craftBudget: Long,
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (roles.any { it in choices }) {
            TextButton(onClick = { onAssign(roles, null) }) { Text("Use base crew") }
        }
        CraftInvestment.sourceOptions.forEach { investment ->
            FilterChip(
                selected = roles.all { choices[it] == investment },
                onClick = { onAssign(roles, investment) },
                enabled = EmpireProductionCrafts.source(choices, stage, roles, investment, craftBudget) != null,
                label = { Text("${investment.sourceLabel} · ₹${investment.cost * roles.size}L") },
            )
        }
    }
}
