package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmpireStudioOverview(
    save: Save,
    deadlines: List<SimulationDeadline>,
    onReview: (SimulationDeadline) -> Unit,
    onFinances: () -> Unit,
    onAssets: () -> Unit,
    onMarket: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val reducedMotion = LocalEmpireReducedMotion.current
    val active = save.pending
    val payment = save.streamingPayments.minByOrNull { it.dueDay }
    val next = deadlines.minByOrNull { it.expiresDay }
    val assets = save.owned.filter { it.owner == "player" }
    val leased = assets.count { it.renter != null && it.bookedUntil > save.gameDay }
    EmpirePanel(Modifier.fillMaxWidth()) {
            EmpireSection("Studio operations", "Parked movies retain their budgets and booked talent. Keep enough available cash for payroll and new work. Streaming receivables arrive on their contract date.")
            Row(Modifier.fillMaxWidth()) {
                EmpireMetric("Films released", "${save.career.completed}", EmpireMint, Modifier.weight(1f))
                EmpireMetric("Credibility", "${save.career.credibility}", EmpireLilac, Modifier.weight(1f))
                EmpireMetric("Parked", "${save.slots.movies.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
            HorizontalDivider()
            Text("Active production", style = MaterialTheme.typography.labelMedium)
            Text(active?.plan?.title ?: "No active film", style = MaterialTheme.typography.titleMedium)
            if (active != null) {
                val stage = save.stage.coerceIn(0, 3)
                val labels = listOf("Planning", "Shooting", "Editing", "Premiere")
                Text("Stage ${stage + 1}/4 · ${labels[stage]}", style = MaterialTheme.typography.bodySmall)
                // Mirror the active production screen's progress; this is display only.
                val days = (0..3).map { active.duration(it) }
                val stageEvents = ProductionEventSchedule.stages(stage)
                val delays = active.eventLedger.decisions.sumOf { decision ->
                    if (EmpireEventCatalog.find(decision.eventId)?.stage in stageEvents) decision.delay else 0
                }
                val duration = (days[stage] + delays).coerceAtLeast(0)
                val remaining = (save.stageReadyDay - save.gameDay).coerceAtLeast(0)
                val elapsed = (duration - remaining).coerceIn(0, duration)
                val fraction = if (duration == 0) 1f else elapsed.toFloat() / duration
                val progress = ((days.take(stage).sum() + days[stage] * fraction) / days.sum().coerceAtLeast(1)).coerceIn(0f, 1f)
                Text("Production · ${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = EmpireMint)
            }
            next?.let {
                TextButton(onClick = { onReview(it) }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text("${it.title} · Due ${empireCalendarDate(it.expiresDay)}")
                }
            }
            payment?.let { Text("Next receipt · ₹${it.amount}L from ${it.buyer} · ${empireCalendarDate(it.dueDay)}") }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onFinances, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Finances") }
                TextButton(onClick = onMarket, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Market") }
                TextButton(onClick = onAssets, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Assets") }
                TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(if (expanded) "Less" else "Details") }
            }
            AnimatedVisibility(expanded,
                enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
            ) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Staff · ${save.managers.size} managers · ${save.craftStaff.specialists.size} permanent specialists")
                Text("Facilities · $leased of ${assets.size} rented out · ${save.theaters.count { it.operating(save.gameDay) }} open theaters")
                save.career.rivals.minByOrNull { StudioEvents.targetDay(it, save.gameDay) }?.let {
                    Text("Next rival target · ${it.name} · ${empireCalendarDate(StudioEvents.targetDay(it, save.gameDay))}")
                }
            }
        }
    }
}
