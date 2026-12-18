package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpirePortfolioProject(
    production: Production,
    stage: Int,
    readyDay: Int,
    releaseDay: Int?,
    gameDay: Int,
    parked: Boolean,
) {
    val index = stage.coerceIn(0, 3)
    val phase = listOf("Planning", "Shooting", "Editing", "Premiere")[index]
    EmpirePanel(Modifier.fillMaxWidth(), accent = if (parked) EmpireLilac else EmpireMint) {
        Text(production.plan.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
        Text("$phase · ${if (parked) "Parked" else "Active"}", style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Plan", "Shoot", "Edit", "Release").forEachIndexed { i, label ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    LinearProgressIndicator(progress = { if (i <= index) 1f else 0f },
                        modifier = Modifier.fillMaxWidth(), color = if (i < index) EmpireMint else EmpireLilac)
                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
        Text("Budget ${CineCredits.lakh(production.plan.budget)}", style = MaterialTheme.typography.bodyMedium)
        if (readyDay > gameDay) Text("Stage ready ${empireCalendarDate(readyDay)}", style = MaterialTheme.typography.labelSmall)
        releaseDay?.let { Text("Target release ${empireCalendarDate(it)}", style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
internal fun EmpireGenreMastery(genreHits: Map<Genre, Int>) {
    Text("Career mastery tree", style = MaterialTheme.typography.titleMedium)
    Text("Hits require quality 60+ and at least 20% profit on cost.", style = MaterialTheme.typography.bodySmall)
    Genre.values().forEach { genre ->
        val hits = genreHits[genre] ?: 0
        val level = EmpireMastery.level(hits)
        val next = EmpireMastery.next(hits)
        EmpirePanel(Modifier.fillMaxWidth(), accent = if (next == null) EmpireMint else EmpireLilac) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(performanceLabel(genre.name), style = MaterialTheme.typography.titleSmall)
                    Text(level.name, style = MaterialTheme.typography.labelMedium)
                }
                Text("+${level.trust}% demand", color = EmpireMint, style = MaterialTheme.typography.titleSmall)
            }
            LinearProgressIndicator(progress = { (hits / (next?.hits ?: 15).toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(), color = EmpireMint)
            Text(if (next == null) "Mastery complete" else "$hits / ${next.hits} hits toward ${next.name}",
                style = MaterialTheme.typography.labelMedium)
        }
    }
}
