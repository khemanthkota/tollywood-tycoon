package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
    val active = save.pending
    val payment = save.streamingPayments.minByOrNull { it.dueDay }
    val next = deadlines.minByOrNull { it.expiresDay }
    val assets = save.owned.filter { it.owner == "player" }
    val leased = assets.count { it.renter != null && it.bookedUntil > save.gameDay }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Studio operations", style = MaterialTheme.typography.titleMedium)
            Text("Productions · ${if (active != null) active.plan.title else "No active film"} · ${save.slots.movies.size} parked")
            next?.let {
                TextButton(onClick = { onReview(it) }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text("${it.title} · Due ${empireCalendarDate(it.expiresDay)}")
                }
            }
            payment?.let { Text("Next receipt · ₹${it.amount}L from ${it.buyer} · ${empireCalendarDate(it.dueDay)}") }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onFinances) { Text("Finances") }
                TextButton(onClick = onMarket) { Text("Market") }
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Less" else "Details") }
            }
            if (expanded) {
                Text("Staff · ${save.managers.size} managers · ${save.craftStaff.specialists.size} permanent specialists")
                Text("Facilities · $leased of ${assets.size} rented out · ${save.theaters.count { it.operating(save.gameDay) }} open theaters")
                save.career.rivals.minByOrNull { StudioEvents.targetDay(it, save.gameDay) }?.let {
                    Text("Next rival target · ${it.name} · ${empireCalendarDate(StudioEvents.targetDay(it, save.gameDay))}")
                }
                Text("Career · ${save.career.completed} completed films · Credibility ${save.career.credibility}")
                TextButton(onClick = onAssets) { Text("View assets") }
            }
        }
    }
}
