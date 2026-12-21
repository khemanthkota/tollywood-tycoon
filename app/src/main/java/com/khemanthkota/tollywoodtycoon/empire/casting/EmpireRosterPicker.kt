package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal data class RosterPickerEntry<T : Enum<T>>(
    val person: T,
    val profile: CelebrityProfile,
    val requiredFilms: Int,
    val bookedTitle: String? = null,
    val details: String? = null,
)

@Composable
internal fun <T : Enum<T>> EmpireRosterPicker(
    title: String,
    entries: List<RosterPickerEntry<T>>,
    selected: T?,
    completedFilms: Int,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    scoutingLeads: Int = 0,
    onProfile: ((CelebrityProfile) -> Unit)? = null,
    recommended: T? = null,
    difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD,
    quoteFor: (T) -> Int? = { null },
    visible: Boolean = true,
) {
    var query by remember { mutableStateOf("") }
    var role by remember { mutableStateOf<LeadRole?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var availableOnly by remember { mutableStateOf(false) }
    if (!visible) return
    val hasPerformers = entries.any { it.profile.talent != null }
    val results = entries.filter { item ->
        (!availableOnly || (item.requiredFilms <= completedFilms && item.bookedTitle == null)) &&
            (role == null || item.profile.talent?.role == role) &&
            item.profile.name.contains(query.trim(), ignoreCase = true)
    }.sortedWith(compareBy<RosterPickerEntry<T>> { it.requiredFilms > completedFilms || it.bookedTitle != null }
        .thenBy { it.person != recommended })
    LaunchedEffect(query, role, availableOnly) {
        if (results.isNotEmpty()) listState.scrollToItem(0)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // Search results can extend below the keyboard or a short dialog viewport.
            // Scroll the whole body; keep Close outside this scrolling area.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(80) },
                    label = { Text("Search by name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasPerformers) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = role == null, onClick = { role = null }, label = { Text("All") })
                    FilterChip(selected = role == LeadRole.ACTOR, onClick = { role = LeadRole.ACTOR }, label = { Text("Actors") })
                    FilterChip(selected = role == LeadRole.ACTRESS, onClick = { role = LeadRole.ACTRESS }, label = { Text("Actresses") })
                }
                if (scoutingLeads > 0) {
                    Text("$scoutingLeads prospects in Market scouting", style = MaterialTheme.typography.bodySmall)
                }
                FilterChip(selected = availableOnly, onClick = { availableOnly = !availableOnly }, label = { Text("Available only") })
                if (results.isEmpty()) Text("No matching profiles. Try changing filters.")
                if (results.isNotEmpty()) Text(
                    "${results.size} profiles · Swipe left or right",
                    style = MaterialTheme.typography.labelMedium
                )
                if (results.isNotEmpty()) {
                    val index = listState.firstVisibleItemIndex.coerceIn(0, results.lastIndex)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = index > 0, onClick = { coroutineScope.launch { listState.animateScrollToItem((index - 1).coerceAtLeast(0)) } }) { Text("Previous") }
                        Text("${index + 1} / ${results.size}", style = MaterialTheme.typography.labelMedium)
                        TextButton(enabled = index < results.lastIndex, onClick = { coroutineScope.launch { listState.animateScrollToItem((index + 1).coerceAtMost(results.lastIndex)) } }) { Text("Next") }
                    }
                }
                LazyRow(modifier = Modifier.testTag("roster-results"), state = listState, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(results, key = { it.person.name }) { item ->
                        val unlocked = item.requiredFilms <= completedFilms
                        val isSelected = item.person == selected
                        Card(
                            modifier = Modifier.width(240.dp),
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) Color(0xFFFFCD69) else Color(0xFF78627C)),
                            colors = CardDefaults.cardColors(containerColor = if (isSelected)
                                Color(0xFF184D40) else Color(0xFF302341))
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CelebrityCastingPortrait(item.profile)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(item.profile.name, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                                        Text(when {
                                            isSelected -> "✓ Selected"
                                            !unlocked -> "Locked"
                                            item.bookedTitle != null -> "Booked"
                                            else -> "Available"
                                        }, color = if (!unlocked || item.bookedTitle != null) Color(0xFFFFB5A4) else Color(0xFFA3E8BC),
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                val details = when {
                                    !unlocked -> "Available after ${item.requiredFilms} released films"
                                    item.bookedTitle != null -> "Assigned to ${item.bookedTitle}"
                                    item.details != null -> item.details
                                    else -> listOfNotNull(
                                        "${CineCredits.lakh(quoteFor(item.person) ?: item.profile.fee)}",
                                        difficulty.planningRating(item.profile.skill)?.let { "Skill $it" }
                                    ).joinToString(" · ")
                                }
                                Text(details, color = Color(0xFFFFD88A), style = MaterialTheme.typography.bodySmall)
                                CelebrityStrengthSummary(item.profile)
                                Button(
                                    onClick = { onSelect(item.person) },
                                    enabled = unlocked && item.bookedTitle == null && !isSelected,
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("roster-select-${item.person.name}")
                                ) { Text(if (isSelected) "Selected" else if (onProfile == null) "View / Select" else "Select") }
                                if (onProfile != null) TextButton(
                                    onClick = { onProfile(item.profile) },
                                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Open profile for ${item.profile.name}" }
                                ) { Text("Profile") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.testTag("roster-picker-close")) { Text("Close") } }
    )
}

@Composable
internal fun EmpireRosterPages(roster: List<Talent>, content: @Composable (Talent) -> Unit) {
    val pageSize = 8
    var page by remember(roster) { mutableIntStateOf(0) }
    val lastPage = roster.lastIndex.coerceAtLeast(0) / pageSize
    roster.drop(page * pageSize).take(pageSize).forEach { content(it) }
    if (lastPage > 0) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = page > 0, onClick = { page-- }) { Text("Previous") }
            Text("Page ${page + 1} of ${lastPage + 1}")
            TextButton(enabled = page < lastPage, onClick = { page++ }) { Text("Next") }
        }
    }
}
