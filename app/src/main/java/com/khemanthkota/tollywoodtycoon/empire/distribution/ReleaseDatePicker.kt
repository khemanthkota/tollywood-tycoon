package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun ReleaseDatePicker(
    calendar: ReleaseMarketCalendar,
    earliestDay: Int,
    region: String,
    appeal: Int,
    screens: Int,
    selectedDay: Int?,
    genre: Genre,
    studioScreensOnDay: (Int) -> Int = { 0 },
    directStreaming: Boolean = false,
    onSelect: (Int) -> Unit
) {
    var offset by remember(earliestDay) { mutableIntStateOf(0) }
    val dates = (0..27).map { earliestDay + offset + it }
    val forecasts = if (directStreaming) emptyMap() else dates.associateWith {
        calendar.forecast(it, region, appeal, screens, studioScreensOnDay(it), genre)
    }
    val best = recommendedReleaseDates(forecasts.values)
    val baseline = if (directStreaming) null else calendar.forecast(earliestDay, region, appeal, screens, studioScreensOnDay(earliestDay), genre).opportunity()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (directStreaming) "Plan your streaming premiere" else "Plan your release", style = MaterialTheme.typography.titleMedium)
        if (directStreaming) Text("Streaming only · payment follows the rights agreement")
        Text("Earliest release · ${empireCalendarDate(earliestDay)}")
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(enabled = offset > 0, onClick = { offset -= 28 }) { Text("Previous") }
            TextButton(enabled = offset < 336, onClick = { offset += 28 }) { Text("Next") }
        }
        Text("${empireCalendarDate(dates.first())} – ${empireCalendarDate(dates.last())}")
        dates.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                week.forEach { day ->
                    val forecast = forecasts[day]
                    val recommended = best.any { it.day == day }
                    Surface(modifier = Modifier.weight(1f).height(72.dp).testTag(if (day == earliestDay) "earliest-release" else "release-day-$day").clickable { onSelect(day) },
                        shape = MaterialTheme.shapes.small,
                        color = when {
                            day == selectedDay -> MaterialTheme.colorScheme.primaryContainer
                            recommended -> EmpireMint.copy(alpha = .18f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }) {
                        Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(empireCalendarDate(day).substringBefore(' '), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            if (forecast != null) Text("${(forecast.demandMultiplier * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            if (forecast != null) {
                                LinearProgressIndicator(progress = { (forecast.demandMultiplier / 2).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                    color = if (forecast.demandMultiplier >= 1.0) EmpireMint else EmpireCoral)
                                Text(if (forecast.availableScreens <= 0) "Full" else if (recommended) "★" else if (forecast.rivals.isNotEmpty()) "${forecast.rivals.size} rival" else "—", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        if (directStreaming) {
            selectedDay?.let { Text("Streaming premiere · ${empireCalendarDate(it)}") }
            return@Column
        }
        Text("★ Recommended · Green: normal or higher demand · Red: below normal", style = MaterialTheme.typography.bodySmall)
        Text("100% = normal demand · Full = no screens · Rival count shown per day", style = MaterialTheme.typography.labelSmall)
        Text("Recommended release dates", style = MaterialTheme.typography.titleSmall)
        Text("Ranked by available screens × expected occupancy, not guaranteed ticket sales or profit.", style = MaterialTheme.typography.bodySmall)
        if (best.isEmpty()) Text("No screens available in this window.")
        best.forEach { forecast ->
            val date = empireCalendarDate(forecast.day)
            val rivalCount = forecast.rivals.size
            OutlinedButton(onClick = { onSelect(forecast.day) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(date)
                    Text(
                        "${(forecast.occupancy * 100).roundToInt()}% occupancy · ${forecast.availableScreens} screens · $rivalCount rival releases",
                        style = MaterialTheme.typography.bodySmall
                    )
                    val waitDays = forecast.day - earliestDay
                    val timing = if (waitDays == 0) "Earliest available" else "+$waitDays days from earliest"
                    Text((forecast.holidays + timing).joinToString(" · "), style = MaterialTheme.typography.labelSmall)
                    if (forecast.day != earliestDay && baseline != null) Text(forecast.opportunity().comparisonTo(baseline), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        selectedDay?.let { day ->
            val f = calendar.forecast(day, region, appeal, screens, studioScreensOnDay(day), genre)
            EmpirePanel(Modifier.fillMaxWidth()) {
                Text("Selected · ${empireCalendarDate(day)}", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth()) {
                    EmpireMetric("Expected occupancy", "${(f.occupancy*100).roundToInt()}%", EmpireMint, Modifier.weight(1f))
                    EmpireMetric("Available screens", "${f.availableScreens}", EmpireLilac, Modifier.weight(1f))
                }
                LinearProgressIndicator(progress = { f.occupancy.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(), color = EmpireMint)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmpireMetric("Market demand", "${(f.demandMultiplier * 100).roundToInt()}%",
                        if (f.demandMultiplier >= 1.0) EmpireMint else EmpireCoral, Modifier.weight(1f))
                    EmpireMetric("Rival releases", "${f.rivals.size}", EmpireLilac, Modifier.weight(1f))
                }
                Text("Demand is relative to normal (100%).", style = MaterialTheme.typography.labelSmall)
                val opening = f.opportunity()
                Text("Public screens ${opening.publicScreens} · Private screens ${opening.privateScreens}",
                    style = MaterialTheme.typography.bodySmall)
                if (day != earliestDay && baseline != null) {
                    Text("Compared with earliest release", style = MaterialTheme.typography.labelMedium)
                    Text(opening.comparisonTo(baseline), style = MaterialTheme.typography.bodySmall)
                }
                Text("${genre.name} audience trend: ${(f.genreTrend * 100).roundToInt()}% of normal")
            }
            f.holidays.forEach { Text(it) }
            f.rivals.forEach { Text("Competitor: ${it.title} · Appeal ${it.appeal} · ${it.requestedScreens} requested screens") }
        }
    }
}
