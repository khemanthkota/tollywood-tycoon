package com.khemanthkota.tollywoodtycoon.empire

import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import java.util.Locale

@Composable
internal fun EmpireGuidanceCard(guide: DraftGuidance, onNext: () -> Unit) {
    var speaking by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf<Boolean?>(null) }
    var voice by remember { mutableStateOf<TextToSpeech?>(null) }
    val context = LocalContext.current
    DisposableEffect(speaking, guide.message) {
        val narrator = if (speaking) TextToSpeech(context.applicationContext) { ready = it == TextToSpeech.SUCCESS } else null
        voice = narrator
        onDispose { narrator?.stop(); narrator?.shutdown(); ready = null }
    }
    LaunchedEffect(ready, voice, guide.message) {
        val engine = voice ?: return@LaunchedEffect
        if (ready == true) {
            val offlineVoice = engine.voices.orEmpty().firstOrNull {
                it.locale.language == Locale.ENGLISH.language && !it.isNetworkConnectionRequired
            }
            if (offlineVoice == null) ready = false
            else {
                engine.voice = offlineVoice
                engine.speak(guide.message, TextToSpeech.QUEUE_FLUSH, null, "film-preparation")
            }
        }
    }
    val reducedMotion = LocalEmpireReducedMotion.current
    val outline = if (reducedMotion) .70f else {
        rememberInfiniteTransition(label = "Next action").animateFloat(
            initialValue = .55f, targetValue = .90f,
            animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
            label = "Next action outline",
        ).value
    }
    EmpirePanel(accent = EmpireMint) {
        Text("Film preparation · ${guide.completed} of 6 complete", style = MaterialTheme.typography.titleSmall)
        LinearProgressIndicator(progress = { guide.completed / 6f }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(guide.message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            EmpireHelpIcon("Film preparation", "Follow the highlighted action to complete each planning step. Check the story, cast, budget and crew before starting production.")
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            OutlinedButton(onClick = onNext, modifier = Modifier.weight(1f).border(1.dp,
                EmpireMint.copy(alpha = outline), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)) { Text("→ ${guide.next.action}") }
            IconButton(onClick = { speaking = !speaking },
                modifier = Modifier.size(48.dp).semantics {
                    contentDescription = if (speaking) "Stop voice guidance" else "Read this step aloud"
                }) { Text(if (speaking) "■" else "♪", style = MaterialTheme.typography.titleLarge) }
        }
        if (ready == false) Text("An offline English voice isn’t available on this device.",
            style = MaterialTheme.typography.bodySmall)
    }
}
