package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal val EmpireMint = Color(0xFF7FE0C0)
internal val EmpireCoral = Color(0xFFFFA19E)
internal val EmpireLilac = Color(0xFFC5B5F5)
internal val LocalEmpireReducedMotion = compositionLocalOf { false }

@Composable
internal fun EmpirePanel(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = .38f)),
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(
                palette.surfaceVariant.copy(alpha = .94f), palette.surface.copy(alpha = .96f), palette.surface.copy(alpha = .88f),
            ))).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

@Composable
internal fun EmpireSection(title: String, explanation: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
        EmpireHelpIcon(title, explanation)
    }
}

@Composable
internal fun EmpireHelpIcon(label: String, explanation: String) {
    var open by remember(label) { mutableStateOf(false) }
    IconButton(
        onClick = { open = true },
        modifier = Modifier.size(48.dp)
            .semantics { contentDescription = "About $label" },
    ) {
        Text("ⓘ", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text(label) },
        text = { Text(explanation) },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } })
}

@Composable
internal fun EmpireMetric(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 4.dp)) {
        Text(value, color = accent, style = MaterialTheme.typography.titleLarge)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun EmpireActionButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = if (LocalEmpireReducedMotion.current) null else {
        animateFloatAsState(if (pressed) .975f else 1f, label = "Primary action press")
    }
    Button(onClick = onClick, interactionSource = interaction,
        shape = RoundedCornerShape(12.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 1.dp, focusedElevation = 8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = .20f)),
        modifier = modifier.graphicsLayer { scaleX = scale?.value ?: 1f; scaleY = scaleX }) {
        Text(label)
    }
}

@Composable
internal fun EmpireGameplayAction(
    label: String,
    explanation: String,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(Modifier.weight(1f, fill = false)) {
            val compactPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            val touchTarget = Modifier.heightIn(min = 48.dp)
            if (emphasized) Button(onClick = onClick, enabled = enabled,
                modifier = touchTarget, shape = RoundedCornerShape(12.dp), contentPadding = compactPadding,
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 5.dp, pressedElevation = 1.dp, focusedElevation = 7.dp)) {
                Text(label, style = MaterialTheme.typography.labelLarge)
            } else OutlinedButton(onClick = onClick, enabled = enabled,
                modifier = touchTarget, shape = RoundedCornerShape(12.dp), contentPadding = compactPadding) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
        EmpireHelpIcon(label, explanation)
    }
}

/** Shared phase indicator for active and parked projects. Release remains pending until settlement. */
@Composable
internal fun EmpireProductionPhaseStrip(timeline: ProductionTimelineSnapshot) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("Plan", "Shoot", "Edit", "Release").forEachIndexed { index, label ->
            val accent = if (index == timeline.stage) MaterialTheme.colorScheme.primary else EmpireMint
            val progress by animateFloatAsState(timeline.phaseFraction(index),
                animationSpec = if (LocalEmpireReducedMotion.current) snap() else tween(180),
                label = "Production $label progress")
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                LinearProgressIndicator(progress = { progress },
                    modifier = Modifier.fillMaxWidth().testTag("production-phase-$index"), color = accent)
                Text(label, color = if (index == timeline.stage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}
