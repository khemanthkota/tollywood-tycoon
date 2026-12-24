package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** The shared help list, read once from the app's own files. Null only if the file is missing. */
@Composable
internal fun rememberHelpBook(): HelpBook? {
    val assets = LocalContext.current.applicationContext.assets
    return remember { runCatching { HelpBook.parse(assets.open(HelpBook.ASSET).bufferedReader().use { it.readText() }) }.getOrNull() }
}

@Composable
private fun HelpAnswer(topic: HelpTopic) {
    var open by remember(topic) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 8.dp)) {
        Text("${if (open) "▾" else "▸"} ${topic.question}", style = MaterialTheme.typography.titleSmall)
        if (open) Text(topic.answer, Modifier.padding(start = 16.dp, top = 4.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Search box plus every question about Cinema Empire, grouped. [content] shows while the search box is empty. */
@Composable
internal fun ColumnScope.EmpireHelpAnswers(content: @Composable ColumnScope.() -> Unit) {
    val book = rememberHelpBook()
    var text by remember { mutableStateOf("") }
    if (book != null) OutlinedTextField(text, { text = it.take(60) }, singleLine = true, label = { Text("Ask about a button, building, team…") },
        modifier = Modifier.fillMaxWidth().testTag("empire-help-search"))
    if (book != null && text.isNotBlank()) {
        val found = book.search(text, "empire").take(12)
        if (found.isEmpty()) Text("No answer found. Try one word, such as “rent”, “crew” or “theater”.")
        found.forEach { HelpAnswer(it) }
        return
    }
    content()
    if (book == null) return
    book.guides["empire"]?.let { guide ->
        Text("Quick start", style = MaterialTheme.typography.titleMedium)
        guide.steps.forEachIndexed { index, step -> Text("${index + 1}. $step") }
    }
    book.game("empire").forEach { (group, topics) ->
        var open by remember(group) { mutableStateOf(false) }
        HorizontalDivider()
        Text("${if (open) "−" else "+"} $group", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth().clickable { open = !open }.testTag("help-group-$group").padding(vertical = 10.dp))
        if (open) topics.forEach { HelpAnswer(it) }
    }
}
