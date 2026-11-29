package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(offer.buyer, style = MaterialTheme.typography.titleMedium)
            Text("₹${offer.guaranteedLakh}L guaranteed if signed")
            Text(
                if (offer.directStreaming) "Streaming exclusivity · Pays at release"
                else "Theatrical release · payment after ${offer.theatricalWindowDays} days",
                style = MaterialTheme.typography.bodySmall
            )
            if (offer.bonusLakh > 0) {
                Text("Additional ₹${offer.bonusLakh}L if theatrical gross reaches ₹${offer.grossThresholdLakh}L", style = MaterialTheme.typography.bodySmall)
            }
            if (negotiation.isOpenOn(day)) {
                negotiation.expiresDay?.let { Text("Expires ${empireCalendarDate(it)}", style = MaterialTheme.typography.labelMedium) }
                if (!offer.directStreaming) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(14, 28, 56, 90).forEach { window ->
                            FilterChip(selected = offer.theatricalWindowDays == window,
                                onClick = { changeWindow(window) }, label = { Text("${window}d") })
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = accept) { Text("Accept") }
                    TextButton(onClick = counter) { Text("Counter +20%") }
                    TextButton(onClick = reject) { Text("Reject") }
                }
            } else Text(if (negotiation.hasExpired(day)) "Offer expired" else "Offer closed", style = MaterialTheme.typography.labelMedium)
        }
    }
}
