package com.khemanthkota.tollywoodtycoon.empire

import android.speech.tts.TextToSpeech
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Locale

private data class Walkthrough(val title: String, val scene: Int, val screens: List<Pair<String, String>>)

private val walkthroughs = listOf(
    Walkthrough("Start a production house", 1, listOf(
        "Studio" to "Edit your studio identity. The name and emblem appear at premieres.",
        "Produce" to "Name your movie, choose a story and cast, then greenlight within available cash."
    )),
    Walkthrough("Read studio finances", 1, listOf(
        "Cash in the header" to "Tap the balance from any tab. Available cash subtracts money reserved for productions and bills.",
        "Studio finances" to "Check outstanding rights payments before spending. Money owed to you may arrive next month."
    )),
    Walkthrough("Select a story", 0, listOf(
        "Story required" to "In Produce, choose an original premise or browse licensed scripts.",
        "Story rights" to "Check the script's genre and lead brief. Select an owned script before greenlight."
    )),
    Walkthrough("Hire a director and cast", 0, listOf(
        "Find lead talent" to "Compare cast availability, fees and genre strengths. You can add story-specific supporting roles.",
        "Creative control" to "Review the director's approach before assigning creative authority and approving the budget."
    )),
    Walkthrough("Plan the 24 crafts", 1, listOf(
        "Department sourcing" to "Compare in-house capacity with freelance and vendor fees.",
        "Auto-plan" to "Review the spend before filling open roles. Accepted crew prices stay locked."
    )),
    Walkthrough("Plan a production budget", 0, listOf(
        "Total budget" to "Cover cast, director and the core film. Leave room for extra crew and production decisions.",
        "Production finances" to "Review your uncommitted cash when you add new costs."
    )),
    Walkthrough("Handle production decisions", 1, listOf(
        "Decision required" to "When the clock pauses, compare the cost, quality and delay of each response.",
        "Production history" to "After release, review your decisions alongside the final outcome."
    )),
    Walkthrough("Negotiate OTT rights", 2, listOf(
        "Explore OTT offers" to "Compare the guarantee, payment timing and performance bonus. Check when each offer expires.",
        "Release window" to "A direct-streaming deal replaces the theatrical opening. Signed terms stay fixed."
    )),
    Walkthrough("Market and release a movie", 3, listOf(
        "Market" to "Compare audience demand and upcoming rival films before choosing an opening window.",
        "Plan your release" to "Review screen supply and estimated occupancy. Select a date and premiere when the film is ready."
    )),
    Walkthrough("Manage theaters and facilities", 1, listOf(
        "Assets" to "Compare cities. Bigger cities cost more and earn more, and a theater needs at least four years to earn back its price.",
        "Available screens" to "Use open screens to support your premiere. Owned equipment and workspaces lower the cost of every film. They can be rented out and earn bonus coins on the Studio screen."
    )),
    Walkthrough("Understand taxes and profit", 3, listOf(
        "Performance and finances" to "Box-office gross includes ticket sales. Only the studio share and rights revenue count toward film profit.",
        "Annual statement" to "Check assessed taxes and actual cash movement separately from recognized movie profit."
    )),
    Walkthrough("Manage simultaneous productions", 0, listOf(
        "Park movie" to "Park a production to work on another film. Its budget and relevant cast dates remain committed.",
        "Production portfolio" to "Resume a parked film and resolve its decisions before advancing the schedule."
    )),
)

@Composable
internal fun EmpireWalkthroughs() {
    var selection by remember { mutableStateOf<Walkthrough?>(null) }
    var slide by remember(selection) { mutableIntStateOf(0) }
    var playing by remember(selection) { mutableStateOf(false) }
    var englishVoice by remember { mutableStateOf(true) }
    var ready by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var voice by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val narrator = TextToSpeech(context.applicationContext) { result -> ready = result == TextToSpeech.SUCCESS }
        voice = narrator
        onDispose { narrator.stop(); narrator.shutdown() }
    }
    val selected = selection
    LaunchedEffect(selected, slide, playing, englishVoice, ready) {
        val narrator = voice
        if (!playing || selected == null) {
            narrator?.stop()
            return@LaunchedEffect
        }
        val subtitle = selected.screens[slide].second
        if (englishVoice && ready && narrator != null && narrator.setLanguage(Locale.ENGLISH) >= 0) {
            narrator.speak(subtitle, TextToSpeech.QUEUE_FLUSH, null, "walkthrough-$slide")
        } else {
            narrator?.stop()
        }
        delay((subtitle.split(' ').size * 330L).coerceAtLeast(5_000))
        while (englishVoice && narrator?.isSpeaking == true) delay(150)
        if (slide < selected.screens.lastIndex) slide++ else playing = false
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (selected == null) {
            walkthroughs.forEach { lesson ->
                OutlinedButton(onClick = { selection = lesson }, modifier = Modifier.fillMaxWidth()) {
                    Text(lesson.title)
                }
            }
        } else {
            TextButton(onClick = { selection = null }) { Text("All walkthroughs") }
            Text(selected.title, style = MaterialTheme.typography.headlineSmall)
            val reducedMotion = LocalEmpireReducedMotion.current
            Crossfade(slide, animationSpec = if (reducedMotion) snap() else tween(),
                label = "walkthrough slide") { page ->
                val (action, subtitle) = selected.screens[page]
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(100.dp)) {
                        EmpireStageScene(selected.scene, reducedMotion = reducedMotion)
                        Surface(Modifier.padding(12.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = .92f)) {
                            Text(action, Modifier.padding(8.dp), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Text(subtitle)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { playing = !playing }) { Text(if (playing) "Pause" else "Play") }
                TextButton(onClick = { slide = 0; playing = true }) { Text("Replay") }
                TextButton(enabled = slide < selected.screens.lastIndex, onClick = { slide++ }) { Text("Skip") }
            }
            FilterChip(selected = englishVoice, onClick = { englishVoice = !englishVoice },
                label = { Text(if (englishVoice) "English narration" else "Subtitles only") })
            if (!ready) Text("Narration requires an installed Android text-to-speech voice.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
