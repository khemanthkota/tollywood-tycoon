package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpireBudgetPlanner(
    budget: String,
    onBudget: (String) -> Unit,
    minimum: Int,
    castAndDirector: Int,
    premium: Int,
    chemistry: Int,
    payroll: Int,
    otherReserves: Long,
    operatingReserve: Long,
    contingency: Int,
    story: StoryScript?,
    firstFilm: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val entered = budget.toIntOrNull() ?: 0
    val shortfall = (minimum - entered).coerceAtLeast(0)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Production budget", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                budget, { onBudget(it.filter(Char::isDigit).take(8)) },
                label = { Text("Total budget (lakh)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Text("Minimum budget: ₹${minimum}L · Cast and director ₹${castAndDirector}L")
            if (shortfall > 0) {
                Text("Add ₹${shortfall}L to reach the minimum.", color = MaterialTheme.colorScheme.error)
            } else {
                Text("₹${entered - minimum}L above the minimum")
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide budget details" else "Show budget details")
            }
            if (expanded) {
                if (firstFilm) Text("For your first film, keep the budget close to the minimum so you have room for production decisions. Compare theatrical dates and streaming offers before committing to release.")
                Text("Estimated before greenlight", style = MaterialTheme.typography.titleSmall)
                Text("Cast and director remuneration ₹${castAndDirector}L")
                if (chemistry > 0) Text("Chemistry test and rehearsal ₹${chemistry}L")
                Text("Base production package ₹60L")
                story?.let { Text("Story rights already purchased · ₹${it.fee}L") }
                if (premium > 0) Text("Rival offers add ₹${premium}L to the minimum shown.")
                Text("Studio reserves outside this budget", style = MaterialTheme.typography.titleSmall)
                Text("Payroll ₹${payroll}L · Crisis reserve ₹${contingency}L")
                Text("Loans and other productions ₹${otherReserves}L · Other studio bills ₹${operatingReserve}L")
                EmpireInfo("Budget and rival offers", "The minimum includes the current signed-off talent quotes and a base package for crew, locations and equipment. Rival offers can raise talent quotes. The approved budget is a spending target. Greenlight reserves your actual cast, core operations and booked crew. Production decisions can add costs, and settlement records the final invoice.")
            }
        }
    }
}
