package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.khemanthkota.tollywoodtycoon.R
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = .65f)),
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(
                MaterialTheme.colorScheme.surface.copy(alpha = .96f), MaterialTheme.colorScheme.background.copy(alpha = .94f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .94f),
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
    TextButton(
        onClick = { open = true },
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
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
        modifier = modifier.heightIn(min = 50.dp).graphicsLayer { scaleX = scale?.value ?: 1f; scaleY = scaleX },
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .8f))) {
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f, fill = false)) {
            if (emphasized) Button(onClick = onClick, enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17633F), contentColor = Color.White),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 5.dp, pressedElevation = 1.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .65f))) { Text(label) }
            else OutlinedButton(onClick = onClick, enabled = enabled) { Text(label) }
        }
        EmpireHelpIcon(label, explanation)
    }
}

@Composable
internal fun EmpireCampusArt(modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
        Image(painterResource(R.drawable.film_city_empire_campus), contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(15.dp)),
            contentScale = ContentScale.Crop)
    }
}
