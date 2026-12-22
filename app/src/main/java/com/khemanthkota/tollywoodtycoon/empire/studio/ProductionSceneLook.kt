package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Low-cost lighting and motion presets for the existing rotatable production sets. */
internal data class ProductionSceneLook(val label: String, val skyTop: Color, val skyBottom: Color, val lighting: CampusLighting)

internal fun productionSceneLook(stage: Int, genre: Genre): ProductionSceneLook = when (stage) {
    0 -> ProductionSceneLook("Planning office", Color(0xFF243A51), Color(0xFF64817C), CampusLighting.DAY)
    1 -> when (genre) {
        Genre.ACTION -> ProductionSceneLook("Urban backlot", Color(0xFF354355), Color(0xFFAF815C), CampusLighting.GOLDEN)
        Genre.ROMANCE -> ProductionSceneLook("Garden set", Color(0xFF315563), Color(0xFF81A18B), CampusLighting.DAY)
        Genre.THRILLER -> ProductionSceneLook("Thriller soundstage", Color(0xFF152239), Color(0xFF4E6479), CampusLighting.NIGHT)
        Genre.COMEDY -> ProductionSceneLook("Comedy interior", Color(0xFF3C5062), Color(0xFF9BA88B), CampusLighting.DAY)
        Genre.DRAMA -> ProductionSceneLook("Drama interior", Color(0xFF334358), Color(0xFF9B8573), CampusLighting.GOLDEN)
    }
    2 -> ProductionSceneLook("Editing suite", Color(0xFF171E35), Color(0xFF395366), CampusLighting.NIGHT)
    else -> ProductionSceneLook("Premiere venue", Color(0xFF34253F), Color(0xFF9D6551), CampusLighting.GOLDEN)
}

internal fun productionPreviewPhase(raw: Float, steps: Int, reducedMotion: Boolean): Float {
    require(steps > 0)
    if (reducedMotion) return 0f
    return (raw.coerceIn(0f,1f)*steps).toInt().toFloat()/steps
}

internal fun productionPreviewCameraPan(phase: Float): Float =
    .12f * sin(phase.coerceIn(0f,1f)*2f*PI.toFloat())

internal fun productionPreviewPlayhead(phase: Float): Float =
    1f - abs(phase.coerceIn(0f,1f)*2f-1f)
