package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun DirectorCreativeControlPicker(
    selected: DirectorCreativeControl,
    director: Director,
    genre: Genre,
    difficulty: EconomicDifficulty,
    onSelect: (DirectorCreativeControl) -> Unit
) {
    EmpireInfo("Creative control", "Choose who approves creative decisions. Director-led control can suit a director with strong genre experience. Producer-led control can limit spending and reduce room for experimentation.")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DirectorCreativeControl.entries.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(option.label) })
        }
    }
    val preproduction = ProductionEventSchedule.plannedStageDuration(0, selected)
    Text("Director fee ${CineCredits.lakh(selected.directorFee(director))} · $preproduction pre-production days")
    if (difficulty != EconomicDifficulty.EXPERT) {
        Text(selected.approach(director, genre), style = MaterialTheme.typography.bodySmall)
    }
}
