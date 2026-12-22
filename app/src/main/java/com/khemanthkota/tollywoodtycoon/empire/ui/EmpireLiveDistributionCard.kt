package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmpireLiveDistributionCard(
    film: FilmResult, gameDay: Int, availableCash: Long,
    onDistribution: (DistributionAction) -> Unit,
    onPrice: (Price) -> Unit,
) {
    val run = film.exhibition?.takeUnless { it.complete } ?: return
    val distribution = run.distribution ?: return
    val track = run.track
    val delivery = run.latestDelivery()
    val circuit = track != null
    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireMint) {
        Text("Manage theatrical release", style = MaterialTheme.typography.titleMedium)
        Text("Day ${run.daysCollected}/${ExhibitionRun.DURATION} · ${CineCredits.lakh(film.gross)} gross",
            style = MaterialTheme.typography.labelMedium)
        if (delivery == null) {
            Text(if (run.daysCollected == 0) "Awaiting first settlement" else "Screen delivery unavailable",
                style = MaterialTheme.typography.bodySmall)
        } else {
            Text("Latest settled day", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireMetric("Screens", "${delivery.screens}", EmpireMint, Modifier.weight(1f))
                delivery.tickets?.let {
                    EmpireMetric("Tickets", "%,d".format(it), EmpireLilac, Modifier.weight(1f))
                }
            }
            if (delivery.shows != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmpireMetric("Shows", "%,d".format(delivery.shows), EmpireLilac, Modifier.weight(1f))
                    EmpireMetric("Seat occupancy", delivery.occupancyPercent?.let { "$it%" } ?: "—",
                        EmpireMint, Modifier.weight(1f))
                }
            }
        }
        HorizontalDivider()
        Text("Public distribution", style = MaterialTheme.typography.titleSmall)
        Text(if (circuit) "Screen cap · ${distribution.requestedPublicScreens}%"
            else "Requested screens · ${distribution.requestedPublicScreens}",
            style = MaterialTheme.typography.titleMedium)
        Text(if (circuit) "Maximum share of market screens to request. Actual allocation depends on demand and availability."
            else "Requested public screens are shared with other releases.",
            style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f), enabled = distribution.requestedPublicScreens > 0,
                onClick = { onDistribution(DistributionAction.DROP_SCREENS) }) {
                Text(if (circuit) "−10 pts" else "−10 screens")
            }
            OutlinedButton(modifier = Modifier.weight(1f), enabled = distribution.requestedPublicScreens < 100,
                onClick = { onDistribution(DistributionAction.ADD_SCREENS) }) {
                Text(if (circuit) "+10 pts" else "+10 screens")
            }
        }
        if (track != null) {
            HorizontalDivider()
            Text("Ticket pricing", style = MaterialTheme.typography.titleSmall)
            Text("Next shows · ${track.plan.price(track.age)}", style = MaterialTheme.typography.bodyMedium)
            Text("Choose the price level for all remaining shows. Ticket prices vary by market and day.",
                style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Price.entries.forEach { price ->
                    FilterChip(selected = track.plan.opening == price && track.plan.later == price,
                        onClick = { onPrice(price) }, label = { Text(price.name) })
                }
            }
        }
        HorizontalDivider()
        Text("Marketing", style = MaterialTheme.typography.titleSmall)
        val promotionLive = (distribution.promotionThrough ?: -1) > gameDay
        val enoughDays = ExhibitionRun.DURATION - run.daysCollected >= LiveDistribution.PROMOTION_DAYS
        val enoughCash = availableCash >= LiveDistribution.PROMOTION_COST
        Text(when {
            promotionLive -> "Campaign active through ${empireCalendarDate(distribution.promotionThrough ?: gameDay)}"
            !enoughDays -> "Not enough theatrical days remaining"
            !enoughCash -> "Insufficient spendable cash"
            else -> "Increase exposure for ${LiveDistribution.PROMOTION_DAYS} days. Returns are not guaranteed."
        }, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(enabled = !promotionLive && enoughDays && enoughCash,
            onClick = { onDistribution(DistributionAction.PROMOTE) }) {
            Text(if (promotionLive) "Promotion running" else "Promote · ${CineCredits.lakh(LiveDistribution.PROMOTION_COST)}")
        }
        val canAdjustOwned = gameDay.toLong() - film.actualReleaseDay in 0L until
            (LiveDistribution.STUDIO_BOOKING_DAYS - 1).toLong()
        if (distribution.openingStudioScreens > 0 && canAdjustOwned) {
            HorizontalDivider()
            Text("Studio screens tomorrow · ${distribution.requestedStudioScreens} of ${distribution.openingStudioScreens}")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EmpireGameplayAction("Release studio screen", "Free one private screen from tomorrow.",
                    enabled = distribution.requestedStudioScreens > 0) { onDistribution(DistributionAction.DROP_STUDIO_SCREEN) }
                EmpireGameplayAction("Request studio screen", "Request one of the original private slots from tomorrow; capacity is shared.",
                    enabled = distribution.requestedStudioScreens < distribution.openingStudioScreens) { onDistribution(DistributionAction.ADD_STUDIO_SCREEN) }
            }
        }
    }
}
