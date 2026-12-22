package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal enum class ProductionShortcut(val label: String, val symbol: String) {
    OTT("OTT", "▶"), RELEASE("Release", "▣"), CREW("Crew", "●"), DETAILS("Details", "ⓘ")
}

/** Actions rather than progress indicators. At 220 dp every target is over 48 dp tall. */
@Composable
internal fun EmpireProductionShortcutRail(
    openOffers: Int,
    signed: Boolean,
    onSelect: (ProductionShortcut) -> Unit,
) {
    Column(Modifier.width(72.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ProductionShortcut.entries.forEach { action ->
            val badge = if (action == ProductionShortcut.OTT) {
                if (signed) "Signed" else if (openOffers > 0) openOffers.toString() else null
            } else null
            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .testTag("production-shortcut-${action.name}")
                    .semantics {
                        contentDescription = if (action == ProductionShortcut.OTT) {
                            if (signed) "OTT rights signed" else "OTT offers, $openOffers open"
                        } else action.label
                    }
                    .clickable(role = Role.Button) { onSelect(action) },
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .7f)),
            ) {
                Column(Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(action.symbol, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Text(action.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center)
                    badge?.let { Text(it, color = EmpireMint, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                }
            }
        }
    }
}

/** A right-aligned modal keeps the active film behind the panel; the original actions own transactions. */
@Composable
internal fun EmpireProductionSidePanel(
    title: String,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val panelWidth = minOf(maxWidth * .88f, 460.dp)
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .24f))
                .clickable(onClickLabel = "Close panel", onClick = onClose))
            Surface(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(panelWidth).testTag("production-side-panel"),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .5f))) {
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = onClose, modifier = Modifier.testTag("production-panel-close")) { Text("Close") }
                    }
                    HorizontalDivider()
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
                }
            }
        }
    }
}

/** Offer amounts remain textual; select one to review its existing negotiation actions. */
@Composable
internal fun EmpireOttOfferPicker(
    offers: List<RightsNegotiation>,
    day: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    offers.forEachIndexed { index, negotiation ->
        val offer = negotiation.offer
        val open = negotiation.isOpenOn(day)
        Surface(
            modifier = Modifier.fillMaxWidth().testTag("production-ott-offer-$index")
                .selectable(selected = selected == index, role = Role.RadioButton) { onSelect(index) },
            color = if (selected == index) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(if (selected == index) 2.dp else 1.dp,
                if (selected == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected == index, onClick = null)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(offer.buyer, style = MaterialTheme.typography.titleSmall)
                    Text(CineCredits.lakh(offer.guaranteedLakh), color = if (open) EmpireMint else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleSmall)
                    Text(if (offer.directStreaming) "Streaming only" else "${offer.theatricalWindowDays}-day theatrical window",
                        style = MaterialTheme.typography.bodySmall)
                    Text(if (!open) {
                        if (negotiation.hasExpired(day)) "Offer expired" else "Offer closed"
                    } else negotiation.expiresDay?.let { "Expires ${empireCalendarDate(it)}" } ?: "Open offer",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
