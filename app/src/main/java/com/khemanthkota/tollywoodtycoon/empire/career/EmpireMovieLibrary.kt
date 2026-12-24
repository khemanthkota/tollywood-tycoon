package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private const val filmPageSize = 4

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmpireMovieLibrary(
    history: List<FilmResult>,
    pendingPayments: List<StreamingPayment>,
    gameDay: Int,
    deadline: SimulationDeadline?,
    onDeadlineReached: () -> Unit,
    availableCash: Long,
    difficulty: EconomicDifficulty,
    onDistribution: (Int, DistributionAction) -> Unit,
    onPrice: (Int, Price) -> Unit,
    onLooks: (Int, Map<Talent, PhotoLook>) -> Unit,
    onStyle: (Int, PosterStyle?) -> Unit,
    offers: @Composable (Int, FilmResult) -> Unit,
) {
    EmpireSection("Movie library", "Follow collections during a theatrical run. The commercial result uses return on film cost once the run closes. Production quality is tracked separately.")
    if (history.isEmpty()) {
        Text("Released films will appear here.")
        return
    }
    var genre by remember { mutableStateOf<Genre?>(null) }
    var outcome by remember { mutableStateOf<FilmCommercialOutcome?>(null) }
    var order by remember { mutableStateOf(MovieLibraryOrder.RECENT) }
    var page by remember { mutableIntStateOf(0) }
    var offersIndex by remember { mutableStateOf<Int?>(null) }
    var archiveIndex by remember { mutableStateOf<Int?>(null) }
    val finances = remember(history, pendingPayments) { FilmProfitAndLoss.forHistory(history, pendingPayments) }
    val finishedFilms = history.count { it.exhibition?.complete != false }
    val hits = history.count { it.exhibition?.complete != false && it.commercialOutcome?.isHit == true }
    val portfolioProfit = finances.sumOf { it.profitAfterRights }
    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireMint) {
        Text("Released films", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmpireMetric("Completed releases", "$finishedFilms", EmpireLilac, Modifier.weight(1f))
            EmpireMetric("Hits", "$hits", EmpireMint, Modifier.weight(1f))
        }
        Text("Recognized portfolio result", style = MaterialTheme.typography.labelMedium)
        Text("${CineCredits.lakh(portfolioProfit)}", color = if (portfolioProfit < 0) EmpireCoral else EmpireMint,
            style = MaterialTheme.typography.headlineSmall)
        if (finishedFilms < history.size) Text("Includes theatrical runs still in progress.", style = MaterialTheme.typography.bodySmall)
    }
    EmpireFilmArchive(history) { archiveIndex = it }
    archiveIndex?.let { index ->
        history.getOrNull(index)?.let { film ->
            FilmLibraryFinances(film, finances[index], difficulty) { archiveIndex = null }
        }
    }
    val visibleFilms = remember(history, genre, order, outcome) { orderedMovieIndices(history, genre, order, outcome) }
    val lastPage = (visibleFilms.size - 1).coerceAtLeast(0) / filmPageSize
    val displayPage = page.coerceAtMost(lastPage)

    LaunchedEffect(deadline?.key) {
        val filmIndex = deadline?.filmIndex ?: return@LaunchedEffect
        val film = history.getOrNull(filmIndex) ?: return@LaunchedEffect
        genre = null
        outcome = null
        order = MovieLibraryOrder.RECENT
        page = orderedMovieIndices(history, null, MovieLibraryOrder.RECENT).indexOf(filmIndex) / filmPageSize
        offersIndex = filmIndex.takeIf { PostReleaseStreaming.openRound(film, gameDay) != null }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LibraryMenu(genre?.name?.let(::performanceLabel) ?: "All genres",
            listOf(null) + Genre.entries, { it?.name?.let(::performanceLabel) ?: "All genres" }) { selected ->
            genre = selected
            page = 0
        }
        LibraryMenu(outcome?.label ?: "All results",
            listOf(null) + FilmCommercialOutcome.entries, { it?.label ?: "All results" }) { selected ->
            outcome = selected
            page = 0
        }
        LibraryMenu(order.label, MovieLibraryOrder.entries.filter {
            difficulty != EconomicDifficulty.EXPERT || it != MovieLibraryOrder.QUALITY
        }, MovieLibraryOrder::label) { selected ->
            order = selected
            page = 0
        }
    }
    Text("${visibleFilms.size} of ${history.size} films", style = MaterialTheme.typography.labelMedium)
    if (visibleFilms.isEmpty()) Text("No films match these filters.")
    visibleFilms.drop(displayPage * filmPageSize).take(filmPageSize).forEach { index ->
        key(index) {
            DeadlineAnchor(deadline?.takeIf { it.filmIndex == index }, onDeadlineReached)
            val film = history[index]
            val openOffers = PostReleaseStreaming.openRound(film, gameDay) != null
            MovieLibraryCard(film, finances[index], openOffers, difficulty, index == visibleFilms.getOrNull(displayPage * filmPageSize), { onLooks(index, it) }, { onStyle(index, it) }) { offersIndex = index }
            EmpireLiveDistributionCard(film, gameDay, availableCash,
                onDistribution = { onDistribution(index, it) },
                onPrice = { onPrice(index, it) })
            if (openOffers && offersIndex == index) AlertDialog(
                onDismissRequest = { offersIndex = null },
                title = { Text("OTT offers · ${film.title}") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        offers(index, film)
                    }
                },
                confirmButton = { TextButton(onClick = { offersIndex = null }) { Text("Close") } }
            )
        }
    }
    if (lastPage > 0) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = displayPage > 0, onClick = { page = displayPage - 1 }) { Text("Previous films") }
            Text("${displayPage + 1} of ${lastPage + 1}")
            TextButton(enabled = displayPage < lastPage, onClick = { page = displayPage + 1 }) { Text("Next films") }
        }
    }
}

