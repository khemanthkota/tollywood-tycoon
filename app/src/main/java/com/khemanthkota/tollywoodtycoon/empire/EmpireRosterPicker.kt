package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
) {
    var query by remember { mutableStateOf("") }
    var role by remember { mutableStateOf<LeadRole?>(null) }
    val hasPerformers = entries.any { it.profile.talent != null }
    val results = entries.filter { item ->
        (role == null || item.profile.talent?.role == role) &&
            item.profile.name.contains(query.trim(), ignoreCase = true)
    }.sortedWith(compareBy<RosterPickerEntry<T>> { it.requiredFilms > completedFilms || it.bookedTitle != null }
        .thenBy { it.person != recommended })

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(80) },
                    label = { Text("Search by name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasPerformers) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = role == null, onClick = { role = null }, label = { Text("All") })
                    FilterChip(selected = role == LeadRole.ACTOR, onClick = { role = LeadRole.ACTOR }, label = { Text("Actors") })
                    FilterChip(selected = role == LeadRole.ACTRESS, onClick = { role = LeadRole.ACTRESS }, label = { Text("Actresses") })
                }
                if (scoutingLeads > 0) {
                    Text("$scoutingLeads prospects in Market scouting", style = MaterialTheme.typography.bodySmall)
                }
                if (results.isEmpty()) Text("No matching names")
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(results, key = { it.person.name }) { item ->
                        val unlocked = item.requiredFilms <= completedFilms
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)
                                .clickable(enabled = unlocked && item.bookedTitle == null) { onSelect(item.person) }
                                .padding(vertical = 9.dp)) {
                                Text(item.profile.name, style = MaterialTheme.typography.titleSmall)
                                val details = when {
                                    !unlocked -> "Available after ${item.requiredFilms} released films"
                                    item.bookedTitle != null -> "Assigned to ${item.bookedTitle}"
                                    item.details != null -> if (item.person == selected) "Selected • ${item.details}" else item.details
                                    else -> listOfNotNull(
                                        "Selected".takeIf { item.person == selected },
                                        "₹${quoteFor(item.person) ?: item.profile.fee}L",
                                        difficulty.planningRating(item.profile.skill)?.let { "Skill $it" },
                                    ).joinToString(" · ")
                                }
                                Text(details, style = MaterialTheme.typography.bodySmall)
                            }
                            if (onProfile != null) {
                                TextButton(
                                    onClick = { onProfile(item.profile) },
                                    modifier = Modifier.semantics { contentDescription = "Open profile for ${item.profile.name}" }
                                ) { Text("Profile") }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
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
