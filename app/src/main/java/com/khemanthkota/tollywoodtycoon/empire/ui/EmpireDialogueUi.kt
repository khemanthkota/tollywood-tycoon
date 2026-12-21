package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpireCharacterDialogue(dialogue: StudioDialogue, announce: Boolean = false) {
    Column(
        modifier = if (announce) Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            else Modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(dialogue.speaker, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(dialogue.line, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun EmpireProductionEventBrief(movie: Production, event: ProductionEvent) {
    EmpireCharacterDialogue(movie.eventDialogue(event))
}

@Composable
internal fun EmpireProductionEventReaction(movie: Production, difficulty: EconomicDifficulty) {
    val reaction = remember(movie, difficulty) { movie.eventReaction(difficulty) } ?: return
    EmpirePanel {
        Text("${reaction.speaker} · Decision recorded", style = MaterialTheme.typography.labelLarge)
        Text(reaction.decision, style = MaterialTheme.typography.bodyMedium)
        Text(reaction.effects.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
    }
}
