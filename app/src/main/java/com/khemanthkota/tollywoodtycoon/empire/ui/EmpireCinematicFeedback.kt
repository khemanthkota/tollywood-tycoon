package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

internal enum class EmpireCinematicCue(val label: String, val color: Color) {
    GREENLIGHT("Production approved", Color(0xFF84F5B4)),
    CASTING("Cast selected", Color(0xFFD1DDFD)),
    RECORDING("Principal photography", Color(0xFFFFA5A0)),
    EDITING("Post-production", Color(0xFFC9B7F6)),
    PREMIERE("Premiere", Color(0xFFFAD188)),
    OTT("Streaming contract signed", Color(0xFF9EDBEA)),
    LOAN("Financing approved", Color(0xFF84F5B4)),
    AWARD("Studio milestone", Color(0xFFFAD188)),
    BLOCKBUSTER("Blockbuster", Color(0xFFFAD188)),
}

internal val careerMilestones = mapOf(
    1 to "First premiere", 5 to "Established producer", 10 to "Studio veteran",
    25 to "Film mogul", 50 to "Industry legend", 100 to "Cinema empire"
)

internal fun FilmResult.isBlockbuster(): Boolean =
    commercialOutcome == FilmCommercialOutcome.BLOCKBUSTER || commercialOutcome == FilmCommercialOutcome.INDUSTRY_HIT

internal class EmpireCueEvent(val cue: EmpireCinematicCue)

@Composable
internal fun EmpireGreenlightAction(enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val cue = EmpireCinematicCue.GREENLIGHT
    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF175A43), contentColor = Color(0xFFF0FFF5)),
            modifier = Modifier.border(if (focused) 3.dp else 1.dp,
                cue.color.copy(alpha = if (focused) 1f else if (enabled) .6f else .18f), RoundedCornerShape(16.dp)),
        ) {
            EmpireCueIcon(cue, if (enabled) cue.color else Color(0xFF899993), Modifier.size(23.dp))
            Text("Start Production", Modifier.padding(start = 8.dp))
        }
        EmpireHelpIcon("Greenlight", "Approve the production and start the clock at 1×. Crew charges settle at premiere.")
    }
}

