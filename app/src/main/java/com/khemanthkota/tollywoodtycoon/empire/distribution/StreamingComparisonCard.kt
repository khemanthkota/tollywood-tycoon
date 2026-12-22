package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StreamingComparisonCard(
    negotiation: RightsNegotiation,
    day: Int,
    changeWindow: (Int) -> Unit,
    counter: () -> Unit,
    accept: () -> Unit,
    reject: () -> Unit
) {
    val offer = negotiation.offer
    // Changing the current quote invalidates any pending confirmation.
    var confirmAccept by remember(negotiation, negotiation.isOpenOn(day)) { mutableStateOf(false) }
    EmpirePanel(Modifier.fillMaxWidth(), accent = if (negotiation.isOpenOn(day)) EmpireMint else EmpireLilac) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(offer.buyer, style = MaterialTheme.typography.titleMedium)
            Text("${CineCredits.lakh(offer.guaranteedLakh)}", color = if (negotiation.isOpenOn(day)) EmpireMint else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineMedium)
            Text("Guaranteed if signed", style = MaterialTheme.typography.labelMedium)
            Text(
                if (offer.directStreaming) "Streaming exclusivity · Pays at release"
                else "Theatrical release · payment after ${offer.theatricalWindowDays} days",
                style = MaterialTheme.typography.bodySmall
            )
            if (offer.bonusLakh > 0) {
                Text("Additional ${CineCredits.lakh(offer.bonusLakh)} if theatrical gross reaches ${CineCredits.lakh(offer.grossThresholdLakh)}", style = MaterialTheme.typography.bodySmall)
            }
            if (negotiation.isOpenOn(day)) {
                negotiation.expiresDay?.let { Text("Expires ${empireCalendarDate(it)}", style = MaterialTheme.typography.labelMedium) }
                if (!offer.directStreaming) {
                    Text("Theatrical exclusivity window", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(14, 28, 56, 90).forEach { window ->
                            FilterChip(selected = offer.theatricalWindowDays == window,
                                onClick = { changeWindow(window) }, label = { Text("${window}d") })
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = { confirmAccept = true }, modifier = Modifier.testTag("ott-review-sign")) { Text("Accept") }
                    TextButton(onClick = counter) { Text("Counter +20%") }
                    TextButton(onClick = reject) { Text("Reject") }
                }
                if (confirmAccept) {
                    AlertDialog(
                        onDismissRequest = { confirmAccept = false },
                        title = { Text("Sign OTT agreement?") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${offer.buyer} · ${CineCredits.lakh(offer.guaranteedLakh)} guaranteed")
                                Text(if (offer.directStreaming) "Streaming only. No theatrical release. Payment at release."
                                    else "Theatrical first. Payment ${offer.theatricalWindowDays} days after release.")
                                if (offer.bonusLakh > 0) Text("Additional ${CineCredits.lakh(offer.bonusLakh)} if theatrical gross reaches ${CineCredits.lakh(offer.grossThresholdLakh)}.")
                                Text("Signing commits this film to these terms.")
                            }
                        },
                        confirmButton = {
                            Button(onClick = { confirmAccept = false; accept() },
                                modifier = Modifier.testTag("ott-confirm-sign")) { Text("Sign agreement") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmAccept = false }) { Text("Cancel") }
                        }
                    )
                }
            } else Text(if (negotiation.hasExpired(day)) "Offer expired" else "Offer closed", style = MaterialTheme.typography.labelMedium)
        }
    }
}
