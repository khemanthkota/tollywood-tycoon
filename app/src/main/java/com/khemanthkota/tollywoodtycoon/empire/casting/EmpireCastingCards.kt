package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.runtime.mutableStateOf
import com.khemanthkota.tollywoodtycoon.content.LocalContentPack
import com.khemanthkota.tollywoodtycoon.content.rememberPackImage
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
    gameDay: Int = 0,
    quoteFor: (T) -> Int? = { null },
    onProfile: (CelebrityProfile) -> Unit
) {
    var affordableFirst by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !affordableFirst, onClick = { affordableFirst = false }, label = { Text("Roster order") })
        FilterChip(selected = affordableFirst, onClick = { affordableFirst = true }, label = { Text("Lowest fee first") })
    }
    val orderedRoster = if (affordableFirst) roster.sortedBy { quoteFor(it) ?: profileFor(it).fee } else roster
    Text("${orderedRoster.size} profiles · Swipe left or right", style = MaterialTheme.typography.labelMedium)
    LazyRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(orderedRoster, key = { it.name }) { person ->
            val profile = profileFor(person)
            val selected = person == selection
            val assigned = booking(person)
            Card(
                modifier = Modifier.width(246.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 6.dp else 3.dp),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color(0xFFFFCD69) else Color(0xFF78627C)),
                colors = CardDefaults.cardColors(containerColor = if (selected) {
                    Color(0xFF184D40)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                })
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CelebrityCastingPortrait(profile, gameDay)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(profile.name, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            Text("${CineCredits.lakh(quoteFor(person) ?: profile.fee)}", color = Color(0xFFFFD88A), style = MaterialTheme.typography.titleSmall)
                            Text(if (selected) "✓ Selected" else if (assigned != null) "Booked" else "Available", color = if (assigned != null && !selected) Color(0xFFFFB5A4) else Color(0xFFA3E8BC), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    CelebrityStrengthSummary(profile)
                    assigned?.let {
                        Text("Assigned to ${it.production.plan.title}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                    Row {
                        Button(
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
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
    availability: String = "Availability unknown",
    gameDay: Int = 0,
    difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD,
    careerStage: TalentCareerStage? = null,
    roleFees: List<String> = emptyList(),
    onDismiss: () -> Unit
) {
    var section by remember(profile) { mutableStateOf("About") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CelebrityInitials(profile, 64.dp, gameDay)
                Text(profile.name, Modifier.testTag("celebrity-profile-name"))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val pages = listOf("About", "Skills", "Filmography")
                    pages.forEach { label ->
                        FilterChip(selected = section == label, onClick = { section = label }, label = { Text(label) },
                            modifier = Modifier.testTag("celebrity-profile-tab-$label"))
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
                        else -> {
                            Text("${profile.role} · Age ${profile.ageAt(gameDay)}", style = MaterialTheme.typography.titleSmall)
                            careerStage?.let { Text("Career stage · ${it.label}", style = MaterialTheme.typography.labelLarge) }
                            Text(availability, style = MaterialTheme.typography.bodyMedium)
                            Text(profile.importedPresentation()?.biography ?: profile.biography)
                            firstPublicCreditYear(filmography)?.let { Text("Public film career since $it") }
                            Text("Public feature credits · ${filmography.size} · With your studio · $studioFilms")
                            Text(careerReputation(filmography), style = MaterialTheme.typography.bodySmall)
                            val specialties = profile.specialties.distinct()
                            specialties.getOrNull(0)?.let { Text("Primary strength · ${performanceLabel(it.name)}") }
                            specialties.getOrNull(1)?.let { Text("Secondary strength · ${performanceLabel(it.name)}") }
                            difficulty.planningRating(profile.skill)?.let { Text("Overall skill · $it") }
                            if (roleFees.isEmpty() && profile.director != null) Text("Booking fee ${CineCredits.lakh(profile.fee)}")
                            roleFees.forEach { Text(it) }
                            profile.appeal?.let { ProfileBar("Public popularity", it, EmpireMint) }
                            trust?.let { ProfileBar("Studio trust", it, EmpireMint) }
                            activeAgreement?.let { Text("Agreement: ${it.remainingFilms} films left · ${CineCredits.lakh(it.fee)} each") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.testTag("celebrity-profile-close")) { Text("Close") } }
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
        Text(careerReputation(films), style = MaterialTheme.typography.bodySmall)
        Text("$hits hits · $blockbusters blockbusters · $average average · $flops flops")
        films.filter { it.genre != null && it.verdict != null }.groupBy { it.genre }.forEach { (genre, entries) ->
            val genreSuccess = entries.count { it.verdict?.isHit == true } * 100 / entries.size
            Text("${genre?.name?.lowercase()?.replaceFirstChar { it.uppercase() }} · $genreSuccess% hits across ${entries.size} films",
                style = MaterialTheme.typography.bodySmall)
        }
    }
    val recognized = films.count { it.recognition != null }
    if (recognized > 0) Text("Public awards or recognition · $recognized film credits", style = MaterialTheme.typography.bodySmall)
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
                val finances = listOfNotNull(film.budget?.let { "Budget ${CineCredits.lakh(it)}" }, film.gross?.let { "Box office ${CineCredits.lakh(it)}" })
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
private fun CelebrityProfile.importedPresentation() = LocalContentPack.current?.profiles?.get(
    talent?.let { "talent:" + it.name } ?: director?.let { "director:" + it.name } ?: ""
)

@Composable
internal fun CelebrityInitials(profile: CelebrityProfile, size: Dp = 36.dp, gameDay: Int = 0) {
    val imported = rememberPackImage(profile.importedPresentation()?.portrait)
    val portrait = profile.portraitAt(gameDay)
    if (imported != null) {
        Surface(shape = CircleShape, modifier = Modifier.size(size)) {
            Image(imported, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        return
    }
    if (portrait != null) {
        Surface(shape = CircleShape, modifier = Modifier.size(size)) {
            Image(painterResource(portrait), contentDescription = null, contentScale = ContentScale.Crop)
        }
        return
    }
    val initials = profile.name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().toString() }
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Text(initials, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
internal fun CelebrityCastingPortrait(profile: CelebrityProfile, gameDay: Int = 0) {
    val imported = rememberPackImage(profile.importedPresentation()?.portrait)
    val portrait = profile.portraitAt(gameDay)
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, Color(0xFFD6AA63)), modifier = Modifier.width(78.dp).height(100.dp)) {
        if (imported != null) {
            Image(imported, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else if (portrait != null) {
            Image(painterResource(portrait), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(profile.name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().toString() },
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("No photo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
internal fun CelebrityStrengthSummary(profile: CelebrityProfile) {
    val strengths = profile.specialties.distinct().take(2).map { performanceLabel(it.name) }
    if (strengths.isNotEmpty()) {
        Text("Strengths: " + strengths.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2)
    }
}
