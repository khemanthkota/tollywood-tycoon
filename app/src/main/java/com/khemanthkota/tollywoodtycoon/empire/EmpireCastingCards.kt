package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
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
    gameDay: Int = 0,
    onDismiss: () -> Unit
) {
    val photos = remember(profile) { profile.albumPhotos() }
    var section by remember(profile) { mutableStateOf("About") }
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
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val pages = listOf("About", "Skills") + listOf("Photos").takeIf { photos.isNotEmpty() }.orEmpty()
                    pages.forEach { label ->
                        FilterChip(selected = section == label, onClick = { section = label }, label = { Text(label) })
                    }
                }
                Column(Modifier.heightIn(max = 285.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (section) {
                        "Skills" -> CelebrityRatingChart(profile)
                        "Photos" -> photos.forEachIndexed { index, photo ->
                            OutlinedButton(onClick = { openPhoto = index },
                                modifier = Modifier.semantics { contentDescription = "Open ${photo.album.label} album" }) {
                                Text(photo.album.label)
                            }
                        }
                        else -> {
                            val years = gameDay.coerceAtLeast(0) / 365
                            val baseAge = (if (profile.director != null) 30 else 22) + Math.floorMod(profile.name.hashCode(), 13)
                            Text("${profile.role} · Age ${baseAge + years}", style = MaterialTheme.typography.titleSmall)
                            Text(profile.biography)
                            Text("Booking fee ₹${profile.fee}L")
                            Text("Films with this studio: ${filmography.size}")
                            Text(booking?.let { "Booked · $it" } ?: "No current studio booking")
                            profile.appeal?.let { ProfileBar("Popularity", it, EmpireMint) }
                            profile.ratings.firstOrNull { it.label == "Action" }?.let {
                                ProfileBar("Stunt readiness", it.score, EmpireLilac)
                            }
                            trust?.let { ProfileBar("Studio trust", it, EmpireMint) }
                            activeAgreement?.let { Text("Agreement: ${it.remainingFilms} films left · ₹${it.fee}L each") }
                            filmography.take(3).forEach { film ->
                                Text(listOfNotNull(film.title, film.commercialOutcome?.label).joinToString(" · "))
                            }
                        }
                    }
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
    profile.ratings.forEach { rating -> ProfileBar(rating.label, rating.score, EmpireLilac) }
}

@Composable
private fun ProfileBar(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("$label ${score.coerceIn(0, 100)}/100", style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(progress = { score.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxWidth().height(6.dp).semantics { contentDescription = label }, color = color)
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
