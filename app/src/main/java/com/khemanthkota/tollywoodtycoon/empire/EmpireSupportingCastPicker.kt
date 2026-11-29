package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpireSupportingCastPicker(
    selected: Map<SupportingRole, Talent>,
    lead: Talent,
    genre: Genre,
    script: StoryScript?,
    roster: TalentRoster,
    slots: ProductionSlots,
    career: Career,
    day: Int,
    onSelect: (Map<SupportingRole, Talent>) -> Unit
) {
    var roleToCast by remember { mutableStateOf<SupportingRole?>(null) }
    SupportingRole.entries.forEach { role ->
        val character = supportingCharacter(role, genre, script)
        Text("${role.label} · ${character.description}")
        val talent = selected[role]
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { roleToCast = role }) {
                Text(talent?.displayName ?: "Cast ${role.label.lowercase()}")
            }
            if (talent != null) {
                TextButton(onClick = { onSelect(selected - role) }) { Text("Remove") }
            }
        }
        if (talent != null) {
            val fee = quoteSupportingCast(role, talent, career, day).feeLakh
            Text("${character.suitability(talent).label} · ₹${fee}L")
            slots.bookedProduction(talent)?.let { booking -> Text("Assigned to ${booking.production.plan.title}") }
        }
    }
    roleToCast?.let { role ->
        val character = supportingCharacter(role, genre, script)
        val occupied = selected.filterKeys { it != role }.values.toSet() + lead
        EmpireRosterPicker(
            title = role.label,
            entries = Talent.entries.filter { roster.canBrowse(it) && it !in occupied }.map { talent ->
                RosterPickerEntry(
                    person = talent,
                    profile = talent.profile(),
                    requiredFilms = talent.requiredFilms,
                    bookedTitle = slots.bookedProduction(talent)?.production?.plan?.title,
                    details = "${character.suitability(talent).label} · ₹${quoteSupportingCast(role, talent, career, day).feeLakh}L"
                )
            },
            selected = selected[role],
            completedFilms = career.completed,
            onSelect = { talent -> onSelect(selected + (role to talent)); roleToCast = null },
            onDismiss = { roleToCast = null }
        )
    }
}
