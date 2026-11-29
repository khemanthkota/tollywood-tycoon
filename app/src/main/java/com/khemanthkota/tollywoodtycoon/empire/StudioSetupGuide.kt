package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun StudioSetupGuide(onClose: () -> Unit) {
    val steps = listOf(
        Triple("🎬", "Start with an empty studio", "Your money pays for everything your film needs. Keep some cash for the film and bills. You can pay another studio to help while you learn."),
        Triple("🧰", "Choose your first crafts", "Open Career, then Craft ownership and staff. Try hiring an editor if you want someone to put your scenes in order. Buy only the tools you plan to use often."),
        Triple("📋", "Plan the whole movie", "Open Produce, choose a story and cast, and open Plan film crew. The director can suggest a choice. Compare what it costs and choose the one you want."),
        Triple("🎟", "Check the bill and start", "Greenlight means you say yes to making the movie. Check the film estimate and make sure each needed job has someone to do it."),
    )
    var page by remember { mutableIntStateOf(0) }
    val (icon, title, body) = steps[page]
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Set up your studio") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LinearProgressIndicator(progress = { (page + 1f) / steps.size })
                EmpirePanel(accent = EmpireMint) {
                    Text(icon, style = MaterialTheme.typography.headlineLarge)
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(body)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (page == steps.lastIndex) onClose() else page++ }) {
                Text(if (page == steps.lastIndex) "Done" else "Next")
            }
        },
        dismissButton = {
            TextButton(onClick = { if (page == 0) onClose() else page-- }) { Text(if (page == 0) "Close" else "Back") }
        },
    )
}
