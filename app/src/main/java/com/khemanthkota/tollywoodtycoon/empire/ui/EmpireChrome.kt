package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp


@Composable
internal fun EmpireToolbar(
    day: Int,
    speed: Int,
    availableCash: Long,
    onSpeed: (Int) -> Unit,
    onBack: () -> Unit,
    onFinances: () -> Unit,
    onAudio: () -> Unit,
    onDeadlineSettings: () -> Unit,
    onLearning: () -> Unit,
    onHelp: () -> Unit,
    showSpeedHelp: Boolean = false,
) {
    var speedMenu by remember { mutableStateOf(false) }
    var studioMenu by remember { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = .94f)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).semantics { contentDescription = "Games" }) { Text("‹", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary) }
            Text(empireCalendarDate(day), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = onFinances, contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier.testTag("studio-cash")) {
                Text("${CineCredits.lakh(availableCash.coerceAtLeast(0))}", maxLines = 1)
            }
            Box {
                TextButton(onClick = { speedMenu = true }, contentPadding = PaddingValues(horizontal = 6.dp), modifier = Modifier.testTag("clock-speed")) {
                    Text(if (speed == 0) "Ⅱ" else "${speed}×", modifier = Modifier.semantics { contentDescription = if (speed == 0) "Paused" else "Speed ${speed} times" })
                }
                DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                    simulationSpeeds.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(if (option == 0) "Pause" else "${option}×")
                                    if (showSpeedHelp) Text(clockOptionHelp(option),
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            trailingIcon = if (speed == option) ({ Text("✓", color = MaterialTheme.colorScheme.primary) }) else null,
                            onClick = { onSpeed(option); speedMenu = false }
                        )
                    }
                }
            }
            IconButton(onClick = onHelp, modifier = Modifier.size(44.dp).semantics { contentDescription = "Help" }) {
                Text("?", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
            }
            Box {
                IconButton(onClick = { studioMenu = true }, modifier = Modifier.size(48.dp).semantics { contentDescription = "More" }) { Text("⋮", style = MaterialTheme.typography.headlineSmall) }
                DropdownMenu(expanded = studioMenu, onDismissRequest = { studioMenu = false }) {
                    DropdownMenuItem(text = { Text("Studio finances and stats") }, onClick = { studioMenu = false; onFinances() })
                    DropdownMenuItem(text = { Text("Learning center") }, onClick = { studioMenu = false; onLearning() })
                    DropdownMenuItem(text = { Text("Studio settings · Theme & audio") }, onClick = { studioMenu = false; onAudio() })
                    DropdownMenuItem(text = { Text("Deadline alerts") }, onClick = { studioMenu = false; onDeadlineSettings() })
                }
            }
        }
    }
}

@Composable
internal fun EmpireBottomNavigation(current: String, onSelect: (String) -> Unit) {
    val destinations = listOf("Studio" to "⌂", "Produce" to "▷", "Market" to "↗", "Assets" to "▣", "Career" to "★")
    val reducedMotion = LocalEmpireReducedMotion.current
    val tabFocus = remember { destinations.map { FocusRequester() } }
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = .96f)) {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            destinations.forEachIndexed { index, (name, symbol) ->
                val selected = current == name
                val interaction = remember { MutableInteractionSource() }
                val focused by interaction.collectIsFocusedAsState()
                val targetColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                val targetHighlight = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = .15f) else Color.Transparent
                val color = if (reducedMotion) targetColor else animateColorAsState(targetColor, label = "Tab text").value
                val highlight = if (reducedMotion) targetHighlight else animateColorAsState(targetHighlight, label = "Tab highlight").value
                Column(
                    // Use the same focus and click source so only the active D-pad target is outlined.
                    Modifier.weight(1f).heightIn(min = 52.dp)
                        .focusRequester(tabFocus[index]).focusProperties {
                            if (index > 0) left = tabFocus[index-1]
                            if (index < tabFocus.lastIndex) right = tabFocus[index+1]
                        }.selectable(
                        selected = selected, role = Role.Tab, interactionSource = interaction,
                        indication = LocalIndication.current, onClick = { onSelect(name) }
                    ).border(2.dp, if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                        RoundedCornerShape(8.dp)).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.background(highlight, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center) {
                        Text(symbol, color = color, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(name, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
