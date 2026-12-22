package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R

@Composable
internal fun EmpireCareerBanner() {
    Box(Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(12.dp))) {
        Image(painterResource(R.drawable.empire_stage_premiere), contentDescription = null,
            modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xED17101D), Color(0x3517101D)))))
        Column(Modifier.align(Alignment.CenterStart).padding(12.dp)) {
            Text("Career", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif, color = Color(0xFFFFD18A))
            Text("Movie results & reputation", color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Each archive tile opens the existing performance report for that exact history entry. */
@Composable
internal fun EmpireFilmArchive(history: List<FilmResult>, onOpen: (Int) -> Unit) {
    if (history.isEmpty()) return
    val recent = remember(history) { orderedMovieIndices(history, null, MovieLibraryOrder.RECENT).take(8) }
    Text("Film archive (${history.size})", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        recent.forEach { index ->
            val film = history[index]
            val artwork = when (film.posterBackdrop()) {
                EmpirePosterBackdrop.CITY -> R.drawable.empire_poster_city
                EmpirePosterBackdrop.MARKET -> R.drawable.empire_poster_market
                EmpirePosterBackdrop.ORBIT -> R.drawable.empire_poster_orbit
                EmpirePosterBackdrop.PERIOD -> R.drawable.empire_poster_period
                EmpirePosterBackdrop.COUNTRYSIDE -> null
            }
            Box(Modifier.width(100.dp).height(140.dp).clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF60788A), Color(0xFF28493E))))
                .testTag("career-archive-$index")
                .clickable(role = Role.Button, onClickLabel = "Open film performance") { onOpen(index) }) {
                artwork?.let { Image(painterResource(it), contentDescription = null,
                    modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop) }
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE120F19)))))
                Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                    Text(film.title, color = Color.White, fontFamily = FontFamily.Serif,
                        style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(if (film.exhibition?.complete == false) "Now showing" else film.commercialOutcome?.label ?: "Released",
                        color = Color(0xFFFFD18A), style = MaterialTheme.typography.labelSmall, maxLines = 2)
                }
            }
        }
    }
    if (history.size > recent.size) Text("Browse all films using the library filters below.", style = MaterialTheme.typography.bodySmall)
}

/** Only chart actual recorded settlements. Legacy partial histories cannot establish a day-1 series. */
internal fun FilmResult.openingWeekCollections(): List<Long> {
    val run = exhibition ?: return emptyList()
    val daily = run.recordedDailyGross
    if (run.daysCollected == 0 || daily.size != run.daysCollected ||
        daily.any { it < 0 } || daily.sumOf { it.toLong() } != gross.toLong()) return emptyList()
    return daily.take(7).runningFold(0L) { total, amount -> total + amount }
}

@Composable
internal fun EmpireOpeningPerformanceChart(film: FilmResult) {
    val points = remember(film.exhibition, film.gross) { film.openingWeekCollections() }
    if (points.size < 2) return
    val finalDay = points.lastIndex
    val maxValue = points.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .35f)
    val lineColor = EmpireMint
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Opening performance", style = MaterialTheme.typography.titleSmall)
        Text("Cumulative theatrical gross · through day $finalDay", style = MaterialTheme.typography.labelSmall)
        Text(CineCredits.lakh(points.last()), color = lineColor, style = MaterialTheme.typography.titleMedium)
        Canvas(Modifier.fillMaxWidth().height(88.dp).testTag("opening-collections-chart").semantics {
            contentDescription = points.drop(1).mapIndexed { index, amount ->
                "Day ${index + 1}: ${CineCredits.lakh(amount)}"
            }.joinToString("; ")
        }) {
            val pad = 4.dp.toPx()
            val width = (size.width - pad * 2).coerceAtLeast(1f)
            val height = (size.height - pad * 2).coerceAtLeast(1f)
            val bottom = size.height - pad
            drawLine(axisColor, Offset(pad, bottom), Offset(size.width - pad, bottom), strokeWidth = 1.dp.toPx())
            drawLine(axisColor, Offset(pad, pad), Offset(pad, bottom), strokeWidth = 1.dp.toPx())
            // Keep the full seven-day time scale, even when fewer days have settled.
            val positions = points.mapIndexed { day, total ->
                Offset(pad + width * day / 7f, bottom - height * (total.toDouble() / maxValue).toFloat())
            }
            positions.zipWithNext { a, b -> drawLine(lineColor, a, b, strokeWidth = 2.dp.toPx()) }
            positions.drop(1).forEach { point -> drawCircle(lineColor, radius = 3.dp.toPx(), center = point) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Day 0 · 0", style = MaterialTheme.typography.labelSmall)
            Text("Day 7", style = MaterialTheme.typography.labelSmall)
        }
    }
}
