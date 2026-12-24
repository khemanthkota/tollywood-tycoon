package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R
import com.khemanthkota.tollywoodtycoon.content.LocalPlayerPhotos
import com.khemanthkota.tollywoodtycoon.content.rememberPlayerPhoto

/** [onLooks] and [onStyle] let the player pick album photos and a layout. Without a chosen layout the small card is shown. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmpirePremierePoster(film: FilmResult, onLooks: ((Map<Talent, PhotoLook>) -> Unit)? = null,
    onStyle: ((PosterStyle?) -> Unit)? = null) {
    val credits = film.credits
    val leads = remember(credits) { film.posterLeads }
    val own = leads.map { rememberPosterPhoto(it, film) }
    val featured = own.any { it != null }
    var full by remember(film.title, film.actualReleaseDay) { mutableStateOf(false) }
    var choosing by remember(film.title, film.actualReleaseDay) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val chosen = film.posterStyle
    if (chosen != null && leads.isNotEmpty()) EmpirePosterArt(film, chosen, Modifier.fillMaxWidth().aspectRatio(.8f).clip(RoundedCornerShape(12.dp)))
    else Box(
        Modifier.fillMaxWidth().heightIn(min = if (featured) 340.dp else if (leads.isEmpty()) 170.dp else 220.dp).clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        PosterScene(film, Modifier.matchParentSize())
        if (featured) {
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(262.dp)) {
                leads.forEachIndexed { index, profile -> PosterFeature(profile, own[index], film.actualReleaseDay, Modifier.weight(1f), index) }
            }
            Box(Modifier.matchParentSize().background(film.lookGenre.posterTint().copy(alpha = .16f)))
        }
        Box(Modifier.matchParentSize().background(
            if (featured) Brush.verticalGradient(0f to Color.Transparent, .5f to Color(0x22100E19), .74f to Color(0xD9100E19), 1f to Color(0xFF100E19))
            else Brush.verticalGradient(listOf(Color(0x55100E19), Color(0xB5100E19), Color(0xFF100E19)))
        ))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (featured) {
                Spacer(Modifier.height(196.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    leads.forEach { profile ->
                        Text(profile.name, Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else if (leads.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leads.forEachIndexed { index, profile ->
                        PosterLead(profile, film.actualReleaseDay,
                            Modifier.weight(1f, fill = false).widthIn(max = 112.dp),
                            index)
                    }
                }
            }
            Text(film.studioIdentity.name, color = Color(0xFFFFE5BE),
                style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(film.title, color = Color.White, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            credits?.let {
                Text("Directed by ${it.director.displayName}", color = Color(0xFFFFE5BE),
                    style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            film.posterStory?.takeIf { it.title != film.title }?.let { story ->
                Text("Based on ${story.title}", color = Color.White, style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (leads.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = { full = true }, modifier = Modifier.testTag("poster-full")) { Text("Styles · Save · Share") }
        if (onLooks != null && LocalPlayerPhotos.current != null) {
            TextButton(onClick = { choosing = true }, modifier = Modifier.testTag("poster-choose-photos")) { Text("Choose poster photos") }
            if (choosing) PosterPhotoDialog(film, onLooks) { choosing = false }
        }
    }
    if (full) EmpireFullPosterDialog(film, onStyle) { full = false }
    }
}

/** The place the story happens in. */
@Composable
internal fun PosterScene(film: FilmResult, modifier: Modifier) {
    val backdrop = remember(film.posterGenre, film.posterStory, film.posterPremise, film.genre) { film.posterBackdrop() }
    val artwork = when (backdrop) {
        EmpirePosterBackdrop.CITY -> R.drawable.empire_poster_city
        EmpirePosterBackdrop.MARKET -> R.drawable.empire_poster_market
        EmpirePosterBackdrop.COUNTRYSIDE -> null
        EmpirePosterBackdrop.ORBIT -> R.drawable.empire_poster_orbit
        EmpirePosterBackdrop.PERIOD -> R.drawable.empire_poster_period
    }
    if (artwork == null) {
        Canvas(modifier) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF596D8B), Color(0xFFE8AA80), Color(0xFF496B7B))))
            val hills = Path().apply {
                moveTo(0f, size.height * .70f)
                lineTo(size.width * .24f, size.height * .36f)
                lineTo(size.width * .52f, size.height * .62f)
                lineTo(size.width * .73f, size.height * .37f)
                lineTo(size.width, size.height * .54f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(hills, Color(0xFF253C48))
        }
    } else {
        Image(painterResource(artwork), contentDescription = null,
            modifier = modifier, contentScale = ContentScale.Crop)
    }
}

internal fun StoryGenre?.posterTint(): Color = when (suitableLooks().firstOrNull()) {
    PhotoLook.ACTION -> Color(0xFFFF6A1F)
    PhotoLook.TRADITIONAL -> Color(0xFFFFB53D)
    PhotoLook.ROMANTIC -> Color(0xFFFF5D8F)
    PhotoLook.FUN -> Color(0xFFFFE14D)
    PhotoLook.INTENSE -> Color(0xFF2F6BFF)
    PhotoLook.PERIOD -> Color(0xFFB57A3A)
    PhotoLook.FANTASY -> Color(0xFF8A5BFF)
    else -> Color.Transparent
}

