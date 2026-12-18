package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

@Composable
internal fun EmpireIndustryNews(day: Int, career: Career, history: List<FilmResult>) {
    var open by remember { mutableStateOf(false) }
    val headlines = remember(day, career, history) { IndustryNews.headlines(day, career, history) }
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text("N · Industry news (${headlines.size})")
    }
    if (open) {
        var studioOnly by remember { mutableStateOf(false) }
        val visible = headlines.filter { !studioOnly || it.startsWith("Box office:") }
        AlertDialog(onDismissRequest = { open = false }, title = { Text("Industry news") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(empireCalendarDate(day), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = !studioOnly, onClick = { studioOnly = false }, label = { Text("All") })
                        FilterChip(selected = studioOnly, onClick = { studioOnly = true }, label = { Text("My studio") })
                    }
                    if (visible.isEmpty()) Text(if (studioOnly) "No recent box office updates for your films." else "No industry headlines today.")
                    visible.forEach { headline ->
                        val category = headline.substringBefore(':')
                        val details = headline.substringAfter(": ", headline)
                        EmpirePanel(Modifier.fillMaxWidth(), accent = when (category) {
                            "Holiday market" -> Color(0xFFFFD18A)
                            "Box office" -> EmpireMint
                            else -> EmpireLilac
                        }) {
                            Text(category, style = MaterialTheme.typography.labelMedium)
                            Text(details, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } })
    }
}

@Composable
internal fun EmpireMarketDashboard(day: Int, career: Career, history: List<FilmResult>, releaseDay: Int?, onPlan: () -> Unit) {
    val estimateDay = maxOf(day, releaseDay ?: (day + ProductionEventSchedule.baseDuration))
    val signals = remember(day, estimateDay, career.rivals) {
        MarketIntelligence.genreSignals(day, estimateDay, career.rivals).sortedByDescending { it.demandAtPremiere }
    }
    val calendar = remember(day / 365) { ReleaseSeasonPlanner.around(day, "Telugu", 0) }
    val targets = remember(day, career.rivals) { career.rivals.map { it to StudioEvents.targetDay(it, day) }.sortedBy { it.second } }
    val forecast = remember(estimateDay, calendar) { calendar.forecast(estimateDay, "Telugu", 60, 100) }
    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
        Text("Market intelligence", style = MaterialTheme.typography.headlineSmall)
        Text("Premiere outlook · ${empireCalendarDate(estimateDay)}", style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmpireMetric("Competing films", "${forecast.rivals.size}", EmpireLilac, Modifier.weight(1f))
            EmpireMetric("Market screens", "${forecast.availableScreens}", EmpireMint, Modifier.weight(1f))
        }
        Text("Market forecast · before your film is allocated screens.", style = MaterialTheme.typography.bodySmall)
        Button(onClick = onPlan, modifier = Modifier.fillMaxWidth()) { Text("Plan movie release") }
    }
    EmpireIndustryNews(day, career, history)
    EmpirePanel(Modifier.fillMaxWidth()) {
        Text("Audience demand", style = MaterialTheme.typography.titleMedium)
        Text("100% is normal · full bar is 200%", style = MaterialTheme.typography.labelSmall)
        signals.forEach { signal ->
            Text(performanceLabel(signal.genre.name), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Today · ${signal.demandToday}%", style = MaterialTheme.typography.labelMedium)
                    LinearProgressIndicator(progress = { (signal.demandToday / 200f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(), color = if (signal.demandToday >= 100) EmpireMint else EmpireCoral)
                }
                Column(Modifier.weight(1f)) {
                    Text("Premiere · ${signal.demandAtPremiere}%", style = MaterialTheme.typography.labelMedium)
                    LinearProgressIndicator(progress = { (signal.demandAtPremiere / 200f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(), color = if (signal.demandAtPremiere >= 100) EmpireMint else EmpireCoral)
                }
            }
            Text("${signal.rivalsFocused} rival studios specialize in this genre", style = MaterialTheme.typography.labelSmall)
            HorizontalDivider()
        }
    }
    EmpirePanel(Modifier.fillMaxWidth(), accent = Color(0xFFFFD18A)) {
        Text("Upcoming release calendar", style = MaterialTheme.typography.titleMedium)
        Text("Next 90 game days", style = MaterialTheme.typography.labelMedium)
        val holidays = calendar.holidays.filter { it.day in day..(day + 89) }.groupBy { it.name }.values.sortedBy { it.first().day }
        if (holidays.isEmpty()) Text("No festival seasons in this window.", style = MaterialTheme.typography.bodySmall)
        holidays.forEach { season ->
            Text(season.first().name, style = MaterialTheme.typography.titleSmall)
            Text("${empireCalendarDate(season.first().day)} – ${empireCalendarDate(season.last().day)}", style = MaterialTheme.typography.labelMedium)
        }
        val releases = calendar.releases.filter { it.day in day..(day + 89) }.sortedBy { it.day }
        var expanded by remember { mutableStateOf(false) }
        Text("${releases.size} announced competing films", style = MaterialTheme.typography.titleSmall)
        releases.take(if (expanded) releases.size else 4).forEach {
            Text("${empireCalendarDate(it.day)} · ${it.title} · ${it.requestedScreens} screens", style = MaterialTheme.typography.bodySmall)
        }
        if (releases.size > 4) TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Show fewer" else "Show all releases") }
    }
    Text("Rival studios", style = MaterialTheme.typography.titleMedium)
    val round = remember(career.seed, career.rivals) { EmpireMarket.round(career.seed, career.rivals) }
    targets.forEach { (rival, targetDay) ->
        EmpirePanel(Modifier.fillMaxWidth(), accent = if (targetDay == estimateDay) EmpireCoral else EmpireLilac) {
            Text(rival.name, style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireMetric("Available cash", "${CineCredits.lakh(rival.cash)}", EmpireMint, Modifier.weight(1f))
                EmpireMetric("Specialty", performanceLabel(rival.preferredGenre.name), EmpireLilac, Modifier.weight(1f))
            }
            Text("Target release · ${empireCalendarDate(targetDay)}", style = MaterialTheme.typography.labelMedium)
            round.rivals.firstOrNull { it.studio == rival.name }?.let { release ->
                Text("Projected film · ${performanceLabel(release.genre.name)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
