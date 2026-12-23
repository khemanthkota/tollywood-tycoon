package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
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
    generation: GenerationalRoster,
    slots: ProductionSlots,
    career: Career,
    director: Director,
    feePool: Int,
    onProfile: (CelebrityProfile) -> Unit,
    quote: (SupportingRole, Talent) -> SupportingCastMember,
    profileOpen: Boolean = false,
    originalBrief: OriginalStoryBrief? = null,
    gameDay: Int = 0,
    onSelect: (Map<SupportingRole, Talent>) -> Unit
) {
    var roleToCast by remember { mutableStateOf<SupportingRole?>(null) }
    Text("Supporting roles are optional. An unnamed actor plays any role you leave empty.",
        style = MaterialTheme.typography.bodySmall)
    SupportingRole.entries.forEach { role ->
        val character = supportingCharacter(role, genre, script, originalBrief) ?: return@forEach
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
            val fee = quote(role, talent).feeLakh
            val status = when {
                !generation.canCastSupporting(role, talent) -> "Unavailable for this role"
                talent in generation.specialAppearances -> "Retired · Special appearance"
                else -> null
            }
            EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireMint) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val profile = talent.profile()
                    CelebrityCastingPortrait(profile, gameDay)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(talent.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(listOfNotNull(status, career.difficulty.castingFit(character.suitability(talent)), "${CineCredits.lakh(fee)}").joinToString(" · "),
                            color = Color(0xFFFFD88A), style = MaterialTheme.typography.bodySmall)
                        CelebrityStrengthSummary(profile)
                        slots.bookedProduction(talent)?.let { booking -> Text("Assigned to ${booking.production.plan.title}", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
    roleToCast?.let { role ->
        val character = supportingCharacter(role, genre, script, originalBrief) ?: return@let
        val occupied = selected.filterKeys { it != role }.values.toSet() + leads
        val quotes = generation.supportingPerformers.filter {
            generation.canCastSupporting(role, it) && roster.canBrowse(it) && it !in occupied
        }
            .map { quote(role, it) }
        val committedFees = selected.filterKeys { it != role }.entries.sumOf { (otherRole, talent) ->
            quote(otherRole, talent).feeLakh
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
                val appearance = "Retired · Special appearance".takeIf { talent in generation.specialAppearances }
                val details = listOfNotNull(appearance, career.difficulty.castingFit(character.suitability(talent)),
                    "${CineCredits.lakh(quote.feeLakh)}").joinToString(" · ")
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
            onDismiss = { roleToCast = null },
            visible = !profileOpen,
            difficulty = career.difficulty,
            gameDay = gameDay,
            quoteFor = { talent -> quotes.firstOrNull { it.talent == talent }?.feeLakh },
            onProfile = { profile -> onProfile(profile) }
        )
    }
}