internal val FilmResult.posterLeads: List<CelebrityProfile>
    get() = listOfNotNull(credits?.leadActor, credits?.leadActress).distinct().map { it.profile() }

/** The album photo this film uses for a lead. Null means the lead has no suitable photo of the player's own. */
@Composable
internal fun rememberPosterPhoto(profile: CelebrityProfile, film: FilmResult): ImageBitmap? {
    val id = profile.presentationId()
    val look = posterLook(film.posterLooks[profile.talent], film.lookGenre, LocalPlayerPhotos.current?.album(id).orEmpty())
    return rememberPlayerPhoto(id, look ?: PhotoLook.EVERYDAY)
}

/** A large portrait whose edges fade into the scene behind it. */
@Composable
private fun PosterFeature(profile: CelebrityProfile, own: ImageBitmap?, releaseDay: Int, modifier: Modifier, index: Int) {
    val custom = own ?: rememberCustomPortrait(profile)
    val artwork = remember(profile, releaseDay) { profile.portraitAt(releaseDay) }
    val frame = modifier.fillMaxHeight().testTag("poster-lead-portrait-$index")
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(Brush.verticalGradient(.62f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            drawRect(Brush.horizontalGradient(0f to Color.Transparent, .14f to Color.Black, .86f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
    // Most faces are near the top of a photo, so keep that part when cropping.
    val crop = BiasAlignment(0f, -.6f)
    if (custom != null) Image(custom, contentDescription = null, modifier = frame, contentScale = ContentScale.Crop, alignment = crop)
    else if (artwork != null) Image(painterResource(artwork), contentDescription = null, modifier = frame, contentScale = ContentScale.Crop, alignment = crop)
    else Spacer(modifier)
}

@Composable
private fun PosterPhotoDialog(film: FilmResult, onLooks: (Map<Talent, PhotoLook>) -> Unit, onDismiss: () -> Unit) {
    val leads = listOfNotNull(film.credits?.leadActor, film.credits?.leadActress).distinct()
    var album by remember { mutableStateOf<Talent?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Poster photos") }, confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Automatic picks the best look for the story, such as Traditional for a family drama or Action for an adventure.")
            leads.forEach { talent ->
                val profile = talent.profile()
                val owned = LocalPlayerPhotos.current?.album(profile.presentationId()).orEmpty()
                val choice = film.posterLooks[talent]?.takeIf { it in owned }
                HorizontalDivider()
                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                if (owned.isEmpty()) Text("No photos yet. The original picture is used.", style = MaterialTheme.typography.bodySmall)
                else Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = choice == null, onClick = { onLooks(film.posterLooks - talent) },
                        label = { Text("Automatic") }, modifier = Modifier.testTag("poster-look-${talent.name}-AUTO"))
                    PhotoLook.entries.filter { it in owned }.forEach { look ->
                        FilterChip(selected = choice == look, onClick = { onLooks(film.posterLooks + (talent to look)) },
                            label = { Text(look.label) }, modifier = Modifier.testTag("poster-look-${talent.name}-${look.name}"))
                    }
                }
                TextButton(onClick = { album = if (album == talent) null else talent }) { Text(if (album == talent) "Close album" else "Open album") }
                if (album == talent) EmpirePlayerPhotoControls(profile)
            }
        }
    })
}

/** What the poster of a film in planning would look like. */
internal fun posterDraft(plan: FilmPlan, studio: StudioIdentity, script: StoryScript?, premise: String?): FilmResult =
    FilmResult(plan.title.ifBlank { "Your movie" }, 0, 0, 0, 0, 0, 0, genre = plan.genre, studioIdentity = studio,
        credits = FilmCredits(plan.leadActor, plan.leadActress, plan.director),
        posterGenre = plan.hybrid?.genres?.firstOrNull { it == StoryGenre.SCI_FI || it == StoryGenre.HISTORICAL },
        posterStory = script, posterPremise = premise, storyGenre = plan.hybrid?.primary, posterLooks = plan.posterLooks, posterStyle = plan.posterStyle)

@Composable
private fun PosterLead(profile: CelebrityProfile, releaseDay: Int, modifier: Modifier, index: Int) {
    val artwork = remember(profile, releaseDay) { profile.portraitAt(releaseDay) }
    val custom = rememberCustomPortrait(profile)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val frame = Modifier.widthIn(max = 86.dp).fillMaxWidth().height(88.dp)
            .clip(RoundedCornerShape(8.dp)).testTag("poster-lead-portrait-$index")
        if (custom != null) Image(custom, contentDescription = null, modifier = frame, contentScale = ContentScale.Crop)
        else artwork?.let { resource ->
            Image(painterResource(resource), contentDescription = null, modifier = frame, contentScale = ContentScale.Crop)
        }
        Text(profile.name, color = Color.White, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
