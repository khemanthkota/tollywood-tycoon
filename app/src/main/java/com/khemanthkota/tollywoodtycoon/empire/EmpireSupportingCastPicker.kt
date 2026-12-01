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
    leads: Set<Talent>,
    genre: Genre,
    script: StoryScript?,
    roster: TalentRoster,
    activePerformers: List<Talent>,
    slots: ProductionSlots,
    career: Career,
    day: Int,
    director: Director,
    feePool: Int,
    onSelect: (Map<SupportingRole, Talent>) -> Unit
) {
    var roleToCast by remember { mutableStateOf<SupportingRole?>(null) }
    SupportingRole.entries.forEach { role ->
        val character = supportingCharacter(role, genre, script) ?: return@forEach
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
            Text(listOfNotNull(career.difficulty.castingFit(character.suitability(talent)), "₹${fee}L").joinToString(" · "))
            slots.bookedProduction(talent)?.let { booking -> Text("Assigned to ${booking.production.plan.title}") }
        }
    }
    roleToCast?.let { role ->
        val character = supportingCharacter(role, genre, script) ?: return@let
        val occupied = selected.filterKeys { it != role }.values.toSet() + leads
        val quotes = activePerformers.filter { roster.canBrowse(it) && it !in occupied }
            .map { quoteSupportingCast(role, it, career, day) }
        val committedFees = selected.filterKeys { it != role }.entries.sumOf { (otherRole, talent) ->
            quoteSupportingCast(otherRole, talent, career, day).feeLakh
        }
        val recommendation = directorCastingRecommendation(
            character, director,
            quotes.filter { roster.isAvailable(it.talent, career.completed) && slots.bookedProduction(it.talent) == null },
            feePool - committedFees
        ).takeUnless { career.difficulty == EconomicDifficulty.EXPERT }
        EmpireRosterPicker(
            title = role.label,
            entries = quotes.map { quote ->
                val talent = quote.talent
                val details = listOfNotNull(career.difficulty.castingFit(character.suitability(talent)),
                    "₹${quote.feeLakh}L").joinToString(" · ")
                RosterPickerEntry(
                    person = talent,
                    profile = talent.profile(),
                    requiredFilms = talent.requiredFilms,
                    bookedTitle = slots.bookedProduction(talent)?.production?.plan?.title,
                    details = if (quote == recommendation) "Director recommends · $details" else details
                )
            },
            recommended = recommendation?.talent,
            selected = selected[role],
            completedFilms = career.completed,
            onSelect = { talent -> onSelect(selected + (role to talent)); roleToCast = null },
            onDismiss = { roleToCast = null }
        )
    }
}
