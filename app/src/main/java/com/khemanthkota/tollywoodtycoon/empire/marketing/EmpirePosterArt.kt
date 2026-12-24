package com.khemanthkota.tollywoodtycoon.empire

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PosterGold = Color(0xFFFFD27A)
private val PosterInk = Color(0xFF100E19)
// Most faces are near the top of a photo, so keep that part when cropping.
private val FaceCrop = BiasAlignment(0f, -.6f)

/** Edges as shares of the width or height. Zero keeps that edge sharp. */
private fun Modifier.fadeEdges(bottomFrom: Float, sides: Float = 0f, top: Float = 0f) =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(bottomFrom to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        if (top > 0f) drawRect(Brush.verticalGradient(0f to Color.Transparent, top to Color.Black), blendMode = BlendMode.DstIn)
        if (sides > 0f) drawRect(Brush.horizontalGradient(0f to Color.Transparent, sides to Color.Black, 1f - sides to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
    }

/** The player's own photo for this film, then the person's usual picture. */
@Composable
private fun rememberPosterPicture(profile: CelebrityProfile, film: FilmResult): ImageBitmap? {
    val resource = remember(profile, film.actualReleaseDay) { profile.portraitAt(film.actualReleaseDay.coerceAtLeast(0)) }
    val builtIn = resource?.let { ImageBitmap.imageResource(it) }
    return rememberPosterPhoto(profile, film) ?: rememberCustomPortrait(profile) ?: builtIn
}

/** The picture to show, and whether it is final. The plain photo is shown until the painted version is ready. */
@Composable
private fun rememberPainted(source: ImageBitmap?, painted: Boolean): Pair<ImageBitmap?, Boolean> {
    if (source == null || !painted) return source to true
    val result by produceState<Pair<ImageBitmap, ImageBitmap>?>(null, source) {
        value = source to withContext(Dispatchers.Default) {
            runCatching {
                val original = source.asAndroidBitmap()
                val scale = 480f / minOf(original.width, original.height)
                val width = (original.width * scale).toInt().coerceIn(1, 960)
                val height = (original.height * scale).toInt().coerceIn(1, 960)
                val sized = Bitmap.createScaledBitmap(original, width, height, true).copy(Bitmap.Config.ARGB_8888, false)
                val pixels = IntArray(width * height).also { sized.getPixels(it, 0, width, 0, 0, width, height) }
                Bitmap.createBitmap(PosterPaint.paint(pixels, width, height), width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
            }.getOrDefault(source)
        }
    }
    val done = result?.takeIf { it.first === source }
    return (done?.second ?: source) to (done != null)
}

@Composable
private fun Portrait(image: ImageBitmap?, modifier: Modifier) {
    if (image == null) Spacer(modifier)
    else Image(image, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop, alignment = FaceCrop)
}

/** A complete poster. Everything scales with its size, so a saved picture matches what the player sees. */
@Composable
internal fun EmpirePosterArt(film: FilmResult, style: PosterStyle, modifier: Modifier = Modifier, onReady: (Boolean) -> Unit = {}) {
    val leads = film.posterLeads
    val loaded = leads.map { rememberPainted(rememberPosterPicture(it, film), style == PosterStyle.PAINTED) }
    val pictures = loaded.map { it.first }
    val ready = loaded.all { it.second }
    LaunchedEffect(style, ready) { onReady(ready) }
    BoxWithConstraints(modifier.clipToBounds().background(PosterInk).testTag("poster-art-${style.name}")) {
        val wide = maxWidth
        val tall = maxHeight
        PosterScene(film, Modifier.matchParentSize())
        val main = if (style == PosterStyle.HEROINE && pictures.size > 1) 1 else 0
        when {
            pictures.isEmpty() -> Unit
            pictures.size == 1 -> Portrait(pictures[0], Modifier.fillMaxWidth().height(tall * .8f).fadeEdges(.7f, .08f))
            style == PosterStyle.HERO || style == PosterStyle.HEROINE -> {
                Portrait(pictures[main], Modifier.fillMaxWidth().height(tall * .8f).fadeEdges(.7f, .08f))
                Portrait(pictures[1 - main], Modifier.offset(wide * .57f, tall * .41f).size(wide * .43f, tall * .31f).fadeEdges(.7f, .22f, .2f))
            }
            style == PosterStyle.FACE_TO_FACE -> Box(Modifier.fillMaxWidth().height(tall * .78f).fadeEdges(.7f).drawWithContent {
                drawContent()
                drawLine(Color(0xFFFFE1A0), Offset(size.width * .62f, 0f), Offset(size.width * .38f, size.height), size.width * .01f)
            }) {
                Portrait(pictures[1], Modifier.align(Alignment.TopEnd).fillMaxHeight().width(wide * .62f).drawWithContent {
                    drawContent(); drawRect(Color(0x38286EFF))
                })
                Box(Modifier.matchParentSize().drawWithContent {
                    val left = Path().apply { moveTo(0f, 0f); lineTo(size.width * .62f, 0f); lineTo(size.width * .38f, size.height); lineTo(0f, size.height); close() }
                    clipPath(left) { this@drawWithContent.drawContent() }
                }) {
                    Portrait(pictures[0], Modifier.fillMaxHeight().width(wide * .62f).drawWithContent { drawContent(); drawRect(Color(0x2EFF7828)) })
                }
            }
            else -> pictures.forEachIndexed { index, picture ->
                Portrait(picture, Modifier.offset(x = if (index == 0) wide * -.04f else wide * .46f).size(wide * .58f, tall * .74f).fadeEdges(.62f, .14f))
            }
        }
        Box(Modifier.matchParentSize().background(film.lookGenre.posterTint().copy(alpha = .14f)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent, .5f to PosterInk.copy(alpha = .12f), .72f to PosterInk.copy(alpha = .84f), 1f to PosterInk)))
        if (style == PosterStyle.PAINTED) Box(Modifier.matchParentSize().padding(wide * .02f).border(wide * .01f, Color(0xFFD9A441)))
        PosterText(film, style, leads.map { it.name }, Modifier.align(Alignment.BottomCenter).padding(horizontal = wide * .06f).padding(bottom = wide * .06f), wide.value)
    }
}

@Composable
private fun PosterText(film: FilmResult, style: PosterStyle, names: List<String>, modifier: Modifier, wide: Float) {
    val density = LocalDensity.current
    // Sized from the poster, not from the phone's text setting, so nothing is cut off in the saved picture.
    fun share(part: Float): TextUnit = with(density) { (wide * part).dp.toSp() }
    val long = film.title.length
    val titleSize = share(if (long <= 12) .115f else if (long <= 22) .09f else .068f)
    val bold = style == PosterStyle.HERO || style == PosterStyle.HEROINE || style == PosterStyle.FACE_TO_FACE
    val lettering = when (style) {
        PosterStyle.HERO, PosterStyle.HEROINE -> TextStyle(color = PosterGold, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
        PosterStyle.FACE_TO_FACE -> TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        PosterStyle.PAINTED -> TextStyle(color = PosterGold, fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold)
        PosterStyle.SIDE_BY_SIDE -> TextStyle(color = Color.White, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
    }.copy(shadow = Shadow(Color.Black, Offset(0f, 3f), 8f), textAlign = TextAlign.Center, lineHeight = 1.1.em, fontSize = titleSize)
    fun plain(part: Float, color: Color, weight: FontWeight = FontWeight.Normal) =
        TextStyle(color = color, fontSize = share(part), fontWeight = weight, textAlign = TextAlign.Center, lineHeight = 1.25.em)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((wide * .012f).dp)) {
        if (names.isNotEmpty()) Text(names.joinToString("   ·   "), style = plain(.04f, Color.White, FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(if (bold) film.title.uppercase() else film.title, style = lettering, maxLines = 2, overflow = TextOverflow.Ellipsis)
        film.credits?.let { Text("Directed by ${it.director.displayName}", style = plain(.034f, Color(0xFFFFE5BE)), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("${film.studioIdentity.name} · ${if (film.actualReleaseDay >= 0) empireCalendarDate(film.actualReleaseDay) else "Coming soon"}",
            style = plain(.03f, Color(0xFFDDDDDD)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("A made-up movie from Cinema Tycoon Bid", style = plain(.022f, Color(0xFFA79FB0)), maxLines = 1)
    }
}
