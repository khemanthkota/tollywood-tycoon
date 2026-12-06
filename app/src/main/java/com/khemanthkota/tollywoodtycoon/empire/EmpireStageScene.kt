package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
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
    Box(Modifier.matchParentSize().background(Color(0xFF101522)))
    Image(
        painter = painterResource(artwork),
        contentDescription = null,
        modifier = Modifier.matchParentSize(),
        contentScale = ContentScale.Crop,
        alpha = opacity
    )
    Box(Modifier.matchParentSize().background(
        Brush.horizontalGradient(listOf(Color(0xE6101522), Color(0xAB101522)))
    ))
}