@Composable
private fun <T> LibraryMenu(label: String, items: List<T>, name: (T) -> String, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(text = { Text(name(item)) }, onClick = {
                    onSelect(item)
                    expanded = false
                })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovieLibraryCard(film: FilmResult, finances: FilmProfitAndLoss, hasOffers: Boolean, difficulty: EconomicDifficulty, showOpeningChart: Boolean, onLooks: (Map<Talent, PhotoLook>) -> Unit, onStyle: (PosterStyle?) -> Unit, onOpenOffers: () -> Unit) {
    var showFinances by remember { mutableStateOf(false) }
    var showDecisions by remember { mutableStateOf(false) }
    EmpirePanel(Modifier.fillMaxWidth(), EmpireLilac) {
            EmpirePremierePoster(film, onLooks, onStyle)
            val release = film.actualReleaseDay.takeIf { it >= 0 }?.let(::empireCalendarDate) ?: "Release date unavailable"
            Text(listOfNotNull(film.genre?.name?.let(::performanceLabel), release).joinToString(" · "),
                style = MaterialTheme.typography.labelLarge)
            val liveRun = film.exhibition?.takeUnless { it.complete }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireMetric("Theatrical gross", CineCredits.lakh(finances.theatricalGross), EmpireLilac, Modifier.weight(1f))
                EmpireMetric("Recognized rights", CineCredits.lakh(finances.recognizedRights), EmpireMint, Modifier.weight(1f))
            }
            if (showOpeningChart) EmpireOpeningPerformanceChart(film)
            if (liveRun != null) {
                Text("Theatrical run · Day ${liveRun.daysCollected}/${ExhibitionRun.DURATION}",
                    style = MaterialTheme.typography.titleSmall)
                LinearProgressIndicator(progress = { (liveRun.daysCollected.toFloat() / ExhibitionRun.DURATION).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(), color = EmpireLilac)
                Text("Studio result to date ${CineCredits.lakh(finances.profitAfterRights)}",
                    color = if (finances.profitAfterRights < 0) EmpireCoral else EmpireMint,
                    style = MaterialTheme.typography.titleMedium)
            } else {
                Text("Commercial result · ${film.commercialOutcome?.label ?: "Unavailable"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (film.commercialOutcome?.isHit == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                val result = if (finances.profitAfterRights < 0) {
                    "Loss ${CineCredits.lakh(-finances.profitAfterRights)}"
                } else if (finances.profitAfterRights == 0L) "Break-even" else "Profit ${CineCredits.lakh(finances.profitAfterRights)}"
                Text(result + (finances.roiAfterRightsPercent?.let { " · $it% ROI" } ?: ""),
                    color = if (finances.profitAfterRights < 0) EmpireCoral else EmpireMint,
                    style = MaterialTheme.typography.titleMedium)
            }
            difficulty.planningRating(film.quality)?.let { Text("Production · $it") }
            film.performance?.takeIf { !it.directStreaming && film.exhibition?.complete != false }?.audienceResponse?.let {
                Text("Audience word of mouth · ${performanceLabel(it)}")
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { showFinances = true }) { Text("Performance and finances") }
                if (film.productionDecisions.isNotEmpty()) {
                    TextButton(onClick = { showDecisions = true }) { Text("Production decisions (${film.productionDecisions.size})") }
                }
                if (hasOffers) OutlinedButton(onClick = onOpenOffers) { Text("OTT offers") }
            }
    }
    if (showDecisions) ProductionDecisionHistory(film, difficulty) { showDecisions = false }
    if (showFinances) {
        FilmLibraryFinances(film, finances, difficulty) { showFinances = false }
    }
}

