package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private enum class LearningMode(val title: String) {
    PRACTICE("Practice studio"), QUESTIONS("Questionnaires"), WALKTHROUGHS("Walkthroughs")
}

@Composable
internal fun EmpireLearningCenter(onClose: () -> Unit) {
    var mode by remember { mutableStateOf<LearningMode?>(null) }
    var level by remember { mutableStateOf<LearningLevel?>(null) }
    val selectedMode = mode
    val selectedLevel = level
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 640.dp).fillMaxWidth(.94f).fillMaxHeight(.92f),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedMode != null) {
                        TextButton(onClick = {
                            if (selectedLevel == null) mode = null else level = null
                        }) { Text("Back") }
                    }
                    Text(selectedMode?.title ?: "Learning center", Modifier.weight(1f).padding(start = 4.dp),
                        style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClose) { Text("Close") }
                }
                HorizontalDivider()
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        selectedMode == null -> Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Button(onClick = { mode = LearningMode.PRACTICE }, modifier = Modifier.fillMaxWidth()) {
                                Text("Practice studio")
                            }
                            Text("Make production decisions with a mock budget and compare the results.")
                            OutlinedButton(onClick = { mode = LearningMode.QUESTIONS }, modifier = Modifier.fillMaxWidth()) {
                                Text("Questionnaires")
                            }
                            Text("48 questions with feedback across three difficulty levels.")
                            OutlinedButton(onClick = { mode = LearningMode.WALKTHROUGHS }, modifier = Modifier.fillMaxWidth()) {
                                Text("Walkthroughs")
                            }
                        }
                        selectedMode == LearningMode.WALKTHROUGHS -> EmpireWalkthroughs()
                        selectedLevel == null -> Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LearningLevel.entries.forEach { choice ->
                                val detail = if (selectedMode == LearningMode.PRACTICE) {
                                    practiceScenarios.single { it.level == choice }.title
                                } else {
                                    "${learningQuestions.getValue(choice).size} questions"
                                }
                                OutlinedButton(onClick = { level = choice }, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                        Text(choice.title, style = MaterialTheme.typography.titleMedium)
                                        Text(detail, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        selectedMode == LearningMode.PRACTICE -> key(selectedLevel) {
                            LearningPractice(practiceScenarios.single { it.level == selectedLevel })
                        }
                        else -> key(selectedLevel) { LearningQuestionnaire(selectedLevel) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LearningPractice(scenario: PracticeScenario) {
    var run by remember { mutableStateOf(PracticeRun(scenario)) }
    var feedback by remember { mutableStateOf<PracticeChoice?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(run.decisions.size, feedback == null) { scroll.scrollTo(0) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(scenario.title, style = MaterialTheme.typography.headlineSmall)
        Text(scenario.goal)
        Text("Goals · Quality ${scenario.minimumQuality}+ · Reach ${scenario.minimumReach}+ · ${scenario.deadline} days or less")
        Text("Mock cash ${CineCredits.lakh(run.cash)} of ${CineCredits.lakh(scenario.budget)} · Day ${run.days}")
        Text("Quality ${run.quality}/100 · Audience reach ${run.reach}/100")
        if (run.guarantee > 0) Text("Streaming guarantee at delivery ${CineCredits.lakh(run.guarantee)}")
        HorizontalDivider()
        val response = feedback
        val step = run.currentStep
        when {
            response != null -> {
                Text(response.title, style = MaterialTheme.typography.titleMedium)
                Text(response.rationale)
                Text(response.effects(), style = MaterialTheme.typography.bodySmall)
                Button(onClick = { feedback = null }) {
                    Text(if (step == null) "See result" else "Continue")
                }
            }
            step != null -> {
                Text("Decision ${run.decisions.size + 1} of ${scenario.steps.size}", style = MaterialTheme.typography.labelLarge)
                Text(step.title, style = MaterialTheme.typography.titleMedium)
                Text(step.situation)
                run.availableChoices.forEach { choice ->
                    OutlinedButton(
                        onClick = {
                            if (feedback == null) run.select(step, choice)?.let {
                                run = it
                                feedback = choice
                            }
                        },
                        enabled = choice.cost <= run.cash,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(choice.title)
                            Text(choice.effects(), style = MaterialTheme.typography.bodySmall)
                            if (choice.cost > run.cash) Text("Over mock budget", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            else -> {
                Text(if (run.metGoal) "Goals met" else "Goals missed", style = MaterialTheme.typography.titleLarge)
                if (run.quality < scenario.minimumQuality) Text("Improve the film quality.")
                if (run.reach < scenario.minimumReach) Text("Build more audience reach.")
                if (run.days > scenario.deadline) Text("Reduce the schedule by at least ${run.days - scenario.deadline} days.")
                Button(onClick = { run = PracticeRun(scenario) }) { Text("Practice again") }
            }
        }
    }
}

private fun PracticeChoice.effects(): String = buildList {
    add(if (cost == 0) "No cost" else "${CineCredits.lakh(cost)}")
    if (quality != 0) add("${if (quality > 0) "+" else ""}$quality quality")
    if (reach != 0) add("${if (reach > 0) "+" else ""}$reach reach")
    if (days > 0) add("$days days")
    if (guarantee > 0) add("${CineCredits.lakh(guarantee)} at delivery")
}.joinToString(" · ")

@Composable
private fun LearningQuestionnaire(level: LearningLevel) {
    var attempt by remember { mutableIntStateOf(0) }
    val questions = remember(attempt) {
        learningQuestions.getValue(level).shuffled().map { question ->
            question to question.options.shuffled()
        }
    }
    var index by remember(attempt) { mutableIntStateOf(0) }
    var score by remember(attempt) { mutableIntStateOf(0) }
    var selected by remember(attempt) { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(attempt, index) { scroll.scrollTo(0) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val entry = questions.getOrNull(index)
        if (entry == null) {
            Text("${level.title} result", style = MaterialTheme.typography.headlineSmall)
            Text("$score of ${questions.size} correct")
            Button(onClick = { attempt++ }) { Text("Try again") }
        } else {
            val (question, answers) = entry
            Text("${level.title} · ${index + 1}/${questions.size}", style = MaterialTheme.typography.labelLarge)
            Text(question.prompt, style = MaterialTheme.typography.titleLarge)
            answers.forEach { answer ->
                OutlinedButton(
                    onClick = {
                        if (selected == null) {
                            selected = answer
                            if (answer == question.correct) score++
                        }
                    },
                    enabled = selected == null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(answer, Modifier.fillMaxWidth().padding(vertical = 4.dp)) }
            }
            selected?.let { answer ->
                Text(if (answer == question.correct) "Correct" else "Correct answer: ${question.correct}",
                    style = MaterialTheme.typography.titleMedium)
                if (answer != question.correct) Text("Your answer: $answer")
                Text(question.rationale)
                Button(onClick = { selected = null; index++ }) {
                    Text(if (index + 1 == questions.size) "See result" else "Next question")
                }
            }
        }
    }
}
