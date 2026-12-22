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

/** Built-in artwork illustrates a technology family, not a specific model. */
internal fun empireAssetCategoryIllustration(category: String): Int = when (category.lowercase()) {
    "camera" -> R.drawable.empire_asset_camera
    "lighting" -> R.drawable.empire_asset_lighting
    "sound" -> R.drawable.empire_asset_sound
    "studio" -> R.drawable.empire_asset_studio
    "sets" -> R.drawable.empire_asset_sets
    "vfx" -> R.drawable.empire_asset_vfx
    "virtual" -> R.drawable.empire_asset_virtual
    "motion" -> R.drawable.empire_asset_motion
    "stunt" -> R.drawable.empire_asset_stunt
    "costume" -> R.drawable.empire_asset_costume
    "transport" -> R.drawable.empire_asset_transport
    "post" -> R.drawable.empire_asset_post
    "music" -> R.drawable.empire_asset_music
    "special" -> R.drawable.empire_asset_special
    "distribution" -> R.drawable.empire_asset_distribution
    "theater" -> R.drawable.empire_asset_theater
    else -> R.drawable.empire_stage_shooting
}

/** Imported artwork can represent a specific asset. Built-in art is explicitly a category illustration. */
@Composable
internal fun EmpireAssetThumbnail(id: String, category: String) {
    val imported = rememberPackImage(LocalContentPack.current?.artwork?.get(id), 320)
    val fallback = empireAssetCategoryIllustration(category)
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
