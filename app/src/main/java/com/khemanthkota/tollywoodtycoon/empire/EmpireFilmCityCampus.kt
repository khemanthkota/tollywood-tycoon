package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R

/** Map zones route to actual craft resource categories rather than creating fictional owned buildings. */
internal enum class EmpireCampusBuilding(val label: String, val title: String, val x: Float, val y: Float, val crafts: Set<FilmCraft>) {
    SOUNDSTAGE("Soundstage", "Soundstage & set workshop", .25f, .20f, setOf(FilmCraft.ART_DIRECTION, FilmCraft.ACTING, FilmCraft.STUNTS, FilmCraft.CHOREOGRAPHY, FilmCraft.SET_CONSTRUCTION, FilmCraft.PROPS, FilmCraft.PRACTICAL_EFFECTS)),
    CAMERA("Camera", "Camera & lighting", .75f, .20f, setOf(FilmCraft.CINEMATOGRAPHY, FilmCraft.CAMERA_OPERATIONS, FilmCraft.LIGHTING)),
    SOUND("Sound", "Sound & music studio", .17f, .48f, setOf(FilmCraft.PRODUCTION_SOUND, FilmCraft.MUSIC, FilmCraft.SOUND_DESIGN, FilmCraft.DUBBING, FilmCraft.SINGING)),
    OFFICE("Office", "Director & production office", .50f, .48f, setOf(FilmCraft.WRITING, FilmCraft.DIRECTION, FilmCraft.CASTING, FilmCraft.PRODUCTION_MANAGEMENT, FilmCraft.LOCATION, FilmCraft.TRANSPORTATION)),
    COSTUME("Costume", "Costume & makeup", .83f, .48f, setOf(FilmCraft.COSTUME, FilmCraft.MAKEUP, FilmCraft.HAIR_STYLING)),
    EDITING("Editing", "Editing & VFX", .25f, .76f, setOf(FilmCraft.EDITING, FilmCraft.VISUAL_EFFECTS, FilmCraft.COLOR_GRADING)),
    RELEASE("Release", "Publicity & distribution", .75f, .76f, setOf(FilmCraft.PUBLICITY, FilmCraft.DISTRIBUTION));
}

@Composable
internal fun EmpireFilmCityCampus(title: String, subtitle: String, modifier: Modifier = Modifier,
    onBuilding: (EmpireCampusBuilding) -> Unit = {}) {
    val shape = RoundedCornerShape(16.dp)
    val gold = Color(0xFFFFCF68)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = gold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f), maxLines = 1)
            Text(subtitle, color = Color.White, style = MaterialTheme.typography.labelSmall)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.50f).clip(shape).border(2.dp, gold, shape)) {
            Image(painterResource(R.drawable.film_city_campus), contentDescription = null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                Color(0x1021133C), Color.Transparent, Color(0x4021133C)))))
            val chipWidth = minOf(98.dp, maxWidth * .27f)
            val chipHeight = 44.dp
            EmpireCampusBuilding.entries.forEach { building ->
                Box(Modifier.offset(x = (maxWidth * building.x - chipWidth / 2f).coerceIn(0.dp, (maxWidth - chipWidth).coerceAtLeast(0.dp)),
                        y = (maxHeight * building.y - chipHeight / 2f).coerceIn(0.dp, (maxHeight - chipHeight).coerceAtLeast(0.dp)))
                    .size(chipWidth, chipHeight).clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xEC713580), Color(0xF12F153F))))
                    .border(1.5.dp, gold, RoundedCornerShape(10.dp))
                    .clickable(onClick = { onBuilding(building) })
                    .testTag("campus-${building.name.lowercase()}"),
                    contentAlignment = Alignment.Center) {
                    Text(building.label, color = Color(0xFFFFF0BC), fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}
