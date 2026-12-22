package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** A bounded scrolling report with fixed navigation, so long ledgers do not hide Continue. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmpirePremiereReportDialog(
    title: String,
    onContinue: () -> Unit,
    onLibrary: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onContinue, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
            Surface(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(max = 820.dp)
                .fillMaxHeight(.94f).testTag("premiere-report"),
                color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider()
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .testTag("premiere-report-content"), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
                    HorizontalDivider()
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onLibrary) { Text("Open movie library") }
                        Button(onClick = onContinue, modifier = Modifier.testTag("premiere-continue")) { Text("Continue") }
                    }
                }
            }
        }
    }
}
