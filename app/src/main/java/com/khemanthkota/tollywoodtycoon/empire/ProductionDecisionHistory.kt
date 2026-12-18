package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ProductionDecisionHistory(film: FilmResult, difficulty: EconomicDifficulty, onClose: () -> Unit) {
    val history = film.productionDecisions
    val stages = remember(history) {
        history.sortedBy { it.day }.groupBy { EmpireEventCatalog.find(it.eventId)?.stage }
            .toList().sortedBy { (stage, _) -> stage?.ordinal ?: Int.MAX_VALUE }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(film.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${history.size} decisions · ${CineCredits.lakh(history.sumOf { it.cost.toLong() })} · ${history.sumOf { it.delay.toLong() }} days added")
                for ((stage, decisions) in stages) {
                    val heading = when (stage) {
                        EventStage.PREPRODUCTION -> "Pre-production"
                        EventStage.SHOOTING -> "Shooting"
                        EventStage.POSTPRODUCTION -> "Post-production"
                        EventStage.MARKETING -> "Marketing"
                        EventStage.DISTRIBUTION -> "Release and distribution"
                        null -> "Other decisions"
                    }
                    Text(heading, style = MaterialTheme.typography.titleSmall)
                    for (decision in decisions) {
                        val event = EmpireEventCatalog.find(decision.eventId)
                        val choice = event?.choices?.firstOrNull { it.id == decision.choiceId }
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(event?.title ?: decision.eventId, style = MaterialTheme.typography.titleSmall)
                                Text(empireCalendarDate(decision.day), style = MaterialTheme.typography.labelMedium)
                                Text(choice?.label ?: decision.choiceId, style = MaterialTheme.typography.bodyMedium)
                                val effects = listOfNotNull("${CineCredits.lakh(decision.cost)}", difficulty.eventQuality(decision.quality),
                                    "${decision.delay}d delay")
                                Text(effects.joinToString(" · "), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}
