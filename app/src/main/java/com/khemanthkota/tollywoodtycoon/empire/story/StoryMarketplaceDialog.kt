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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.padding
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

private enum class StoryMarketView { LIVE, CATALOGUE, OWNED }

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
    marketEconomy: Boolean = false,
) {
    fun rightsPrice(story: StoryScript) = if (marketEconomy) Prices.at(story.fee, day) else story.fee
    var view by remember { mutableStateOf(StoryMarketView.LIVE) }
    var genre by remember { mutableStateOf<Genre?>(null) }
    var scope by remember { mutableStateOf<StoryProductionScope?>(null) }
    var search by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(StoryMarketOrder.PRICE) }
    var affordableOnly by remember { mutableStateOf(false) }
    var sale by remember { mutableStateOf<StoryScript?>(null) }
    val live = remember(day) { StoryMarketplace.slate(day) }
    val catalogue = when (view) {
        StoryMarketView.LIVE -> live
        StoryMarketView.CATALOGUE -> StoryScript.entries
        StoryMarketView.OWNED -> library.owned
    }
    val matching = remember(catalogue, genre, scope, search, order) {
        StoryMarketplace.matching(catalogue, genre, scope, search, order)
    }
    val scripts = if (affordableOnly && view == StoryMarketView.LIVE) {
        matching.filter { it in library.owned || rightsPrice(it) <= spendableCash }
    } else matching

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Story rights") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = view == StoryMarketView.LIVE, onClick = { view = StoryMarketView.LIVE },
                        label = { Text("For sale (${live.size})") })
                    FilterChip(selected = view == StoryMarketView.CATALOGUE, onClick = { view = StoryMarketView.CATALOGUE },
                        label = { Text("Full library (${StoryScript.entries.size})") })
                    FilterChip(selected = view == StoryMarketView.OWNED, onClick = { view = StoryMarketView.OWNED },
                        label = { Text("Owned (${library.owned.size})") })
                }
                if (view != StoryMarketView.OWNED) {
                    Text("Market refresh: ${empireCalendarDate(StoryMarketplace.nextRotation(day))}.",
                        style = MaterialTheme.typography.bodySmall)
                }
                Text("${scripts.size} matching · ${StoryScript.entries.size} total stories", style = MaterialTheme.typography.bodySmall)
                if (view == StoryMarketView.CATALOGUE) {
                    Text("Browse every story. Stories not currently for sale show their next offer date.", style = MaterialTheme.typography.bodySmall)
                }
                if (genre != null || scope != null || search.isNotBlank() || affordableOnly || order != StoryMarketOrder.PRICE) {
                    TextButton(onClick = { genre = null; scope = null; search = ""; affordableOnly = false; order = StoryMarketOrder.PRICE }) { Text("Reset filters") }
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
                    StoryMarketFilter(order.label, StoryMarketOrder.entries, { it.label }) { order = it }
                    if (view == StoryMarketView.LIVE) {
                        FilterChip(selected = affordableOnly, onClick = { affordableOnly = !affordableOnly },
                            label = { Text("Within budget") })
                    }
                }
                if (scripts.isEmpty()) {
                    Text(if (view == StoryMarketView.OWNED && library.owned.isEmpty()) "Your acquired stories will appear here."
                        else "No stories match these filters. Reset filters or browse the full library.")
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(scripts, key = { it.name }) { script ->
                        var expanded by remember(script) { mutableStateOf(false) }
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(script.title, style = MaterialTheme.typography.titleSmall)
                            Text("${performanceLabel(script.genre.name)} · ${script.scope.label} production",
                                style = MaterialTheme.typography.labelMedium)
                            Text("Written by ${script.writer}", style = MaterialTheme.typography.labelMedium)
                            Text(script.premise, maxLines = if (expanded) Int.MAX_VALUE else 2)
                            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Less detail" else "Story details") }
                            if (expanded) {
                            script.detail?.let { Text(it.brief, style = MaterialTheme.typography.bodySmall) }
                            difficulty.planningRating(script.scriptQuality)?.let {
                                Text("Script · $it", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Lead role · ${script.lead}", style = MaterialTheme.typography.bodySmall)
                            script.coLead?.let { Text("Co-lead · $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (script in library.owned) {
                                Text("Rights owned")
                                adaptations[script]?.let { count -> Text("Released adaptations · $count") }
                                val current = activeAdaptation(script)
                                if (current != null) Text("In production · $current")
                                if (current == null) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (onUse != null) TextButton(onClick = { onUse(script) }) { Text("Use ${script.title}") }
                                        TextButton(onClick = { sale = script }) { Text("Sell rights · ${CineCredits.lakh(rightsPrice(script)/2)}") }
                                    }
                                }
                            } else if (script in live) {
                                Button(enabled = spendableCash >= rightsPrice(script), onClick = { onBuy(script) }, elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)) {
                                    Text("Buy rights · ${CineCredits.lakh(rightsPrice(script))}")
                                }
                                if (spendableCash < rightsPrice(script)) {
                                    Text("Requires ${CineCredits.lakh(rightsPrice(script) - spendableCash.coerceAtLeast(0))} more available cash.",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                val offer = remember(script, day) { StoryMarketplace.nextOfferDay(script, day) }
                                Text(offer?.let { "Returns ${empireCalendarDate(it)} · Rights ${CineCredits.lakh(rightsPrice(script))}" }
                                    ?: "Unavailable for purchase · Rights ${CineCredits.lakh(rightsPrice(script))}",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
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
            text = { Text("Your studio receives ${CineCredits.lakh(rightsPrice(script)/2)}. Buy the rights again before starting another movie based on this story.") },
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
