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
    onSelect: (DirectorCreativeControl) -> Unit
) {
    Text("Creative control", style = MaterialTheme.typography.titleSmall)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DirectorCreativeControl.entries.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(option.label) })
        }
    }
    val quality = selected.qualityAdjustment(director)
    val qualityLabel = if (quality > 0) "+$quality" else quality.toString()
    val preproduction = ProductionEventSchedule.plannedStageDuration(0, selected)
    Text("Director fee ₹${selected.directorFee(director)}L · $preproduction pre-production days · Quality $qualityLabel")
}
