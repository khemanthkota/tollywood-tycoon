package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal fun beginnerNextAction(tab: String, save: Save, speed: Int = 0): String {
    val movie = save.pending
    val liveRun = save.history.any { it.exhibition?.complete == false }
    if (movie != null) {
        if (tab != "Produce") return "Open Produce to continue ${movie.plan.title}."
        if (save.hasBlockingProductionEvent()) return "The clock is paused for a production decision. Review the cost and delay, then choose a response."
        if (save.stage == 3 && save.releaseDay == null) return "Choose a premiere date and review any streaming offers before committing."
        if (save.gameDay < save.stageReadyDay) {
            return if (speed == 0) "Resume at 1× to reach the next work day." else "Let the clock run until the next stage decision."
        }
        return when (save.stage) {
            0 -> "Check the pre-production crew, then confirm the plan and start shooting."
            1 -> "Review the shooting assignments and complete principal photography."
            2 -> "Finish the edit, sound and other post-production work."
            else -> if (save.releaseDay?.let { it > save.gameDay } == true) {
                "Advance to the booked premiere date. Check for deadlines as it approaches."
            } else "Premiere the film, then follow collections and payments in Career."
        }
    }
    return when (tab) {
        "Produce" -> if (save.slots.movies.isNotEmpty()) "Choose a parked movie to resume, or name a new movie and pick its story."
            else "Name your film, choose a story, cast the leads and director, then compare crew costs before starting production."
        "Market" -> "Compare audience demand around your expected premiere and review available story rights."
        "Assets" -> "Check the price now and the monthly cost before buying or leasing."
        "Career" -> if (liveRun) "Open the movie library for daily collections and OTT payments."
            else "Open a movie card to review its results and cash receipts."
        else -> when {
            save.slots.movies.isNotEmpty() -> "Resume a parked film in Produce. Its cast and budget are still booked."
            liveRun -> "Open Career to follow daily collections during the theatrical run."
            else -> "Open Produce to plan your next movie."
        }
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
                        "ROI" to "Profit as a share of cost. Spending ₹100L and earning ₹120L gives you 20% ROI.",
                        "Commercial result" to "A return-based result appears after the theatrical run closes."
                    )
                    else -> listOf(
                        "Credibility" to "How much people trust your studio. Successful films can raise it."
                    )
                }
                Text("Clock controls", style = MaterialTheme.typography.titleSmall)
                Text("Pause stops the calendar. 1× gives you time to read. 2×, 5× and 10× move faster. Critical decisions pause time until you respond.")
                definitions.forEach { (term, explanation) ->
                    Text(term, style = MaterialTheme.typography.titleSmall)
                    Text(explanation)
                }
            }
        },
        confirmButton = { TextButton(onClick = onLearn) { Text("Practice and lessons") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } })
}
