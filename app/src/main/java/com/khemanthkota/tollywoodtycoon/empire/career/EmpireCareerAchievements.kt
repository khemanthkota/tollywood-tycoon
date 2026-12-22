package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpireCareerAchievements(save: Save) {
    val c = save.career
    val awards = save.careerAwards()
    var open by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf("Milestones") }
    val accent = EmpireCinematicCue.AWARD.color
    EmpirePanel(Modifier.fillMaxWidth(), accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EmpireCueIcon(EmpireCinematicCue.AWARD, accent, Modifier.size(42.dp))
            Column(Modifier.weight(1f)) {
                Text("Awards & reputation", style = MaterialTheme.typography.titleMedium)
                Text("Studio milestones · ${careerMilestones.count { c.completed >= it.key }}/${careerMilestones.size}", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmpireMetric("Credibility", "${c.credibility}", EmpireLilac, Modifier.weight(1f))
            EmpireMetric("Awards earned", "${awards.count { it.earned }}/${awards.size}", EmpireMint, Modifier.weight(1f))
        }
        careerMilestones.entries.sortedBy { it.key }.firstOrNull { c.completed < it.key }?.let { next ->
            Text("Next: ${next.value} · ${c.completed}/${next.key}", style = MaterialTheme.typography.labelMedium)
            LinearProgressIndicator(progress = { (c.completed.toFloat() / next.key).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(), color = accent)
        }
        OutlinedButton(onClick = { section = "Milestones"; open = true }, modifier = Modifier.fillMaxWidth()) { Text("Career achievements") }
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text("Career achievements") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Milestones", "Awards", "Mastery").forEach { label ->
                    FilterChip(selected = label == section, onClick = { section = label }, label = { Text(label) })
                }
            }
            key(section) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (section) {
                        "Milestones" -> careerMilestones.entries.sortedBy { it.key }.forEach { (goal, label) ->
                            EmpireCareerAwardCard(CareerAwardProgress("milestone_$goal", label,
                                listOf(CareerRequirement("Films released", c.completed, goal))))
                        }
                        "Awards" -> {
                            Text("Profit and box office awards use completed theatrical runs or direct releases.", style = MaterialTheme.typography.bodySmall)
                            awards.forEach { EmpireCareerAwardCard(it) }
                        }
                        else -> EmpireGenreMastery(c.genreHits)
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } })
}

@Composable
internal fun EmpireCareerAwardCard(award: CareerAwardProgress) {
    val accent = if (award.earned) EmpireCinematicCue.AWARD.color else EmpireLilac
    EmpirePanel(Modifier.fillMaxWidth(), accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (award.earned) EmpireCueIcon(EmpireCinematicCue.AWARD, accent, Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(award.title, style = MaterialTheme.typography.titleSmall)
                Text(if (award.earned) "Earned" else "In progress", color = accent, style = MaterialTheme.typography.labelMedium)
            }
        }
        award.requirements.forEach { requirement ->
            Text("${requirement.label} · ${requirement.progress.coerceIn(0, requirement.target)}/${requirement.target}", style = MaterialTheme.typography.labelMedium)
            LinearProgressIndicator(progress = { (requirement.progress.toFloat() / requirement.target).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(), color = if (requirement.earned) EmpireMint else EmpireLilac)
        }
        if (award.id == "cinematography" || award.id == "technical")
            Text("Counts toward equipment eligibility.", style = MaterialTheme.typography.bodySmall)
    }
}
