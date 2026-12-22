package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R

/** Setting artwork, not a produced movie or an image of the future cast. */
@Composable
internal fun EmpireStoryThumbnail(script: StoryScript) {
    val backdrop = remember(script) { posterBackdrop(null, script.premise, script.genre) }
    val artwork = when (backdrop) {
        EmpirePosterBackdrop.CITY -> R.drawable.empire_poster_city
        EmpirePosterBackdrop.MARKET -> R.drawable.empire_poster_market
        EmpirePosterBackdrop.ORBIT -> R.drawable.empire_poster_orbit
        EmpirePosterBackdrop.PERIOD -> R.drawable.empire_poster_period
        EmpirePosterBackdrop.COUNTRYSIDE -> null
    }
    Box(Modifier.width(84.dp).height(112.dp).clip(RoundedCornerShape(8.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF60788A), Color(0xFF28493E))))) {
        artwork?.let { Image(painterResource(it), contentDescription = null,
            modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE0101320)))))
        Text(performanceLabel(script.genre.name), modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
            color = Color(0xFFFFE3A7), style = MaterialTheme.typography.labelSmall, maxLines = 2)
    }
}
