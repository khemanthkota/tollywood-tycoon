package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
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

@Composable
internal fun StudioCraftStaffDialog(
    staff: CraftStaff,
    availableCash: Long,
    managerSalaries: Int,
    onSave: (StaffChange) -> Boolean,
    onDismiss: () -> Unit
) {
    var stage by remember { mutableStateOf(CraftStage.PRE_PRODUCTION) }
    var saveError by remember { mutableStateOf(false) }
    fun apply(change: StaffChange) { saveError = !onSave(change) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Permanent craft staff") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("₹${staff.salaries}L monthly wages · +${staff.potentialQualityBonus} potential quality when assigned")
                Text("Use In-house or Freelance on a specialist's craft to involve them and earn film credits.")
                Text("Specialists gain experience on each completed film. Wages come from studio payroll.")
                if (saveError) Text("Staff change could not be saved.", color = MaterialTheme.colorScheme.error)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CraftStage.entries.forEach { group ->
                        FilterChip(selected = stage == group, onClick = { stage = group }, label = {
                            Text(group.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() })
                        })
                    }
                }
                CraftStaffRole.entries.filter { it.craft.stage == stage }.forEach { role ->
                    HorizontalDivider()
                    Text(role.label, style = MaterialTheme.typography.titleSmall)
                    val specialist = staff.specialists[role]
                    if (specialist == null) {
                        Text("₹${role.salary}L per month")
                        val hire = staff.recruit(role, availableCash, managerSalaries)
                        TextButton(enabled = hire != null, onClick = { hire?.let(::apply) }) {
                            Text("Recruit · ₹${role.hiringCost}L")
                        }
                    } else {
                        Text("Skill ${specialist.skill} · Films ${specialist.filmCredits} · ₹${role.salary}L/month")
                        Row {
                            val training = staff.train(role, availableCash)
                            TextButton(enabled = training != null, onClick = { training?.let(::apply) }) {
                                Text("Train · ₹${role.trainingCost}L")
                            }
                            TextButton(onClick = { apply(staff.dismiss(role)) }) { Text("Dismiss") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
