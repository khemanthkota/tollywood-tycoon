package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal enum class PracticeCrew(val label: String, val setupCost: Int, val perFilm: Int) {
    HIRE("Hire a crew", 0, 45),
    EQUIP("Buy a kit", 80, 15),
}

internal fun practiceSetupCash(crew: PracticeCrew, films: Int): Int {
    require(films in 1..3)
    return 300 - crew.setupCost - films * (70 + crew.perFilm)
}

@Composable
internal fun StudioSetupGuide(onOpenCrafts: (() -> Unit)? = null, onClose: () -> Unit) {
    val steps = listOf(
        Triple("🎬", "Start with an empty studio", "Your money pays for everything your film needs. Keep some cash for the film and bills. You can pay another studio to help while you learn."),
        Triple("🧰", "Choose your first crafts", "Open Buy or upgrade craft resources on the Studio screen. Try hiring an editor if you want someone to put your scenes in order. Buy only the tools you plan to use often."),
        Triple("📋", "Compare crew plans", "Try hiring a crew or buying equipment for a practice studio. Change the number of films to see what happens to cash."),
        Triple("🎟", "Check the bill and start", "Open Produce, choose a story and cast, then open Plan film crew. Check the estimate before greenlighting and leave cash for production surprises."),
    )
    var page by remember { mutableIntStateOf(0) }
    val (icon, title, body) = steps[page]
    var crew by remember { mutableStateOf(PracticeCrew.HIRE) }
    var films by remember { mutableIntStateOf(1) }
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
                    if (page == 1 && onOpenCrafts != null) {
                        TextButton(onClick = onOpenCrafts) { Text("Open craft shop") }
                    }
                    if (page == 2) {
                        Text("Practice only · 300K CC cash · 70K CC base cost per film")
                        Text("Crew option", style = MaterialTheme.typography.labelLarge)
                        Column {
                            PracticeCrew.entries.forEach { option ->
                                FilterChip(crew == option, { crew = option }, { Text(option.label) })
                            }
                        }
                        Text("Films planned", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..3).forEach { count ->
                                FilterChip(films == count, { films = count }, { Text(count.toString()) })
                            }
                        }
                        Text("Setup cost ${CineCredits.lakh(crew.setupCost)} · Crew cost ${CineCredits.lakh(crew.perFilm)} per film")
                        val remaining = practiceSetupCash(crew, films)
                        Text(
                            if (remaining < 0) "Short by ${CineCredits.lakh(-remaining)}. Reduce the film count or raise more cash."
                            else "Cash remaining ${CineCredits.lakh(remaining)}",
                            color = if (remaining < 0) MaterialTheme.colorScheme.error else EmpireMint
                        )
                    }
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
