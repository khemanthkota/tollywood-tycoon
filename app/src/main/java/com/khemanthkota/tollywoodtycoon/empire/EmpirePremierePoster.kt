package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpirePremierePoster(film: FilmResult, lead: Talent? = null, historical: Boolean = false) {
    val genre = film.genre ?: Genre.DRAMA
    val seed = film.title.hashCode() xor film.actualReleaseDay
    val photo = remember(lead, film.genre, historical) { lead?.matchingPremierePhoto(film.genre, historical) }
    val design = remember(genre, seed) {
        val focus = PosterFocus.entries[(seed and Int.MAX_VALUE) % PosterFocus.entries.size]
        EmpirePosterDesign.campaign(genre, seed).first { it.focus == focus }
    }
    val genreAccent = when (genre) {
        Genre.ACTION -> Color(0xFFF36A34)
        Genre.COMEDY -> Color(0xFFFABA54)
        Genre.ROMANCE -> Color(0xFFE887AD)
        Genre.THRILLER -> Color(0xFF799CDD)
        Genre.DRAMA -> Color(0xFF6DAE9D)
    }
    val identity = film.studioIdentity
    val accent = lerp(genreAccent, Color(identity.palette.accentArgb), .4f)
    val background = lerp(Color(0xFF100E19), accent, .20f + design.lighting * .08f)
    val silhouette = lerp(Color(0xFF100E19), accent, design.costume * .035f)
    val textStyle = if (design.typography % 2 == 0) FontFamily.Serif else FontFamily.SansSerif
    Box(
        Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (photo != null && lead != null) {
            Image(
                painterResource(photo.image),
                contentDescription = "${lead.displayName} in ${photo.album.label.lowercase()} publicity art",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter
            )
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.verticalGradient(listOf(
                    background.copy(alpha = .13f), Color.Transparent, Color(0xF5100E19)
                )))
            }
        } else Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.verticalGradient(listOf(background, Color(0xFF100E19))))
            val glow = Offset(size.width * (.22f + design.composition * .08f), size.height * .36f)
            drawCircle(Brush.radialGradient(listOf(accent, background.copy(alpha = 0f)), glow, size.height * .54f),
                radius = size.height * .54f, center = glow)
            val cast = when (design.focus) {
                PosterFocus.ACTOR -> listOf(.39f to .18f)
                PosterFocus.ACTRESS -> listOf(.62f to .18f)
                PosterFocus.ENSEMBLE -> listOf(.29f to .13f, .70f to .13f, .50f to .18f)
            }
            cast.forEach { (position, relativeScale) ->
                val x = size.width * position
                val scale = size.height * relativeScale
                drawCircle(silhouette, scale * .48f, Offset(x, size.height * .34f))
                drawOval(silhouette, Offset(x - scale, size.height * .43f), Size(scale * 2f, size.height * .55f))
            }
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF5100E19)), startY = size.height * .36f))
        }
        Row(
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                .clip(RoundedCornerShape(16.dp)).background(Color(0xED100E19))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StudioEmblemMark(identity, Modifier.size(20.dp))
            Text(identity.name, Modifier.weight(1f, fill = false), color = Color.White,
                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                film.title,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = textStyle,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (identity.tagline.isNotEmpty()) {
                Text(identity.tagline, color = Color.White, style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
