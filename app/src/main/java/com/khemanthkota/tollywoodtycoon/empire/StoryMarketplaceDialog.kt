package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
internal fun StoryMarketplaceDialog(
    day: Int,
    difficulty: EconomicDifficulty,
    library: StoryLibrary,
    activeAdaptation: (StoryScript) -> String?,
    adaptations: Map<StoryScript, Int>,
    spendableCash: Long,
    error: String,
    onBuy: (StoryScript) -> Unit,
    onSell: (StoryScript) -> Unit,
    onUse: ((StoryScript) -> Unit)?,
    onDismiss: () -> Unit,
) {
    var ownedOnly by remember { mutableStateOf(false) }
    var genre by remember { mutableStateOf<Genre?>(null) }
    var scope by remember { mutableStateOf<StoryProductionScope?>(null) }
    var search by remember { mutableStateOf("") }
    var sale by remember { mutableStateOf<StoryScript?>(null) }
    val catalogue = if (ownedOnly) library.owned else StoryMarketplace.slate(day)
    val scripts = remember(catalogue, genre, scope, search) { StoryMarketplace.matching(catalogue, genre, scope, search) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Story rights") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !ownedOnly, onClick = { ownedOnly = false }, label = { Text("This rotation") })
                    FilterChip(selected = ownedOnly, onClick = { ownedOnly = true }, label = { Text("Owned (${library.owned.size})") })
                }
                if (!ownedOnly) {
                    Text("Next rotation · ${empireCalendarDate(StoryMarketplace.nextRotation(day))}",
                        style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it.take(80) },
                    label = { Text("Search stories or writers") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StoryMarketFilter(
                        genre?.let { performanceLabel(it.name) } ?: "All genres",
                        listOf(null) + Genre.entries,
                        { it?.let { item -> performanceLabel(item.name) } ?: "All genres" }
                    ) { genre = it }
                    StoryMarketFilter(scope?.label ?: "All scopes", listOf(null) + StoryProductionScope.entries,
                        { it?.label ?: "All scopes" }) { scope = it }
                }
                if (scripts.isEmpty()) {
                    Text(if (ownedOnly && library.owned.isEmpty()) "Your acquired stories will appear here."
                        else "No stories match these filters.")
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(scripts, key = { it.name }) { script ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(script.title, style = MaterialTheme.typography.titleSmall)
                            Text("${performanceLabel(script.genre.name)} · ${script.scope.label} production",
                                style = MaterialTheme.typography.labelMedium)
                            Text("Written by ${script.writer}", style = MaterialTheme.typography.labelMedium)
                            Text(script.premise)
                            difficulty.planningRating(script.scriptQuality)?.let {
                                Text("Script · $it", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Lead role · ${script.lead}", style = MaterialTheme.typography.bodySmall)
                            script.coLead?.let { Text("Co-lead · $it", style = MaterialTheme.typography.bodySmall) }
                            if (script in library.owned) {
                                Text("Rights owned")
                                adaptations[script]?.let { count -> Text("Released adaptations · $count") }
                                val current = activeAdaptation(script)
                                if (current != null) Text("In production · $current")
                                if (current == null) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (onUse != null) TextButton(onClick = { onUse(script) }) { Text("Use ${script.title}") }
                                        TextButton(onClick = { sale = script }) { Text("Sell rights · ₹${script.resalePrice}L") }
                                    }
                                }
                            } else OutlinedButton(enabled = spendableCash >= script.fee, onClick = { onBuy(script) }) {
                                Text("Buy rights • ₹${script.fee}L")
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
    sale?.let { script ->
        AlertDialog(
            onDismissRequest = { sale = null },
            title = { Text("Sell rights to ${script.title}?") },
            text = { Text("Your studio receives ₹${script.resalePrice}L. Buy the rights again before starting another movie based on this story.") },
            confirmButton = { TextButton(onClick = { sale = null; onSell(script) }) { Text("Sell rights") } },
            dismissButton = { TextButton(onClick = { sale = null }) { Text("Keep story") } },
        )
    }
}

@Composable
private fun <T> StoryMarketFilter(label: String, items: List<T>, text: (T) -> String, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(text = { Text(text(item)) }, onClick = {
                    onSelect(item)
                    expanded = false
                })
            }
        }
    }
}
