package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal fun beginnerNextAction(tab: String, save: Save): String = when (tab) {
    "Produce" -> when {
        save.pending == null -> "Name your movie and pick a story. Then choose actors and plan who will do each job."
        save.hasBlockingProductionEvent() -> "Read the choices and decide what your crew should do."
        save.stage == 3 && save.releaseDay == null -> "Pick a day to show your movie."
        save.gameDay < save.stageReadyDay -> "Use the clock to move to the next work day."
        else -> "Review your film and use the next action at the bottom."
    }
    "Market" -> "Compare which kinds of movies people want to see."
    "Assets" -> "Check what a purchase costs now and each month."
    "Career" -> if (save.history.isEmpty()) "Make a movie to see its results here." else "Open a movie card. Take away what it cost from what your studio earned to find the profit."
    else -> when {
        save.pending != null -> "Resume your active film in Produce before starting another project."
        save.slots.movies.isNotEmpty() -> "Open Produce to resume a parked film. Its cast and budget are still booked."
        save.history.any { it.exhibition?.complete == false } -> "Open Career to see daily collections for your theatrical release."
        else -> "Start with the crew lessons or make your first movie. You can hire help without buying every tool."
    }
}

@Composable
internal fun EmpireBeginnerHelp(tab: String, save: Save, onLearn: () -> Unit, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, title = { Text("$tab help") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EmpirePanel(accent = EmpireMint) {
                    Text("Try this next", color = EmpireMint, style = MaterialTheme.typography.titleSmall)
                    Text(beginnerNextAction(tab, save))
                }
                val definitions = when (tab) {
                    "Produce" -> listOf(
                        "Greenlight" to "Commit the film budget and book the cast. Leave spare cash for payroll and decisions.",
                        "Production portfolio" to "Your movies in progress. Parking a film keeps its cast and budget booked.",
                        "OTT" to "A streaming service that shows your movie. Review the payment date and theatrical window before signing."
                    )
                    "Market" -> listOf(
                        "Audience demand" to "Compare demand for your genre around the expected premiere date.",
                        "Talent scouting" to "Pay to discover the available prospect and add them to your casting roster."
                    )
                    "Assets" -> listOf(
                        "Upfront cost" to "Cash you spend when you buy or lease an asset. Check monthly charges as well.",
                        "Available cash" to "Studio cash you can spend after setting aside money for films and business commitments."
                    )
                    "Career" -> listOf(
                        "ROI" to "Profit as a share of cost. Spending ₹100L and earning ₹120L gives you 20% ROI.",
                        "Commercial result" to "A return-based result appears after the theatrical run closes."
                    )
                    else -> listOf(
                        "Credibility" to "How much people trust your studio. Successful films can raise it.",
                        "Clock controls" to "Use the clock to advance the calendar or pause while you review choices."
                    )
                }
                definitions.forEach { (term, explanation) ->
                    Text(term, style = MaterialTheme.typography.titleSmall)
                    Text(explanation)
                }
            }
        },
        confirmButton = { TextButton(onClick = onLearn) { Text("Practice and lessons") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } })
}
