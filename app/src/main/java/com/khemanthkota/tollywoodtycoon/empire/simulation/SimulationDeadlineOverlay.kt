package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoxScope.SimulationDeadlineOverlay(
    deadlines: List<SimulationDeadline>,
    day: Int,
    speed: Int,
    reducedMotion: Boolean,
    onSpeed: (Int) -> Unit,
    onAcknowledge: (SimulationDeadline) -> Unit,
    onReview: (SimulationDeadline) -> Unit
) {
    var held by remember { mutableStateOf<SimulationDeadline?>(null) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    val selectedIndex = deadlines.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val current = deadlines.getOrNull(selectedIndex)
    var heldDay by remember { mutableIntStateOf(day) }
    LaunchedEffect(current, day, reducedMotion) {
        if (current != null) {
            held = current
            heldDay = day
        } else {
            if (!reducedMotion) delay(220)
            held = null
        }
    }
    val shown = current ?: held ?: return
    val displayDay = if (current == null) heldDay else day
    val urgency = shown.urgency(displayDay) ?: return
    val color = when (urgency) {
        DeadlineUrgency.UPCOMING -> Color(0xFFFFDF6C)
        DeadlineUrgency.APPROACHING -> Color(0xFFFFA451)
        DeadlineUrgency.CRITICAL -> Color(0xFFFF666B)
    }
    val opacity = animateFloatAsState(if (current == null) 0f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(200), label = "Deadline visibility")
    val pulse = if (reducedMotion) null else {
        rememberInfiniteTransition(label = "Deadline edge glow").animateFloat(.38f, .73f,
            infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "Deadline glow strength")
    }
    BackHandler(enabled = current != null) { current?.let(onAcknowledge) }
    Box(Modifier.matchParentSize().graphicsLayer { alpha = opacity.value }
        .semantics { paneTitle = "Simulation deadline" }.testTag("deadline-overlay")) {
        Box(Modifier.matchParentSize()
            .background(Brush.radialGradient(listOf(Color(0xEB111523), Color(0x55111523))))
            .drawBehind {
                val edge = 3.dp.toPx()
                drawRect(color.copy(alpha = pulse?.value ?: .64f),
                    topLeft = Offset(edge / 2, edge / 2),
                    size = Size((size.width - edge).coerceAtLeast(0f), (size.height - edge).coerceAtLeast(0f)),
                    style = Stroke(width = edge))
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
        )
        Column(
            Modifier.align(Alignment.Center).safeDrawingPadding().widthIn(max = 680.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(shown.title, color = Color.White, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge)
            val remaining = shown.expiresDay - displayDay
            Text(if (remaining == 1) "1 day left" else "$remaining days left", color = color,
                style = MaterialTheme.typography.displaySmall)
            if (deadlines.size > 1) {
                TextButton(onClick = { selectedKey = deadlines[(selectedIndex + 1) % deadlines.size].key }) {
                    Text("Deadline ${selectedIndex + 1} of ${deadlines.size} · Next")
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                simulationSpeeds.forEach { option ->
                    FilterChip(selected = option == speed, enabled = current != null,
                        modifier = Modifier.heightIn(min = 56.dp),
                        onClick = { onSpeed(option) },
                        label = { Text(if (option == 0) "Pause" else "${option}×",
                            style = MaterialTheme.typography.titleMedium) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = current != null, onClick = { current?.let(onReview) }) { Text("Review") }
                OutlinedButton(enabled = current != null, onClick = { current?.let(onAcknowledge) }) {
                    Text("Acknowledge", color = Color.White)
                }
            }
        }
    }
}

@Composable
internal fun DeadlineSettingsDialog(
    guard: DeadlineGuard,
    sound: Boolean,
    vibration: Boolean,
    reducedMotion: Boolean,
    onGuard: (DeadlineGuard) -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onReducedMotion: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(onDismissRequest = onClose, title = { Text("Deadline alerts") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DeadlineGuard.entries.forEach { option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = option == guard, onClick = { onGuard(option) })
                        Text(option.label)
                    }
                }
                listOf(
                    Triple("Sound", sound, onSound),
                    Triple("Vibration", vibration, onVibration),
                    Triple("Reduced motion", reducedMotion, onReducedMotion)
                ).forEach { (label, checked, change) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label)
                        Switch(checked, change)
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = onClose) { Text("Done") } })
}

@Composable
internal fun DeadlineAnchor(deadline: SimulationDeadline?, onReached: () -> Unit) {
    if (deadline == null) return
    val requester = remember { BringIntoViewRequester() }
    Spacer(Modifier.height(1.dp).bringIntoViewRequester(requester))
    LaunchedEffect(deadline) {
        withFrameNanos { }
        requester.bringIntoView()
        onReached()
    }
}
