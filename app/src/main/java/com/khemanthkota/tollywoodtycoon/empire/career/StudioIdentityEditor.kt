package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun StudioIdentityHeader(identity: StudioIdentity) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioEmblemMark(identity, Modifier.size(42.dp))
        Column {
            Text(identity.name, style = MaterialTheme.typography.headlineSmall)
            if (identity.tagline.isNotEmpty()) {
                Text(identity.tagline, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun StudioEmblemMark(identity: StudioIdentity, modifier: Modifier = Modifier) {
    val accent = Color(identity.palette.accentArgb)
    val background = Color(identity.palette.backgroundArgb)
    Canvas(modifier) {
        val unit = size.minDimension
        val stroke = unit * .05f
        fun point(x: Float, y: Float) = Offset(unit * x, unit * y)

        drawCircle(background, unit * .5f)
        when (identity.emblem) {
            StudioEmblem.REEL -> {
                drawCircle(accent, unit * .29f, style = Stroke(stroke))
                drawCircle(accent, unit * .065f, point(.5f, .35f))
                drawCircle(accent, unit * .065f, point(.36f, .57f))
                drawCircle(accent, unit * .065f, point(.64f, .57f))
            }
            StudioEmblem.SPOTLIGHT -> {
                val beam = Path().apply {
                    moveTo(unit * .45f, unit * .3f)
                    lineTo(unit * .57f, unit * .3f)
                    lineTo(unit * .76f, unit * .7f)
                    lineTo(unit * .24f, unit * .7f)
                    close()
                }
                drawPath(beam, accent)
                drawLine(accent, point(.35f, .2f), point(.66f, .2f), stroke)
            }
            StudioEmblem.FRAME -> {
                drawRect(accent, point(.23f, .44f), Size(unit * .54f, unit * .27f), style = Stroke(stroke))
                drawLine(accent, point(.22f, .37f), point(.72f, .22f), stroke * 1.45f)
                drawLine(accent, point(.39f, .57f), point(.61f, .57f), stroke)
            }
        }
    }
}

@Composable
internal fun StudioIdentityEditor(
    identity: StudioIdentity,
    onApply: (StudioIdentity) -> Boolean,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(identity.name) }
    var tagline by remember { mutableStateOf(identity.tagline) }
    var palette by remember { mutableStateOf(identity.palette) }
    var emblem by remember { mutableStateOf(identity.emblem) }
    var failed by remember { mutableStateOf(false) }
    val draft = StudioIdentity.fromEditor(name, tagline, palette, emblem)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Studio identity") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Studio name") },
                    singleLine = true, isError = name.isBlank() || name.trim().length > StudioIdentity.MAX_NAME_LENGTH,
                    supportingText = { Text("Up to ${StudioIdentity.MAX_NAME_LENGTH} characters") }
                )
                OutlinedTextField(
                    tagline, { tagline = it }, Modifier.fillMaxWidth(), label = { Text("Tagline") },
                    singleLine = true, isError = tagline.trim().length > StudioIdentity.MAX_TAGLINE_LENGTH,
                    supportingText = { Text("Optional · up to ${StudioIdentity.MAX_TAGLINE_LENGTH} characters") }
                )
                Text("Brand colors", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioPalette.entries.forEach { option ->
                        FilterChip(palette == option, { palette = option }, { Text(option.label) })
                    }
                }
                Text("Emblem", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioEmblem.entries.forEach { option ->
                        FilterChip(emblem == option, { emblem = option }, { Text(option.label) })
                    }
                }
                StudioIdentityHeader(draft ?: identity.copy(palette = palette, emblem = emblem))
                if (failed) Text("Studio identity could not be saved.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = draft != null, onClick = {
                if (draft != null && onApply(draft)) onDismiss() else failed = true
            }) { Text("Save identity") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
