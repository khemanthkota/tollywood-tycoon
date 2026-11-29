package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.khemanthkota.tollywoodtycoon.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun <T : Enum<T>> EmpireCastingCards(
    roster: List<T>,
    selection: T,
    profileFor: (T) -> CelebrityProfile,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    booking: (T) -> ProductionSlot? = { null },
    onProfile: (CelebrityProfile) -> Unit
) {
    LazyRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(roster, key = { it.name }) { person ->
            val profile = profileFor(person)
            val selected = person == selection
            val assigned = booking(person)
            Card(
                modifier = Modifier.width(214.dp),
                colors = CardDefaults.cardColors(containerColor = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                })
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CelebrityInitials(profile)
                        Column {
                            Text(profile.name, style = MaterialTheme.typography.titleSmall)
                            Text("₹${profile.fee}L", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    assigned?.let {
                        Text("Assigned to ${it.production.plan.title}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                    Row {
                        TextButton(
                            enabled = !selected && assigned == null,
                            onClick = { onSelect(person) },
                            modifier = Modifier.semantics {
                                contentDescription = if (selected) "${profile.name} selected" else "Select ${profile.name}"
                            }
                        ) { Text(if (selected) "Selected" else "Select") }
                        TextButton(
                            onClick = { onProfile(profile) },
                            modifier = Modifier.semantics { contentDescription = "Profile for ${profile.name}" }
                        ) { Text("Profile") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmpireCelebrityProfile(
    profile: CelebrityProfile,
    trust: Int?,
    activeAgreement: TalentContract?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CelebrityInitials(profile, 64.dp)
                Text(profile.name)
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(profile.role, style = MaterialTheme.typography.titleSmall)
                Text(profile.biography)
                Text("Booking fee ₹${profile.fee}L • Skill ${profile.skill}/100")
                if (profile.specialties.isNotEmpty()) {
                    Text("Specialties: " + profile.specialties.joinToString { it.name.lowercase().replaceFirstChar(Char::titlecase) })
                }
                profile.appeal?.let { Text("Audience appeal $it/100") }
                trust?.let { Text("Studio trust $it/100") }
                activeAgreement?.let {
                    Text("Multi-film agreement: ${it.remainingFilms} films remaining • ₹${it.fee}L per film")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun CelebrityInitials(profile: CelebrityProfile, size: Dp = 36.dp) {
    val portrait = when (profile.talent) {
        Talent.NEWCOMER -> R.drawable.empire_portrait_aadi
        Talent.ESTABLISHED -> R.drawable.empire_portrait_sahiti
        Talent.STAR -> R.drawable.empire_portrait_rayan
        Talent.ANIKA_VELURI -> R.drawable.empire_portrait_anika
        Talent.DEV_MARLAPUDI -> R.drawable.empire_portrait_dev
        Talent.MEERA_VANAM -> R.drawable.empire_portrait_meera
        Talent.KIRAN_TELAGAM -> R.drawable.empire_portrait_kiran
        null -> when (profile.name) {
            Director.DEBUT.displayName -> R.drawable.empire_portrait_leela
            Director.EXPERIENCED.displayName -> R.drawable.empire_portrait_rohan
            Director.PREMIUM.displayName -> R.drawable.empire_portrait_veda
            else -> null
        }
        else -> null
    }
    if (portrait != null) {
        Surface(shape = CircleShape, modifier = Modifier.size(size)) {
            Image(painterResource(portrait), contentDescription = null, contentScale = ContentScale.Crop)
        }
        return
    }
    val initials = profile.name.split(' ').take(2).joinToString("") { it.first().toString() }
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Text(initials, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