@Composable
private fun FilmLibraryFinances(film: FilmResult, finances: FilmProfitAndLoss, difficulty: EconomicDifficulty, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("${film.title} performance") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireOpeningPerformanceChart(film)
                FilmShowcaseFinances(film, finances)
                FilmPerformanceSummary(film, finances, difficulty)
                HorizontalDivider()
                Text("Theatrical gross ${CineCredits.lakh(finances.theatricalGross)}")
                Text("Studio share of box office ${CineCredits.lakh(finances.studioBoxOfficeShare)}")
                Text("Recognized OTT and rights ${CineCredits.lakh(finances.recognizedRights)}")
                Text("Total recognized revenue ${CineCredits.lakh(finances.recognizedRevenue)}")
                Text("Production cost ${CineCredits.lakh(finances.productionCost)}")
                val invoice = film.performance?.costItems.orEmpty().filterValues { it != 0 }
                if (invoice.isNotEmpty()) {
                    var showInvoice by remember(film.title, film.actualReleaseDay) { mutableStateOf(false) }
                    TextButton(onClick = { showInvoice = !showInvoice }) {
                        Text(if (showInvoice) "Hide production invoice" else "Show production invoice")
                    }
                    if (showInvoice) invoice.forEach { (item, cost) ->
                        Text("$item · ${CineCredits.lakh(cost)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (finances.prepaidStoryRights > 0) {
                    Text("Story rights paid earlier · ${CineCredits.lakh(finances.prepaidStoryRights)}")
                    Text("Total movie cost including rights · ${CineCredits.lakh(finances.fullCost)}")
                    Text("Result including rights · ${CineCredits.lakh(finances.profitAfterRights)}")
                    finances.roiAfterRightsPercent?.let { Text("Return including rights · $it%") }
                }
                Text("Recognized operating profit/loss ${CineCredits.lakh(finances.recognizedProfit)}")
                finances.roiPercent?.let { Text("Return on production cost $it%") }
                EmpireInfo("Revenue and ROI", "During a theatrical run these figures reflect collections to date. The commercial result uses recognized profit as a share of production cost after the run closes.")
                HorizontalDivider()
                val outstanding = finances.outstandingRights
                if (outstanding == null) {
                    Text("Cash breakdown unavailable for films with overlapping payment records. See upcoming streaming payments.")
                } else {
                    Text("Outstanding rights payments ${CineCredits.lakh(outstanding)}")
                    Text("Revenue collected ${CineCredits.lakh(finances.collectedRevenue)}")
                    Text("Cash net after production cost ${CineCredits.lakh(finances.collectedNet)}")
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

@Composable
private fun FilmShowcaseFinances(film: FilmResult, finances: FilmProfitAndLoss) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EmpireMetric("Studio revenue", "${CineCredits.lakh(finances.recognizedRevenue)}", EmpireMint, Modifier.weight(1f))
        EmpireMetric("Total cost", "${CineCredits.lakh(finances.fullCost)}", EmpireLilac, Modifier.weight(1f))
    }
    film.performance?.let { info ->
        val largest = maxOf(info.originalApprovedBudget.toLong(), info.approvedBudget.toLong(), finances.fullCost, 1L)
        Text("Original target · ${CineCredits.lakh(info.originalApprovedBudget)}")
        LinearProgressIndicator(progress = { info.originalApprovedBudget.toFloat() / largest }, modifier = Modifier.fillMaxWidth())
        if (info.originalApprovedBudget != info.approvedBudget) Text("Revised target · ${CineCredits.lakh(info.approvedBudget)}")
        Text("Movie cost · ${CineCredits.lakh(finances.fullCost)}")
        LinearProgressIndicator(progress = { finances.fullCost.toFloat() / largest }, modifier = Modifier.fillMaxWidth())
    }
    val run = film.exhibition ?: return
    val daily = run.recordedDailyGross
    if (daily.isEmpty()) return
    val max = daily.maxOrNull()?.coerceAtLeast(1) ?: 1
    Text("Daily box office · Days ${run.daysCollected - daily.size + 1}–${run.daysCollected}")
    Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
        daily.forEach { gross ->
            Box(Modifier.weight(1f).height((44f * gross / max).coerceAtLeast(1f).dp)
                .background(MaterialTheme.colorScheme.primary))
        }
    }
    Text("Latest day ${CineCredits.lakh(daily.last())} · Highest recorded day ${CineCredits.lakh(daily.maxOrNull())}",
        style = MaterialTheme.typography.bodySmall)
}
