package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (directStreaming) "Plan your streaming premiere" else "Plan your release", style = MaterialTheme.typography.titleMedium)
        if (directStreaming) Text("Streaming only · payment at release")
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
                    Surface(modifier = Modifier.weight(1f).height(54.dp).testTag(if (day == earliestDay) "earliest-release" else "release-day-$day").clickable { onSelect(day) },
                        shape = MaterialTheme.shapes.small,
                        color = if (day == selectedDay) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                        Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(empireCalendarDate(day).substringBefore(' '), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            if (forecast != null) {
                                LinearProgressIndicator(progress = { (forecast.demandMultiplier / 2).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(4.dp))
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
        Text("Demand bars • full bar = 200% of normal")
        Text("Recommended release dates", style = MaterialTheme.typography.titleSmall)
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
                }
            }
        }
        selectedDay?.let { day ->
            val f = calendar.forecast(day, region, appeal, screens, studioScreensOnDay(day), genre)
            Text("${empireCalendarDate(day)} • Expected occupancy ${(f.occupancy*100).roundToInt()}%")
            Text("Available screens: ${f.availableScreens}")
            if (f.studioScreens > 0) Text("Studio screens included: ${f.studioScreens}")
            Text("Demand: ${(f.demandMultiplier * 100).roundToInt()}% of normal")
            Text("${genre.name} audience trend: ${(f.genreTrend * 100).roundToInt()}% of normal")
            f.holidays.forEach { Text(it) }
            f.rivals.forEach { Text("Competitor: ${it.title} • Appeal ${it.appeal}") }
        }
    }
}
