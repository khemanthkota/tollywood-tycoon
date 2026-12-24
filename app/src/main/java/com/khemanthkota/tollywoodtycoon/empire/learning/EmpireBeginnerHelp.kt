package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpireBeginnerHelp(
    tab: String,
    save: Save,
    speed: Int,
    pausedDeadline: SimulationDeadline?,
    onSetup: () -> Unit,
    onLearn: () -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(onDismissRequest = onClose, title = { Text("$tab help") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EmpireHelpAnswers {
                EmpirePanel(accent = EmpireMint) {
                    Text("Try this next", color = EmpireMint, style = MaterialTheme.typography.titleSmall)
                    Text(beginnerNextAction(tab, save, speed, pausedDeadline))
                }
                Text("Your studio uses fictional Cine Credits (CC). 1K CC equals 1,000 credits. Enter 150 for a budget of 150K CC.")
                val definitions = when (tab) {
                    "Produce" -> listOf(
                        "Your own story" to "Write a premise and the game estimates the days, locations, crew and roles from your genre and words such as battle, wedding or train. It cannot be empty.",
                        "Supporting roles" to "The lead actor and actress are required. The second lead, supporting role and antagonist are optional.",
                        "Greenlight" to "Set a spending target and book the cast. Leave spare cash for payroll and decisions.",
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
                        "ROI" to "Profit as a share of cost. Spending 100K CC and earning 120K CC gives you 20% ROI.",
                        "Commercial result" to "A return-based result appears after the theatrical run closes."
                    )
                    else -> listOf(
                        "Credibility" to "How much people trust your studio. Successful films can raise it."
                    )
                }
                Text("Clock controls", style = MaterialTheme.typography.titleSmall)
                simulationSpeeds.forEach { option ->
                    val label = if (option == 0) "Pause" else "${option}×"
                    Text("$label · ${clockOptionHelp(option)}")
                }
                Text("Production incidents stop the clock. The Deadline alerts setting controls whether urgent business deadlines also pause time.")
                TextButton(onClick = onSetup) { Text("Studio setup guide") }
                definitions.forEach { (term, explanation) ->
                    Text(term, style = MaterialTheme.typography.titleSmall)
                    Text(explanation)
                }
                }
            }
        },
        confirmButton = { TextButton(onClick = onLearn) { Text("Practice and lessons") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } })
}
