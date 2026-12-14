package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import com.khemanthkota.tollywoodtycoon.ui.theme.LocalCinemaDynamicLighting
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

@Composable
internal fun BoxScope.EmpireStageScene(stage: Int, reducedMotion: Boolean = false) {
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
    val dark = MaterialTheme.colorScheme.background
    val ambient = if (!LocalCinemaDynamicLighting.current) dark else when (stage) {
        0 -> Color(0xFF172C4C)
        1 -> Color(0xFF5E371F)
        2 -> Color(0xFF39294D)
        else -> Color(0xFF683B1C)
    }
    Box(Modifier.matchParentSize().background(dark))
    Image(
        painter = painterResource(artwork),
        contentDescription = null,
        modifier = Modifier.matchParentSize(),
        contentScale = ContentScale.Crop,
        alpha = opacity
    )
    Box(Modifier.matchParentSize().background(
        Brush.horizontalGradient(listOf(dark.copy(alpha = .92f), ambient.copy(alpha = .66f)))
    ))
}
