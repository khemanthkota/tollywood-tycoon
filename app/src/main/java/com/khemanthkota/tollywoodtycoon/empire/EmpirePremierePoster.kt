package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpirePremierePoster(film: FilmResult) {
    val genre = film.genre ?: Genre.DRAMA
    val seed = film.title.hashCode() xor film.actualReleaseDay
    val design = remember(genre, seed) {
        val focus = PosterFocus.entries[(seed and Int.MAX_VALUE) % PosterFocus.entries.size]
        EmpirePosterDesign.campaign(genre, seed).first { it.focus == focus }
    }
    val accent = when (genre) {
        Genre.ACTION -> Color(0xFFF36A34)
        Genre.COMEDY -> Color(0xFFFABA54)
        Genre.ROMANCE -> Color(0xFFE887AD)
        Genre.THRILLER -> Color(0xFF799CDD)
        Genre.DRAMA -> Color(0xFF6DAE9D)
    }
    val background = lerp(Color(0xFF100E19), accent, .20f + design.lighting * .08f)
    val silhouette = lerp(Color(0xFF100E19), accent, design.costume * .035f)
    val textStyle = if (design.typography % 2 == 0) FontFamily.Serif else FontFamily.SansSerif
    Box(
        Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(Modifier.matchParentSize()) {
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
        Text(
            film.title,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 20.dp),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = textStyle,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}
