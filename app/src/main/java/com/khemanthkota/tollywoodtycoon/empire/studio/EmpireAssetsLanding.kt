package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import com.khemanthkota.tollywoodtycoon.content.LocalContentPack
import com.khemanthkota.tollywoodtycoon.content.rememberPackImage

@Composable
internal fun EmpireAssetsLanding(save: Save, selected: String, onSelect: (String) -> Unit, onCrafts: () -> Unit) {
    EmpirePanel(Modifier.fillMaxWidth(), accent = Color(0xFFFFD18A)) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp))) {
            Image(painterResource(R.drawable.film_city_campus), contentDescription = null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xED17101D), Color(0x3017101D)))))
            Column(Modifier.align(Alignment.CenterStart).padding(12.dp)) {
                Text("Studio assets", color = Color(0xFFFFDE99), style = MaterialTheme.typography.headlineSmall)
                Text("Equipment & facilities", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmpireMetric("Technology owned", "${save.owned.count { it.owner == "player" }}", EmpireLilac, Modifier.weight(1f))
            EmpireMetric("Open theaters", "${save.theaters.count { it.operating(save.gameDay) }}", EmpireMint, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Equipment", "Theaters", "Relationships").forEach { label ->
                FilterChip(selected = selected == label, onClick = { onSelect(label) },
                    label = { Text(label) }, modifier = Modifier.testTag("asset-section-$label"))
            }
        }
        OutlinedButton(onClick = onCrafts, modifier = Modifier.fillMaxWidth()) { Text("Craft facilities & staff") }
    }
}

/** Imported artwork can represent a specific asset. Built-in art is explicitly a category illustration. */
@Composable
internal fun EmpireAssetThumbnail(id: String, category: String) {
    val imported = rememberPackImage(LocalContentPack.current?.artwork?.get(id), 320)
    val fallback = when {
        category == "theater" -> R.drawable.empire_stage_premiere
        category.contains("edit", true) || category.contains("sound", true) || category.contains("color", true) -> R.drawable.empire_stage_editing
        category.contains("studio", true) || category.contains("stage", true) -> R.drawable.film_city_campus
        else -> R.drawable.empire_stage_shooting
    }
    Box(Modifier.size(width = 98.dp, height = 96.dp).clip(RoundedCornerShape(10.dp))) {
        if (imported != null) Image(imported, contentDescription = null,
            modifier = Modifier.matchParentSize(), contentScale = ContentScale.Fit)
        else {
            Image(painterResource(fallback), contentDescription = null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xD0181322)).padding(4.dp)) {
                Text("Illustration", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
