package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.khemanthkota.tollywoodtycoon.R

internal enum class EmpireVisualTheme(val label: String) {
    CINEMATIC("Cinematic"), MIDNIGHT("Midnight blue"), GOLDEN("Golden studio")
}
internal val LocalEmpireVisualTheme = compositionLocalOf { EmpireVisualTheme.CINEMATIC }

@Composable
internal fun BoxScope.EmpireStageScene(stage: Int, reducedMotion: Boolean = false, hero: Boolean = false) {
    val artwork = when (stage) {
        0 -> R.drawable.empire_stage_planning
        1 -> R.drawable.empire_stage_shooting
        2 -> R.drawable.empire_stage_editing
        else -> R.drawable.empire_stage_premiere
    }
    var visible by remember(stage) { mutableStateOf(false) }
    LaunchedEffect(stage) { visible = true }
    val opacity by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 250),
        label = "Production stage artwork"
    )
    val lighting by animateColorAsState(
        targetValue = when (LocalEmpireVisualTheme.current) {
            EmpireVisualTheme.MIDNIGHT -> Color(0xFF14243E)
            EmpireVisualTheme.GOLDEN -> Color(0xFF50341F)
            EmpireVisualTheme.CINEMATIC -> when (stage) {
            0 -> Color(0xFF152B46)
            1 -> Color(0xFF29364A)
            2 -> Color(0xFF423044)
            else -> Color(0xFF59351D)
            }
        },
        animationSpec = tween(if (reducedMotion) 0 else 500),
        label = "Stage lighting"
    )
    Box(Modifier.matchParentSize().background(lighting))
    Image(
        painter = painterResource(artwork),
        contentDescription = null,
        modifier = Modifier.matchParentSize(),
        contentScale = ContentScale.Crop,
        alpha = opacity
    )
    Box(Modifier.matchParentSize().background(
        if (hero) Brush.verticalGradient(listOf(
            lighting.copy(alpha = .10f), lighting.copy(alpha = .15f), Color(0xE3101522)
        )) else Brush.horizontalGradient(listOf(lighting.copy(alpha = .94f), lighting.copy(alpha = .64f), Color(0xB3101522)))
    ))
}
