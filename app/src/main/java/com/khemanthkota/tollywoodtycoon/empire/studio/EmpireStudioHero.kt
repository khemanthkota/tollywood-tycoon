package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R

/** The campus illustration is a cover image; actual owned facilities remain in the interactive map. */
@Composable
internal fun EmpireStudioHero(save: Save, onProduction: () -> Unit, onExplore: () -> Unit, mapVisible: Boolean) {
    val active = save.pending
    val hasProjects = active != null || save.slots.movies.isNotEmpty()
    EmpirePanel(Modifier.fillMaxWidth(), accent = Color(0xFFFFD18A)) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(14.dp)).testTag("studio-hero")) {
            Image(painterResource(R.drawable.film_city_campus), contentDescription = null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                listOf(Color(0xA81A1018), Color.Transparent, Color(0xE61A1018)))))
            Column(Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Text(save.studioIdentity.name, color = Color(0xFFFFDF9A),
                    style = MaterialTheme.typography.headlineSmall, maxLines = 2)
                Text("Film City", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.dp)) {
                Text(active?.plan?.title ?: if (hasProjects) "Parked productions" else "Your next movie starts here",
                    color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(if (active == null) "Studio campus illustration" else listOf("Planning", "Shooting", "Editing", "Premiere")[save.stage.coerceIn(0,3)],
                    color = Color(0xFFFFDF9A), style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmpireMetric("Studio cash", CineCredits.lakh(save.career.cash), Color(0xFFFFD18A), Modifier.weight(1f))
            EmpireMetric("Active film", if (active != null) "1" else "0", EmpireMint, Modifier.weight(1f))
            EmpireMetric("Credibility", "${save.career.credibility}", EmpireLilac, Modifier.weight(1f))
        }
        Button(onClick = onProduction, modifier = Modifier.fillMaxWidth().testTag("studio-plan-movie"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF177D42), contentColor = Color.White)) {
            EmpireCueIcon(EmpireCinematicCue.GREENLIGHT, EmpireCinematicCue.GREENLIGHT.color, Modifier.size(24.dp))
            Text(if (hasProjects) "Start / resume production" else "Plan new movie",
                modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.titleMedium)
        }
        OutlinedButton(onClick = onExplore, modifier = Modifier.fillMaxWidth().testTag("studio-campus-toggle")) {
            Text(if (mapVisible) "Hide interactive campus" else "Explore interactive campus")
        }
    }
}