@Composable
internal fun BoxScope.EmpireCinematicFeedback(event: EmpireCueEvent?, reducedMotion: Boolean, onFinished: (EmpireCueEvent) -> Unit) {
    if (event == null) return
    val progress = remember(event) { Animatable(0f) }
    LaunchedEffect(event, reducedMotion) {
        if (!reducedMotion) progress.animateTo(1f, tween(340))
        delay(950)
        onFinished(event)
    }
    val cue = event.cue
    val shape = RoundedCornerShape(18.dp)
    // A visual layer with no pointer-input modifier leaves the controls underneath interactive.
    Box(
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 78.dp, start = 16.dp, end = 16.dp)
            .background(Color(0xFF15251F), shape)
            .border(1.dp, cue.color.copy(alpha = .65f), shape)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shine = if (reducedMotion) 0f else 1f - progress.value
            val hinge = if (cue == EmpireCinematicCue.GREENLIGHT) -30f * shine else 0f
            EmpireCueIcon(cue, cue.color, Modifier.size(37.dp).graphicsLayer {
                scaleX = 1f + shine * .12f
                scaleY = scaleX
            }, hinge = hinge, shine = shine)
            Text(cue.label, color = cue.color, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun EmpireCueIcon(cue: EmpireCinematicCue, ink: Color, modifier: Modifier, hinge: Float = 0f, shine: Float = 0f) {
    Canvas(modifier) {
        scale(size.width / 100, size.height / 100, pivot = Offset.Zero) {
            if (shine > 0f) {
                drawCircle(Brush.radialGradient(listOf(ink.copy(alpha = .24f * shine), Color.Transparent),
                    center = Offset(50f, 50f), radius = 49f), 49f, Offset(50f, 50f))
            }
            when (cue) {
                EmpireCinematicCue.GREENLIGHT -> {
                    plate(ink, 18f, 45f, 64f, 39f)
                    drawLine(ink, Offset(28f, 63f), Offset(71f, 63f), 4f)
                    rotate(hinge, Offset(18f, 42f)) {
                        drawRoundRect(ink, Offset(18f, 28f), Size(64f, 14f), CornerRadius(3f))
                        for (x in listOf(30f, 49f, 68f)) {
                            drawLine(Color(0xFF1D4735), Offset(x - 4, 41f), Offset(x + 4, 29f), 4f)
                        }
                    }
                }
                EmpireCinematicCue.CASTING, EmpireCinematicCue.RECORDING -> {
                    plate(ink, 16f, 31f, 57f, 44f)
                    drawCircle(ink, 12f, Offset(44f, 53f), style = Stroke(4f))
                    if (cue == EmpireCinematicCue.CASTING) {
                        drawLine(ink, Offset(48f, 17f), Offset(58f, 17f), 4f)
                        drawLine(ink, Offset(53f, 12f), Offset(53f, 22f), 4f)
                    } else drawCircle(ink, 7f, Offset(83f, 33f))
                }
                EmpireCinematicCue.EDITING -> {
                    drawCircle(ink, 31f, Offset(48f, 46f), style = Stroke(5f))
                    listOf(Offset(48f, 28f), Offset(65f, 51f), Offset(38f, 61f)).forEach {
                        drawCircle(ink, 6f, it)
                    }
                    drawLine(ink, Offset(48f, 78f), Offset(83f, 78f), 4f)
                }
                EmpireCinematicCue.PREMIERE -> {
                    drawPath(outline(39f to 56f, 61f to 56f, 79f to 86f, 21f to 86f), Color(0xFFDD6E78))
                    drawPath(outline(22f to 36f, 39f to 24f, 59f to 5f), ink, style = Stroke(4f))
                    drawPath(outline(78f to 36f, 61f to 24f, 41f to 5f), ink, style = Stroke(4f))
                }
                EmpireCinematicCue.OTT -> {
                    plate(ink, 22f, 18f, 57f, 65f)
                    drawLine(ink, Offset(32f, 33f), Offset(67f, 33f), 4f)
                    drawLine(ink, Offset(32f, 44f), Offset(59f, 44f), 4f)
                    drawCircle(ink, 14f, Offset(59f, 64f), style = Stroke(3f))
                    drawPath(Path().apply { moveTo(52f, 64f); lineTo(57f, 69f); lineTo(66f, 59f) }, ink, style = Stroke(4f))
                }
                EmpireCinematicCue.LOAN -> {
                    drawPath(outline(18f to 37f, 50f to 18f, 82f to 37f), ink)
                    for (x in listOf(30f, 50f, 70f)) drawLine(ink, Offset(x, 45f), Offset(x, 68f), 5f)
                    drawLine(ink, Offset(18f, 77f), Offset(82f, 77f), 6f)
                }
                EmpireCinematicCue.AWARD -> {
                    drawPath(outline(27f to 22f, 73f to 22f, 67f to 44f, 50f to 62f, 33f to 44f), ink)
                    drawLine(ink, Offset(50f, 52f), Offset(50f, 77f), 6f)
                    drawLine(ink, Offset(32f, 79f), Offset(68f, 79f), 6f)
                }
                EmpireCinematicCue.BLOCKBUSTER -> {
                    drawPath(outline(50f to 12f, 61f to 38f, 89f to 40f, 67f to 58f, 74f to 86f,
                        50f to 71f, 26f to 86f, 33f to 58f, 11f to 40f, 39f to 38f), ink)
                }
            }
        }
    }
}

private fun DrawScope.plate(ink: Color, left: Float, top: Float, width: Float, height: Float) {
    drawRoundRect(ink, Offset(left, top), Size(width, height), CornerRadius(6f), style = Stroke(4f))
}

private fun outline(vararg points: Pair<Float, Float>) = Path().apply {
    moveTo(points.first().first, points.first().second)
    points.drop(1).forEach { (x, y) -> lineTo(x, y) }
    close()
}
