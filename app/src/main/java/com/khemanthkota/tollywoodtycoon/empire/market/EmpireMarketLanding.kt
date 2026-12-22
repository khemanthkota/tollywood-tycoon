package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

@Composable
internal fun EmpireMarketLanding(day: Int, onStories: () -> Unit) {
    val offerings = remember(day) { StoryMarketplace.slate(day).size }
    EmpirePanel(Modifier.fillMaxWidth(), accent = Color(0xFFFFD18A)) {
        Box(Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(12.dp))) {
            Image(painterResource(R.drawable.film_city_campus), contentDescription = null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xED17101D), Color(0x3017101D)))))
            Column(Modifier.align(Alignment.CenterStart).padding(12.dp)) {
                Text("Market", color = Color(0xFFFFDE99), style = MaterialTheme.typography.headlineSmall)
                Text("Story rights & release outlook", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text("$offerings stories for sale", style = MaterialTheme.typography.titleSmall)
                Text("Refreshes ${empireCalendarDate(StoryMarketplace.nextRotation(day))}", style = MaterialTheme.typography.labelSmall)
            }
            Button(onClick = onStories, modifier = Modifier.testTag("market-story-rights")) { Text("Story rights") }
        }
    }
}
