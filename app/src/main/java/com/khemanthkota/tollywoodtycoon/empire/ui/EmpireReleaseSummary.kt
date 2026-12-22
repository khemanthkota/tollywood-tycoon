package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Only report elapsed opening periods; older saves might not contain a full daily history. */
internal fun FilmResult.openingPeriodGross(days: Int): Long? {
    require(days in 1..ExhibitionRun.DURATION)
    val run = exhibition ?: return null
    if (run.daysCollected < days) return null
    if (run.daysCollected == days) return gross.toLong()
    if (run.recordedDailyGross.size != run.daysCollected) return null
    return run.recordedDailyGross.take(days).sumOf { it.toLong() }
}

@Composable
internal fun EmpireReleaseSummary(film: FilmResult, reducedMotion: Boolean) {
    val run = film.exhibition
    val outcome = film.commercialOutcome
    val hit = outcome?.isHit == true
    val gold = Color(0xFFFFD18A)
    val scale = remember(film.title, film.actualReleaseDay) { Animatable(1f) }
    LaunchedEffect(outcome, reducedMotion) {
        if (hit && !reducedMotion) {
            scale.snapTo(.84f)
            scale.animateTo(1f, tween(450))
        } else scale.snapTo(1f)
    }

    if (outcome != null) {
        EmpirePanel(Modifier.fillMaxWidth().testTag("release-commercial-verdict"),
            accent = if (hit) gold else EmpireLilac) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(
                        if (hit) Color(0xFF62451F) else Color(0xFF30364C), Color(0xFF171B2C))))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hit) EmpireCueIcon(EmpireCinematicCue.AWARD, gold,
                    Modifier.size(42.dp).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    })
                Column(Modifier.weight(1f)) {
                    Text("Commercial verdict", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Text(outcome.label, color = if (hit) gold else Color.White,
                        style = MaterialTheme.typography.headlineSmall)
                    Text("Based on recognized revenue and costs", color = Color.White,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    if (run != null) {
        val opening = film.openingPeriodGross(1)
        val openingThreeDays = film.openingPeriodGross(3)
        val firstWeek = film.openingPeriodGross(7)
        val hasCollections = run.daysCollected > 0
        val reportedGross = if (run.complete) film.gross.toLong() else opening ?: film.gross.toLong()
        EmpirePanel(Modifier.fillMaxWidth().testTag("release-box-office"), accent = MaterialTheme.colorScheme.primary) {
            Text(when {
                run.complete -> "Final theatrical gross"
                !hasCollections || opening != null -> "Opening day box office"
                else -> "Collections to date"
            }, style = MaterialTheme.typography.labelMedium)
            Text(if (!hasCollections) "Awaiting collections" else CineCredits.lakh(reportedGross),
                style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            if (run.complete && opening != null) {
                Text("Opening day · ${CineCredits.lakh(opening)}", style = MaterialTheme.typography.bodySmall)
            }
            if (openingThreeDays != null && firstWeek != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpireMetric("First 3 days", CineCredits.lakh(openingThreeDays), EmpireLilac, Modifier.weight(1f))
                    EmpireMetric("First 7 days", CineCredits.lakh(firstWeek), EmpireMint, Modifier.weight(1f))
                }
            } else if (openingThreeDays != null) {
                EmpireMetric("First 3 days", CineCredits.lakh(openingThreeDays), EmpireLilac)
            } else if (firstWeek != null) {
                EmpireMetric("First 7 days", CineCredits.lakh(firstWeek), EmpireMint)
            }
            EmpireOpeningPerformanceChart(film)
            if (!run.complete) {
                if (run.daysCollected > 1 && opening != null) {
                    Text("Total to date · ${CineCredits.lakh(film.gross)}", style = MaterialTheme.typography.bodyMedium)
                }
                Text("Day ${run.daysCollected}/${ExhibitionRun.DURATION} · ${if (hasCollections) "Now showing" else "Premiere day"}",
                    style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(progress = { run.daysCollected.toFloat() / ExhibitionRun.DURATION },
                    modifier = Modifier.fillMaxWidth(), color = EmpireLilac)
                Text("Commercial verdict after the theatrical run.", style = MaterialTheme.typography.bodySmall)
            }
        }
    } else if (film.gross > 0) {
        EmpirePanel(Modifier.fillMaxWidth(), accent = MaterialTheme.colorScheme.primary) {
            Text("Box office", style = MaterialTheme.typography.labelMedium)
            Text(CineCredits.lakh(film.gross), style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary)
        }
    } else if (film.performance?.directStreaming == true) {
        Text("Streaming premiere · no theatrical collections", style = MaterialTheme.typography.bodyMedium)
    }
}
