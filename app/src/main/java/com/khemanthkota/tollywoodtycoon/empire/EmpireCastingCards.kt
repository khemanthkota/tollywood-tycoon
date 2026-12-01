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
    studioFilms: Int = 0,
    filmography: List<CelebrityFilmCredit> = emptyList(),
    booking: String? = null,
    gameDay: Int = 0,
    difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD,
    careerStage: TalentCareerStage? = null,
    roleFees: List<String> = emptyList(),
    specialAppearanceAvailable: Boolean = false,
    onDismiss: () -> Unit
) {
    val photos = remember(profile, gameDay) { profile.galleryAt(gameDay) }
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
                CelebrityInitials(profile, 64.dp, gameDay)
                Text(profile.name)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val pages = listOf("About", "Skills", "Filmography") + listOf("Photos").takeIf { photos.isNotEmpty() }.orEmpty()
                    pages.forEach { label ->
                        FilterChip(selected = section == label, onClick = { section = label }, label = { Text(label) })
                    }
                }
                Column(Modifier.heightIn(max = 285.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (section) {
                        "Skills" -> if (difficulty == EconomicDifficulty.EXPERT) {
                            Text("Known for " + profile.specialties.joinToString { it.name.lowercase() })
                            Text("Open Filmography to compare public results by genre.")
                        } else {
                            CelebrityRatingChart(profile, difficulty)
                        }
                        "Filmography" -> CelebrityFilmography(filmography)
                        "Photos" -> LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(photos.size) { index ->
                                val photo = photos[index]
                                Card(onClick = { openPhoto = index }, modifier = Modifier.width(108.dp)
                                    .semantics { contentDescription = "Open ${photo.album.label} album" }) {
                                    Image(painterResource(photo.image), contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(119.dp))
                                    Text(photo.album.label, modifier = Modifier.padding(8.dp),
                                        style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        else -> {
                            Text("${profile.role} · Age ${profile.ageAt(gameDay)}", style = MaterialTheme.typography.titleSmall)
                            careerStage?.let { stage ->
                                Text("Career stage · ${stage.label}", style = MaterialTheme.typography.labelLarge)
                                if (stage == TalentCareerStage.RETIRED) {
                                    Text(if (specialAppearanceAvailable) "Available for selected supporting roles"
                                        else "Unavailable for new bookings", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(profile.biography)
                            if (roleFees.isEmpty() && profile.director != null) Text("Booking fee ₹${profile.fee}L")
                            roleFees.forEach { Text(it) }
                            Text("Films with this studio · $studioFilms")
                            Text(booking?.let { "Booked · $it" } ?: "No current studio booking")
                            profile.appeal?.let { ProfileBar("Popularity", it, EmpireMint) }
                            trust?.let { ProfileBar("Studio trust", it, EmpireMint) }
                            activeAgreement?.let { Text("Agreement: ${it.remainingFilms} films left · ₹${it.fee}L each") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun CelebrityRatingChart(profile: CelebrityProfile, difficulty: EconomicDifficulty) {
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
        if (difficulty == EconomicDifficulty.ACCESSIBLE) {
            ProfileBar("${rating.label} · ${rating.score}/100", rating.score, EmpireLilac)
        } else {
            val lower = (rating.score / 10) * 10
            Text("${rating.label} · estimated $lower–${(lower + 9).coerceAtMost(100)}")
        }
    }
}

@Composable
private fun CelebrityFilmography(films: List<CelebrityFilmCredit>) {
    if (films.isEmpty()) {
        Text("No public feature credits yet.")
        return
    }
    val rated = films.mapNotNull { it.verdict }
    if (rated.isNotEmpty()) {
        val successRate = rated.count { it.isHit } * 100 / rated.size
        val flops = rated.count { it == FilmCommercialOutcome.FLOP || it == FilmCommercialOutcome.DISASTER }
        val blockbusters = rated.count { it == FilmCommercialOutcome.BLOCKBUSTER || it == FilmCommercialOutcome.INDUSTRY_HIT }
        val hits = rated.count { it.isHit } - blockbusters
        val average = rated.count { it == FilmCommercialOutcome.AVERAGE }
        Text("${films.size} credits · $successRate% commercial hits", style = MaterialTheme.typography.titleSmall)
        val recent = rated.take(5)
        val reputation = when {
            recent.count { it.isHit } >= 3 -> "Recent box-office draw"
            films.take(5).count { it.reception == "Acclaimed" } >= 2 -> "Recent critics’ favorite"
            recent.size < 3 -> "Emerging career"
            else -> "Mixed recent results"
        }
        Text(reputation, style = MaterialTheme.typography.bodySmall)
        Text("$hits hits · $blockbusters blockbusters · $average average · $flops flops")
        films.filter { it.genre != null && it.verdict != null }.groupBy { it.genre }.forEach { (genre, entries) ->
            val genreSuccess = entries.count { it.verdict?.isHit == true } * 100 / entries.size
            Text("${genre?.name?.lowercase()?.replaceFirstChar { it.uppercase() }} · $genreSuccess% hits across ${entries.size} films",
                style = MaterialTheme.typography.bodySmall)
        }
    }
    var showAll by remember { mutableStateOf(false) }
    Text(if (showAll) "All film credits" else "Latest five films", style = MaterialTheme.typography.titleSmall)
    (if (showAll) films else films.take(5)).forEach { film ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(listOfNotNull(film.title, film.day?.let { empireCalendarYear(it).toString() }).joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall)
                Text(listOfNotNull(film.studio, film.genre?.name?.lowercase(), film.role).joinToString(" · "))
                Text(listOfNotNull(film.verdict?.label, film.reception, film.recognition).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall)
                val finances = listOfNotNull(film.budget?.let { "Budget ₹${it}L" }, film.gross?.let { "Box office ₹${it}L" })
                if (finances.isNotEmpty()) Text(finances.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (films.size > 5) TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Show latest five" else "Show all credits") }
}

@Composable
private fun ProfileBar(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(progress = { score.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxWidth().height(6.dp).semantics { contentDescription = label }, color = color)
    }
}

@Composable
private fun CelebrityInitials(profile: CelebrityProfile, size: Dp = 36.dp, gameDay: Int = 0) {
    val portrait = profile.portraitAt(gameDay)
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
