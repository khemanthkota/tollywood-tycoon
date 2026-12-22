package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Read-only estimates from the same brief and locked plan used by the production engine. */
@Composable
internal fun OriginalStoryOverview(
    brief: OriginalStoryBrief,
    baseCost: Int? = null,
    crewBooked: Int? = null,
    locked: Boolean = false,
    prepAdjustment: Int = 0,
) {
    var details by remember { mutableStateOf(false) }
    val colors = listOf(EmpireLilac, EmpireMint, EmpireCoral)
    val stages = listOf("Prep", "Shoot", "Post")
    val plannedDays = listOf((brief.days[0] + prepAdjustment).coerceAtLeast(1), brief.days[1], brief.days[2])
    val total = plannedDays.sum()
    EmpirePanel(Modifier.fillMaxWidth().testTag("original-story-overview"), accent = EmpireMint) {
        Text("${brief.scope.label} production · ${if (locked) "locked estimate" else "estimate"}",
            style = MaterialTheme.typography.titleMedium)
        // The lengths are proportional to planned days, not completion or progress.
        Text("$total planned days", style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.testTag("original-story-total-days"))
        Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
            .testTag("original-story-timeline"), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            plannedDays.forEachIndexed { index, days ->
                Box(Modifier.weight(days.toFloat()).fillMaxHeight().background(colors[index]))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            plannedDays.forEachIndexed { index, days ->
                EmpireMetric(stages[index], "${days}d", colors[index], Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EmpireMetric("Locations", brief.locations.toString(), EmpireMint, Modifier.weight(1f))
            EmpireMetric("Crew members", brief.work[7].toString(), EmpireLilac, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EmpireMetric("Supporting roles", brief.roles.size.toString(), EmpireLilac, Modifier.weight(1f))
            EmpireMetric("Background cast", brief.background.toString(), EmpireMint, Modifier.weight(1f))
        }
        if (baseCost != null) {
            Text("Base estimate · ${CineCredits.lakh(baseCost)}", style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("original-story-base-cost"))
            Text("Cast, director, ensemble and operations. Crew quotes and later expenses are separate.",
                style = MaterialTheme.typography.bodySmall)
            if (crewBooked != null) Text("Crew booked · ${CineCredits.lakh(crewBooked)}",
                style = MaterialTheme.typography.bodySmall)
            Text("Story rights · 0 CC", style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = { details = !details },
            modifier = Modifier.fillMaxWidth().testTag("original-story-details-toggle")) {
            Text(if (details) "Hide requirements" else "View detailed requirements")
        }
        if (details) Column(Modifier.fillMaxWidth().testTag("original-story-details"),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireMetric("Sets", brief.work[0].toString(), EmpireLilac, Modifier.weight(1f))
                EmpireMetric("Stunts", brief.work[1].toString(), EmpireCoral, Modifier.weight(1f))
                EmpireMetric("VFX units", brief.work[3].toString(), EmpireMint, Modifier.weight(1f))
            }
            if (brief.signals.isNotEmpty()) Text(brief.signals.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall)
            Text("Required crafts", style = MaterialTheme.typography.titleSmall)
            Text(brief.needs.sortedBy { it.ordinal }.joinToString(", ") { craft ->
                craft.name.replace('_', ' ').lowercase().replaceFirstChar { it.titlecase() }
            }, style = MaterialTheme.typography.bodySmall)
        }
    }
}
