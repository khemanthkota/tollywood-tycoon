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
        save.pending == null -> "Name your movie and choose a story."
        save.hasBlockingProductionEvent() -> "Read the choices and decide what your crew should do."
        save.stage == 3 && save.releaseDay == null -> "Pick a day to show your movie."
        save.gameDay < save.stageReadyDay -> "Use the clock to move to the next work day."
        else -> "Review your film and use the next action at the bottom."
    }
    "Market" -> "Compare which kinds of movies people want to see."
    "Assets" -> "Check what a purchase costs now and each month."
    "Career" -> "Open a movie card to see how it did."
    else -> "Start a movie or open a project you already began."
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
                listOf(
                    "Greenlight" to "Say yes to making the movie. It sets aside the money and books the cast.",
                    "OTT" to "A streaming service that shows your movie. Check how much it pays and when.",
                    "Credibility" to "How much people trust your studio. Finishing a successful film can raise it.",
                    "ROI" to "How much you made compared with what you spent. Spend ₹100L and make ₹120L back. Your profit is ₹20L and ROI is 20%.",
                    "Production portfolio" to "Your list of movies in progress. A parked movie still holds the people and money you booked.",
                ).forEach { (term, explanation) ->
                    Text(term, style = MaterialTheme.typography.titleSmall)
                    Text(explanation)
                }
            }
        },
        confirmButton = { TextButton(onClick = onLearn) { Text("Practice and lessons") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } })
}
