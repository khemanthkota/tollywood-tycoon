package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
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
    filmography: List<FilmResult> = emptyList(),
    booking: String? = null,
    onDismiss: () -> Unit
) {
    val photos = remember(profile) { profile.albumPhotos() }
    var openPhoto by remember(profile) { mutableIntStateOf(-1) }
    if (openPhoto in photos.indices) {
        EmpireCelebrityGallery(profile.name, photos, openPhoto) { openPhoto = -1 }
        return
    }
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
                Text(booking?.let { "Booked · $it" } ?: "No current studio booking")
                if (filmography.isNotEmpty()) {
                    Text("Studio filmography · ${filmography.size} films", style = MaterialTheme.typography.titleSmall)
                    filmography.take(5).forEach { film ->
                        val released = film.actualReleaseDay.takeIf { it >= 0 }?.let(::empireCalendarDate)
                        Text(listOfNotNull(film.title, released, film.commercialOutcome?.label).joinToString(" · "))
                    }
                }
                if (photos.isNotEmpty()) {
                    Text("Photo albums", style = MaterialTheme.typography.titleSmall)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        photos.forEachIndexed { index, photo ->
                            OutlinedButton(
                                onClick = { openPhoto = index },
                                modifier = Modifier.semantics { contentDescription = "Open ${photo.album.label} album" }
                            ) { Text(photo.album.label) }
                        }
                    }
                }
                if (profile.ratings.isNotEmpty()) {
                    CelebrityRatingChart(profile)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun CelebrityRatingChart(profile: CelebrityProfile) {
    val ranked = profile.ratings.sortedByDescending { it.score }
    Text("Skill ratings", style = MaterialTheme.typography.titleMedium)
    Text("Strengths · " + ranked.take(2).joinToString { it.label })
    Text("Developing · " + ranked.takeLast(2).joinToString { it.label })
    val fitGuidance = if (profile.talent != null) {
        "Genre specialties improve original film quality. Adaptations use script fit."
    } else {
        "Genre specialties matter when you choose the director's cut."
    }
    Text(fitGuidance, style = MaterialTheme.typography.bodySmall)
    profile.ratings.forEach { rating ->
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(rating.label, style = MaterialTheme.typography.bodyMedium)
                Text("${rating.score}/100", style = MaterialTheme.typography.labelMedium)
            }
            LinearProgressIndicator(
                progress = { rating.score / 100f },
                modifier = Modifier.fillMaxWidth().height(5.dp)
            )
        }
    }
}

@Composable
private fun CelebrityInitials(profile: CelebrityProfile, size: Dp = 36.dp) {
    val portrait = profile.portrait()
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
