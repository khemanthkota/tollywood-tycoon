package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R

/** Approved Film City campus artwork. This is a visual overview, not a playable map. */
@Composable
internal fun EmpireFilmCityCampus(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    val gold = Color(0xFFFFCF68)
    Box(modifier.fillMaxWidth().aspectRatio(1.68f).clip(shape).border(2.dp, gold, shape)) {
        Image(painterResource(R.drawable.film_city_campus), contentDescription = null,
            modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            Color.Transparent, Color.Transparent, Color(0xDC21133C)))))
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = gold, fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.headlineSmall, maxLines = 2)
            Text(subtitle, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 2)
        }
    }
}
