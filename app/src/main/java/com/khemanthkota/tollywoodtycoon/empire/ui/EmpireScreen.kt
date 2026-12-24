package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.launch
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.core.content.edit
import org.json.JSONArray

internal fun productionFundsAvailable(cash: Int, budget: Int, payroll: Int, craft: Int = 0, contingency: Int = 0): Long =
    cash.toLong() - budget - payroll - craft - contingency

private data class PremiereResult(
    val film: FilmResult,
    val pendingOttPayment: StreamingPayment?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmpireScreen(onBack: () -> Unit, modifier: Modifier = Modifier) = EmpireCareerGame(onBack, modifier)

@Composable
internal fun EmpireCareerGame(onBack: () -> Unit, modifier: Modifier, slot: String = "legacy", showSetup: Boolean = false, onGames: () -> Unit = onBack) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store = remember(context, slot) { CareerStore(context, slot) }
    val audio = remember { EmpireAudio() }
    val audioPrefs = remember { context.getSharedPreferences("empire_audio", Context.MODE_PRIVATE) }
    var musicVolume by remember { mutableFloatStateOf(audioPrefs.getFloat("music", .25f)) }
    var effectsVolume by remember { mutableFloatStateOf(audioPrefs.getFloat("effects", .45f)) }
    var ambienceVolume by remember { mutableFloatStateOf(audioPrefs.getFloat("ambience", .18f)) }
    var audioSettings by remember { mutableStateOf(false) }
    var visualTheme by remember { mutableStateOf(EmpireVisualTheme.entries.firstOrNull {
        it.name == audioPrefs.getString("visualTheme", "")
    } ?: EmpireVisualTheme.CINEMATIC) }
    var foreground by remember { mutableStateOf(true) }
    var confirmationHaptics by remember { mutableStateOf(audioPrefs.getBoolean("confirmationHaptics", false)) }
    var cinematicCue by remember { mutableStateOf<EmpireCueEvent?>(null) }
    val haptic = LocalHapticFeedback.current
    fun showCinematicCue(cue: EmpireCinematicCue, withSound: Boolean = true) {
        if (!foreground) return
        cinematicCue = EmpireCueEvent(cue)
        if (confirmationHaptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!withSound || effectsVolume <= 0f) return
        when (cue) {
            EmpireCinematicCue.GREENLIGHT -> audio.event("clapper")
            EmpireCinematicCue.BLOCKBUSTER, EmpireCinematicCue.AWARD -> audio.event("applause")
            EmpireCinematicCue.OTT, EmpireCinematicCue.LOAN -> audio.event("purchase")
            else -> audio.cue()
        }
    }
    DisposableEffect(audio, context) {
        val owner = context as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when(event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> { foreground = false; cinematicCue = null; audio.pause() }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> { foreground = true; audio.resume() }
                else -> Unit
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer); audio.release() }
    }
    LaunchedEffect(musicVolume, effectsVolume, ambienceVolume) {
        audio.musicVolume = musicVolume
        audio.effectsVolume = effectsVolume
        audio.ambienceVolume = ambienceVolume
        audioPrefs.edit {
            putFloat("music", musicVolume)
            putFloat("effects", effectsVolume)
            putFloat("ambience", ambienceVolume)
        }
    }
    val loaded = remember { runCatching { store.load() } }
    var save by remember { mutableStateOf(loaded.getOrNull() ?: Save()) }
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(Genre.ACTION) }
    var selectedScript by remember { mutableStateOf<StoryScript?>(null) }
    var originalSelected by remember { mutableStateOf(false) }
    var originalPremise by remember { mutableStateOf("") }
    var originalScope by remember { mutableStateOf<StoryProductionScope?>(null) }
    var showScripts by remember { mutableStateOf(false) }
    var learningOpen by remember { mutableStateOf(false) }
    var secondaryGenres by remember { mutableStateOf(emptyList<StoryGenre>()) }
    var scale by remember { mutableStateOf(ProductionScale.INDEPENDENT) }
    var genrePopup by remember { mutableStateOf(false) }
    var cast by remember { mutableStateOf(Talent.NEWCOMER) }
    var leadActress by remember { mutableStateOf(Talent.SRAVYA_GUMMADI) }
    var supportingSelection by remember { mutableStateOf<Map<SupportingRole, Talent>>(emptyMap()) }
    fun selectLead(talent: Talent) {
        if (talent == cast || talent == leadActress) return
        when (talent.role) {
            LeadRole.ACTOR -> cast = talent
            LeadRole.ACTRESS -> leadActress = talent
        }
        supportingSelection = supportingSelection.filterValues { it != talent }
        showCinematicCue(EmpireCinematicCue.CASTING)
    }
    var director by remember { mutableStateOf(Director.DEBUT) }
    var creativeControl by remember { mutableStateOf(DirectorCreativeControl.SHARED) }
    var budget by remember { mutableStateOf("200") }
    var pending by remember { mutableStateOf<Production?>(save.pending) }
    var error by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Studio") }
    val guidancePrefs = remember { context.getSharedPreferences("empire_guidance", Context.MODE_PRIVATE) }
    var guidedMode by remember(slot) { mutableStateOf(guidancePrefs.getBoolean(slot, save.career.difficulty != EconomicDifficulty.EXPERT)) }

    var showCraftStaff by remember { mutableStateOf(false) }
    var campusBuilding by remember { mutableStateOf<EmpireCampusBuilding?>(null) }
    var campusCraft by remember { mutableStateOf<FilmCraft?>(null) }
    var showCraftLessons by remember { mutableStateOf(false) }
    fun chooseScript(script: StoryScript) {
        if (save.activeAdaptation(script) != null) return
        selectedScript = script
        originalSelected = false
        genre = script.genre
        if (title.isBlank()) title = script.title
        showScripts = false
        tab = "Produce"
    }
    var selectedCelebrity by remember { mutableStateOf<CelebrityProfile?>(null) }
    var resultPopup by remember { mutableStateOf<PremiereResult?>(null) }
    LaunchedEffect(tab, foreground, resultPopup, pending, save.stage, save.response) {
        if (foreground) audio.scene(when {
            resultPopup != null -> if (resultPopup?.film?.exhibition?.complete == false ||
                (resultPopup?.film?.profit ?: 0) > 0) "Premiere" else "Crisis"
            pending?.event == true && save.stage == 1 && save.response == null && tab == "Produce" -> "Crisis"
            else -> tab
        })
    }
    var clockSpeed by remember { mutableIntStateOf(0) }
    fun openCraftStaff() {
        clockSpeed = 0
        campusBuilding = null
        campusCraft = null
        showCraftStaff = true
    }
    fun openCampusBuilding(building: EmpireCampusBuilding) {
        clockSpeed = 0
        campusBuilding = building
        campusCraft = null
        showCraftStaff = true
    }
    var posterLooks by remember { mutableStateOf<Map<Talent, PhotoLook>>(emptyMap()) }
    var posterStyle by remember { mutableStateOf<PosterStyle?>(null) }
    fun changePosterStyle(index: Int, style: PosterStyle?) {
        val updated = save.withPosterStyle(index, style) ?: return
        if (store.write(updated, reason = "Poster style")) save = updated else error = "Save failed."
    }
    fun changePosterLooks(index: Int, looks: Map<Talent, PhotoLook>) {
        val updated = save.withPosterLooks(index, looks) ?: return
        if (store.write(updated, reason = "Poster photos")) save = updated else error = "Save failed."
    }
    var showResearch by remember { mutableStateOf(false) }
    fun collectStudioRent() {
        val collected = save.collectRent() ?: return
        val amount = collected.career.cash - save.career.cash
        if (store.write(collected, reason = "Bonus rent collected")) {
            save = collected
            android.widget.Toast.makeText(context, "Bonus rent: +${CineCredits.lakh(amount)}", android.widget.Toast.LENGTH_SHORT).show()
        } else error = "Save failed."
    }
    var studioPrototypeScene by remember { mutableStateOf<StudioScene?>(null) }
    var studioLighting by rememberSaveable { mutableStateOf(CampusLighting.DAY) }
    fun openCampusCraft(craft: FilmCraft) {
        clockSpeed = 0
        campusBuilding = EmpireCampusBuilding.entries.firstOrNull { craft in it.crafts }
        campusCraft = craft
        showCraftStaff = true
    }
    fun enterCampusInterior(craft: FilmCraft) {
        val room = campusInteriorDestination(craft, save.craftAssets)
        if (room == null) { openCampusCraft(craft); return }
        clockSpeed = 0
        studioPrototypeScene = room
    }
    var ottDialogSeed by remember { mutableStateOf<Int?>(null) }
    var deadlineJump by remember { mutableStateOf<SimulationDeadline?>(null) }
    var deadlineSettingsOpen by remember { mutableStateOf(false) }
    val deadlinePrefs = remember { context.getSharedPreferences("empire_deadlines", Context.MODE_PRIVATE) }
    var guard by remember { mutableStateOf(DeadlineGuard.entries.firstOrNull {
        it.name == deadlinePrefs.getString("guard", "")
    } ?: DeadlineGuard.PAUSE) }
    var deadlineSound by remember { mutableStateOf(deadlinePrefs.getBoolean("sound", false)) }
    var deadlineVibration by remember { mutableStateOf(deadlinePrefs.getBoolean("vibration", false)) }
    var deadlineReducedMotion by remember { mutableStateOf(deadlinePrefs.getBoolean("reducedMotion", false)) }
    var acknowledgedDeadlines by remember { mutableStateOf(emptySet<String>()) }
    var overriddenDeadlines by remember { mutableStateOf(emptySet<String>()) }
    fun activeDeadlines(state: Save): List<SimulationDeadline> =
        state.simulationDeadlines().filter { it.token(state.gameDay) !in acknowledgedDeadlines }
    fun effectiveSpeed(state: Save): Int = guardedSimulationSpeed(clockSpeed, guard,
        activeDeadlines(state).any {
            it.urgency(state.gameDay) == DeadlineUrgency.CRITICAL && it.token(state.gameDay) !in overriddenDeadlines
        })
    val visibleDeadlines = remember(save, acknowledgedDeadlines) { activeDeadlines(save) }
    val simulationSpeed = effectiveSpeed(save)
    val pausedDeadline = visibleDeadlines.firstOrNull { deadline ->
        guard == DeadlineGuard.PAUSE && deadline.urgency(save.gameDay) == DeadlineUrgency.CRITICAL &&
            deadline.token(save.gameDay) !in overriddenDeadlines
    }
    val firstDeadline = visibleDeadlines.firstOrNull()?.token(save.gameDay)
    LaunchedEffect(firstDeadline, foreground) {
        if (firstDeadline != null && foreground && !save.hasBlockingProductionEvent()) {
            if (deadlineSound) audio.cue()
            if (deadlineVibration) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    fun chooseDeadlineSpeed(speed: Int) {
        overriddenDeadlines = visibleDeadlines.map { it.token(save.gameDay) }.toSet()
        clockSpeed = speed
    }
    fun acknowledgeDeadline(deadline: SimulationDeadline) {
        if (simulationSpeed < clockSpeed) clockSpeed = simulationSpeed
        val liveTokens = save.simulationDeadlines().map { it.token(save.gameDay) }.toSet()
        acknowledgedDeadlines = (acknowledgedDeadlines intersect liveTokens) + deadline.token(save.gameDay)
    }
    fun activateSlot(slot: ProductionSlot): Boolean {
        val current = save.pending
        val remaining = save.slots.movies.filterNot { it.id == slot.id }
        val parked = if (current == null) remaining else remaining + ProductionSlot(
            java.util.UUID.randomUUID().toString(), current, save.stage, save.response, save.crafts,
            save.releaseDay, save.stageReadyDay, save.ottDeal, save.ottOffers
        )
        val updated = save.copy(slots = ProductionSlots(parked), pending = slot.production, stage = slot.stage,
            response = slot.response, crafts = slot.crafts, releaseDay = slot.releaseDay,
            stageReadyDay = slot.stageReadyDay, ottDeal = slot.ottDeal, ottOffers = slot.ottOffers)
        if (!store.write(updated)) { error = "Save failed."; return false }
        save = updated
        pending = slot.production
        error = ""
        return true
    }
    fun reviewDeadline(deadline: SimulationDeadline) {
        clockSpeed = 0
        acknowledgeDeadline(deadline)
        when (deadline.destination) {
            DeadlineDestination.OTT -> {
                val slot = deadline.slotId?.let { id -> save.slots.movies.firstOrNull { it.id == id } }
                if (slot == null || activateSlot(slot)) {
                    tab = "Produce"
                    ottDialogSeed = save.pending?.seed
                }
            }
            DeadlineDestination.LIBRARY -> { tab = "Career"; deadlineJump = deadline }
            DeadlineDestination.CONTRACTS -> {
                val agreement = save.contracts.firstOrNull { "contract:${it.id}" == deadline.key }
                selectedCelebrity = Talent.entries.firstOrNull { it.name == agreement?.talent }?.profile()
                if (selectedCelebrity == null) { tab = "Career"; deadlineJump = deadline }
            }
            DeadlineDestination.ASSETS -> { tab = "Assets"; deadlineJump = deadline }
        }
    }

    val queuedEvent = save.pending?.let { movie -> movie.eventLedger.pendingId?.let(EmpireEventCatalog::find)?.quotedFor(movie.plan) }
    LaunchedEffect(save.pending, save.stage, save.gameDay, save.stageReadyDay, save.releaseDay) {
        val movie = save.pending ?: return@LaunchedEffect
        val event = ProductionEventSchedule.due(save.stage, movie, save.gameDay, save.stageReadyDay, save.releaseDay)
            ?: return@LaunchedEffect
        val updated = save.copy(pending = movie.copy(eventLedger = movie.eventLedger.queue(event)))
        if (store.write(updated)) { save = updated; pending = updated.pending; tab = "Produce" }
        else { clockSpeed = 0; error = "Event save failed." }
    }
    val incidentPending = queuedEvent != null || save.hasBlockingProductionEvent()
    LaunchedEffect(incidentPending) {
        if (incidentPending) tab = "Produce"
    }
    LaunchedEffect(simulationSpeed, foreground, incidentPending, learningOpen) {
        while (simulationSpeed > 0 && foreground && loaded.isSuccess && !incidentPending && !learningOpen) {
            kotlinx.coroutines.delay(4000L / simulationSpeed)
            if (effectiveSpeed(save) != simulationSpeed) break
            val daily = save.settleStudioDay(save.gameDay + 1) ?: break
            val before = save
            if (store.writeFinancialTransition(before, daily.save, daily.cashMovements)) {
                save = daily.save
                val rentalIncome = daily.cashMovements.filter { it.first == "Automatic asset rentals" }.sumOf { it.second }
                if (rentalIncome > 0) android.widget.Toast.makeText(context, "Studio rental income: +${CineCredits.lakh(rentalIncome)}", android.widget.Toast.LENGTH_SHORT).show()
                val completedRuns = before.history.indices.mapNotNull { index ->
                    save.history[index].takeIf {
                        before.history[index].exhibition?.complete == false && it.exhibition?.complete == true
                    }
                }
                if (completedRuns.any { it.isBlockbuster() }) showCinematicCue(EmpireCinematicCue.BLOCKBUSTER)
                else if (save.hasNewCareerAward(before)) showCinematicCue(EmpireCinematicCue.AWARD)
                if (guidedMode && resultPopup == null && !save.hasBlockingProductionEvent()) {
                    completedRuns.firstOrNull()?.let { resultPopup = PremiereResult(it, null) }
                }
            } else { clockSpeed = 0; error = "Clock save failed." }
        }
    }
    val stages = listOf("Pre-production", "Principal photography", "Post-production", "Premiere")
    val c = save.career
    val generation = remember(save.gameDay, save.rosterSeed) { save.generationalRoster() }
    val castRoster = generation.performers.filter { save.talentRoster.isAvailable(it, c.completed) }
    val directorRoster = generation.directors.filter { it.requiredFilms <= c.completed }
    val reserves = save.productionReserves()
    val monthlyPayroll = reserves.payroll
    val otherMovieReserve = reserves.parkedFilms
    val productionCash = reserves.cash
    val studioSpendingCash = productionCash.toLong() - monthlyPayroll - save.activeCommitment()
    val productionDecisionCash = (c.cash.toLong() - save.activeCommitment() - otherMovieReserve)
        .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()

    val incidentCost = queuedEvent?.choices?.minOf { it.cost } ?: 0
    val blockedIncident = incidentCost > productionDecisionCash
    val fundingRecovery = save.productionFundingGap() > 0 || blockedIncident
    val productionBooked = save.pending != null || save.slots.movies.isNotEmpty()

    @Composable
    fun ProductionBridge(additionalCost: Long = 0) {
        val quote = save.bridgeLoan("preview", additionalCost)?.loans?.last() ?: return
        OutlinedButton(onClick = {
            val ledger = save.bridgeLoan(java.util.UUID.randomUUID().toString(), additionalCost)
            if (ledger != null) {
                val updated = save.copy(career = save.career.copy(cash = ledger.cash), loans = ledger.loans)
                if (store.write(updated, reason = "Production bridge loan")) {
                    save = updated
                    error = ""
                    showCinematicCue(EmpireCinematicCue.LOAN)
                } else error = "Loan save failed. Please retry."
            }
        }) { Text("Borrow ${CineCredits.lakh(quote.principal)} · 12 months · ${quote.annualRateBps / 100.0}% APR") }
    }
    if (queuedEvent != null && tab == "Produce") {
        val movie = save.pending
        if (movie != null) {
            val available = maxOf(studioSpendingCash, minOf(incidentCost, productionDecisionCash).toLong())
                .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
            val managerChoice = queuedEvent.managerChoice(save.managers, available)
                .takeUnless { save.career.difficulty == EconomicDifficulty.EXPERT }
            val firstFilmChoice = if (save.career.difficulty == EconomicDifficulty.ACCESSIBLE &&
                save.career.completed == 0 && movie.plan.itemizedBudget
            ) queuedEvent.affordableFirstFilmChoice(available) else null
            val recommended = managerChoice ?: firstFilmChoice ?: queuedEvent.practicalResponse(available)
            fun resolveEvent(choice: EventChoice) {
                val snapshot = save
                val current = snapshot.pending ?: return
                if (current != movie || current.eventLedger.pendingId != queuedEvent.id ||
                    current.eventLedger.decisions.any { it.eventId == queuedEvent.id }) return
                val liveEvent = EmpireEventCatalog.find(queuedEvent.id)?.quotedFor(current.plan) ?: return
                val liveChoice = liveEvent.choices.singleOrNull { it.id == choice.id } ?: return
                val liveReserves = snapshot.productionReserves()
                val liveSpendingCash = liveReserves.cash.toLong() - liveReserves.payroll - snapshot.activeCommitment()
                val liveDecisionCash = (snapshot.career.cash.toLong() - snapshot.activeCommitment() - liveReserves.parkedFilms)
                    .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
                val liveAvailable = maxOf(liveSpendingCash, minOf(liveEvent.choices.minOf { it.cost }, liveDecisionCash).toLong())
                    .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
                if (liveChoice != choice || liveChoice.cost > liveAvailable || snapshot.gameDay < 0) {
                    error = "Decision no longer available. Review your options and funds."
                    return
                }
                val updated = snapshot.resolveProductionEvent(liveEvent, liveChoice, liveAvailable)
                if (store.write(updated)) { save = updated; pending = updated.pending; error = "" }
                else error = "Decision save failed."
            }
            AlertDialog(onDismissRequest = {}, title = {
                EmpireSection(queuedEvent.title, "Cost reduces the remaining film budget. Quality changes affect audience appeal and offer valuations. Delays push the stage schedule and may change your release date. The clock stays paused until you decide.")
            },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(60.dp)) {
                        EmpireStageScene(queuedEvent.stage.ordinal.coerceAtMost(3), reducedMotion = deadlineReducedMotion)
                    }
                    EmpireProductionEventBrief(movie, queuedEvent)
                    Text("Clock paused · ${CineCredits.lakh(available)} available")
                    if (blockedIncident) {
                        ProductionBridge(incidentCost.toLong())
                        TextButton(onClick = { tab = "Studio" }) { Text("Open studio recovery options") }
                    }
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                    queuedEvent.choices.forEach { choice ->
                        val enabled = choice.cost <= available
                        val content: @Composable RowScope.() -> Unit = {
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(choice.label)
                                Text(
                                    listOfNotNull("${CineCredits.lakh(choice.cost)}", save.career.difficulty.eventQuality(choice.quality),
                                        "${choice.delay} days").joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (choice == recommended) {
                                    Text(if (managerChoice != null) "Manager recommends" else "Suggested for your first film",
                                        style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (choice == recommended) {
                            Button(onClick = { resolveEvent(choice) }, enabled = enabled,
                                modifier = Modifier.fillMaxWidth(), content = content)
                        } else {
                            OutlinedButton(onClick = { resolveEvent(choice) }, enabled = enabled,
                                modifier = Modifier.fillMaxWidth(), content = content)
                        }
                    }
                } }, confirmButton = {})
        }
    }
    fun studioScreensOnDay(day: Int): Int =
        StudioExhibition.availableScreens(day, save.theaters, save.history, save.ottDeal?.directStreaming == true)
    fun stageIsReady(movie: Production): Boolean = save.productionStageReady(movie)
    fun advanceStage(movie: Production, response: Response? = save.response) {
        val updated = save.completeProductionStage(movie, response) ?: return
        if (store.write(updated)) {
            save = updated
            error = ""
            showCinematicCue(when (updated.stage) {
                1 -> EmpireCinematicCue.RECORDING
                2 -> EmpireCinematicCue.EDITING
                else -> EmpireCinematicCue.PREMIERE
            })
        } else error = "Save failed."
    }
    var ticketPlan by remember(pending?.seed) { mutableStateOf<Rollout?>(null) }
    fun finish(p: Production, response: Response? = null) {
        try {
            val before = save
            val settlement = save.premiereAt(p, response, ticketPlan) ?: return
            val film = settlement.film
            if (!store.writeFinancialTransition(save, settlement.save, settlement.cashMovements, "${film.title} release settlement")) {
                error = "Save failed. Please retry."
                return
            }
            save = settlement.save
            pending = null
            title = ""
            resultPopup = PremiereResult(film, settlement.payment)
            when {
                film.isBlockbuster() -> showCinematicCue(EmpireCinematicCue.BLOCKBUSTER)
                (careerMilestones.containsKey(save.career.completed) || save.hasNewCareerAward(before)) -> showCinematicCue(EmpireCinematicCue.AWARD)
                else -> {
                    showCinematicCue(EmpireCinematicCue.PREMIERE, withSound = false)
                    audio.event(if (film.exhibition != null || film.profit > 0) "applause" else "crisis")
                }
            }
            tab = "Studio"
            error = ""
        } catch (e: Exception) { error = e.message ?: "Cannot complete film." }
    }
    com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme {
    CompositionLocalProvider(LocalEmpireReducedMotion provides deadlineReducedMotion, LocalEmpireVisualTheme provides visualTheme) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(Modifier.fillMaxSize()) {
    val scene = when (tab) {
        "Produce" -> if (pending == null) 0 else save.stage
        "Market", "Career" -> 3
        "Assets" -> 2
        else -> 1
    }
    EmpireStageScene(scene, reducedMotion = deadlineReducedMotion)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        var showFinances by remember { mutableStateOf(false) }
        var showHelp by remember { mutableStateOf(false) }
        var setupGuide by rememberSaveable { mutableStateOf(showSetup) }
        val displayedSpeed = if (incidentPending) 0 else simulationSpeed
        EmpireToolbar(save.gameDay, displayedSpeed, studioSpendingCash, { if (loaded.isSuccess) chooseDeadlineSpeed(it) }, onGames,
            { showFinances = true }, { audio.cue(); audioSettings = true }, { deadlineSettingsOpen = true }, { learningOpen = true }, { showHelp = true },
            showSpeedHelp = c.difficulty == EconomicDifficulty.ACCESSIBLE && c.completed == 0)
        if (showCraftLessons) EmpireCraftLessons { showCraftLessons = false }
        if (showHelp) EmpireBeginnerHelp(
            tab, save, displayedSpeed, pausedDeadline,
            onSetup = { showHelp = false; clockSpeed = 0; setupGuide = true },
            onLearn = { showHelp = false; learningOpen = true },
            onClose = { showHelp = false },
        )
        if (setupGuide) StudioSetupGuide(
            onOpenCrafts = { setupGuide = false; tab = "Studio"; openCraftStaff() },
            onClose = { setupGuide = false },
        )
        if (learningOpen) EmpireLearningCenter { learningOpen = false }
        val cashNotice = store.notice
        var showCashNotice by remember { mutableStateOf(false) }
        LaunchedEffect(cashNotice) {
            showCashNotice = cashNotice.isNotEmpty()
            if (showCashNotice) {
                kotlinx.coroutines.delay(4000)
                showCashNotice = false
            }
        }
        if (showCashNotice) TextButton(onClick = { showFinances = true; showCashNotice = false }) {
            Text(cashNotice, maxLines = 1)
        }
        if (deadlineSettingsOpen) DeadlineSettingsDialog(
            guard, deadlineSound, deadlineVibration, deadlineReducedMotion,
            { guard = it; deadlinePrefs.edit { putString("guard", it.name) } },
            { deadlineSound = it; deadlinePrefs.edit { putBoolean("sound", it) } },
            { deadlineVibration = it; deadlinePrefs.edit { putBoolean("vibration", it) } },
            { deadlineReducedMotion = it; deadlinePrefs.edit { putBoolean("reducedMotion", it) } },
            { deadlineSettingsOpen = false }
        )
        if (showFinances) StudioFinanceDashboard(save, studioSpendingCash, store.journal, monthlyPayroll) {
            showFinances = false
        }
        if (audioSettings) AlertDialog(
            onDismissRequest = { audioSettings = false },
            title = { Text("Studio settings") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text("Visual theme", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmpireVisualTheme.entries.forEach { theme ->
                        FilterChip(selected = visualTheme == theme, onClick = {
                            visualTheme = theme
                            audioPrefs.edit { putString("visualTheme", theme.name) }
                        }, label = { Text(theme.label) })
                    }
                }
                HorizontalDivider()
                Text("Audio", style = MaterialTheme.typography.titleSmall)
                Text("Music • ${(musicVolume*100).toInt()}%")
                Slider(value = musicVolume, onValueChange = { musicVolume = it })
                Text("Sound effects • ${(effectsVolume*100).toInt()}%")
                Slider(value = effectsVolume, onValueChange = { effectsVolume = it }, onValueChangeFinished = { audio.cue() })
                Text("Studio ambience • ${(ambienceVolume*100).toInt()}%")
                Slider(value = ambienceVolume, onValueChange = { ambienceVolume = it })
                TextButton(onClick = {
                    confirmationHaptics = !confirmationHaptics
                    audioPrefs.edit { putBoolean("confirmationHaptics", confirmationHaptics) }
                }) { Text("Confirmation vibration · ${if (confirmationHaptics) "On" else "Off"}") }
                TextButton(onClick = {
                    deadlineReducedMotion = !deadlineReducedMotion
                    deadlinePrefs.edit { putBoolean("reducedMotion", deadlineReducedMotion) }
                }) { Text("Reduced motion · ${if (deadlineReducedMotion) "On" else "Off"}") }
                TextButton(onClick = { musicVolume = 0f; effectsVolume = 0f; ambienceVolume = 0f }) { Text("Mute all") }
            } },
            confirmButton = { TextButton(onClick = { audioSettings = false }) { Text("Done") } }
        )
        if (loaded.isFailure) {
            Text("Career save could not be read. Existing data has not been overwritten.")
            return@Column
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        resultPopup?.takeIf { !incidentPending }?.let { (film, payment) ->
            val run = film.exhibition
            val closedRun = run?.complete == true
            EmpirePremiereReportDialog(
                title = if (closedRun) "Theatrical run complete" else "Premiere",
                onContinue = { resultPopup = null },
                onLibrary = { resultPopup = null; tab = "Career" },
            ) {
                    if (closedRun) EmpireReleaseSummary(film, deadlineReducedMotion)
                    EmpirePremierePoster(film)
                    if (!closedRun) EmpireReleaseSummary(film, deadlineReducedMotion)
                    val pendingAmount = payment?.amount ?: 0
                    val allIn = film.revenue.toLong() - film.fullMovieCost
                    val displayedResult = if (closedRun) allIn else allIn - pendingAmount
                    val resultColor = if (displayedResult < 0) EmpireCoral else EmpireMint
                    EmpirePanel(Modifier.fillMaxWidth(), accent = resultColor) {
                        Text(if (closedRun) "Recognized result after costs" else "Cash result to date",
                            style = MaterialTheme.typography.labelMedium)
                        Text("${if (displayedResult < 0) "−" else "+"}${CineCredits.lakh(kotlin.math.abs(displayedResult))}",
                            style = MaterialTheme.typography.headlineMedium, color = resultColor)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            EmpireMetric(if (closedRun) "Recognized revenue" else "Cash received",
                                CineCredits.lakh(if (closedRun) film.revenue else film.revenue - pendingAmount),EmpireMint,Modifier.weight(1f))
                            EmpireMetric("Movie costs",CineCredits.lakh(film.fullMovieCost),EmpireCoral,Modifier.weight(1f))
                        }
                        if (!closedRun && pendingAmount > 0) {
                            Text("Result including promised payment: ${CineCredits.lakh(allIn)}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (!closedRun && run?.complete == false) Text("Not final · collections continue after release.", style = MaterialTheme.typography.bodySmall)
                        if (closedRun) {
                            Text(when {
                                allIn > 0 -> "Movie costs recovered"
                                allIn < 0 -> "Movie costs not fully recovered"
                                else -> "Break-even"
                            }, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
                        Text("Streaming rights", style = MaterialTheme.typography.titleSmall)
                        if (payment != null && payment.amount > 0) {
                            Text(payment.buyer, style = MaterialTheme.typography.titleMedium)
                            EmpireMetric("Payment due", CineCredits.lakh(payment.amount), EmpireLilac)
                            Text("Not yet received", style = MaterialTheme.typography.bodySmall)
                            Text("Due ${empireCalendarDate(payment.dueDay)}", style = MaterialTheme.typography.labelMedium)
                        } else if (!film.ottSold) {
                            Text("OTT rights available to sell after release")
                        } else if (film.rights > 0) {
                            Text("${CineCredits.lakh(film.rights)}", style = MaterialTheme.typography.headlineSmall, color = EmpireMint)
                            Text("Recognized rights revenue", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Text("Rights sold", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    save.career.difficulty.planningRating(film.quality)?.let { Text(it) }
                    film.performance?.takeIf { !it.directStreaming && closedRun }?.audienceResponse?.let {
                        Text("Audience word of mouth · ${performanceLabel(it)}")
                    }
            }
        }
        key(tab) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (tab == "Studio") {
            studioPrototypeScene?.let { entryScene ->
                EmpireStudioPrototype(save.craftAssets,
                    FilmCraft.entries.filter { pending != null && it.stage.ordinal == save.stage &&
                        save.crafts[it] == CraftInvestment.IN_HOUSE }.toSet(),
                    deadlineReducedMotion, onClose = { studioPrototypeScene = null },
                    onManage = { craft -> studioPrototypeScene = null; openCampusCraft(craft) },
                    onProduction = { studioPrototypeScene = null; tab = "Produce" },
                    initialScene = entryScene, selectedLighting = studioLighting,
                    onLightingChange = { studioLighting = it })
            }
            var showCampusMap by rememberSaveable { mutableStateOf(false) }
            EmpireStudioHero(save, onProduction = { tab = "Produce" }, onExplore = { showCampusMap = !showCampusMap },
                mapVisible = showCampusMap)
            EmpireStudioYard(save, ::collectStudioRent, ::openCampusBuilding, onResearch = { clockSpeed = 0; showResearch = true },
                onCare = { updated, reason -> if (updated != null && store.write(updated, reason = reason)) { save = updated; error = "" } else error = "Save failed." })
            if (showResearch) EmpireResearchCenterDialog(save, onChange = { updated, reason ->
                if (updated != null && store.write(updated, reason = reason)) { save = updated; error = "" } else error = "Save failed."
            }, onDismiss = { showResearch = false })
            if (showCampusMap) {
                EmpireFilmCityCampus(save.studioIdentity.name, "Tap a district", onBuilding = ::openCampusBuilding,
                    assets = save.craftAssets,
                    activeCrafts = if (pending == null) emptySet() else FilmCraft.entries.filter {
                        it.stage.ordinal == save.stage && save.craftAssets.level(it, CraftAssetKind.FACILITY) != null &&
                            save.crafts[it] == CraftInvestment.IN_HOUSE
                    }.toSet(),
                    animateActivity = simulationSpeed > 0 && !deadlineReducedMotion,
                    onCraft = ::openCampusCraft, onEnterInterior = ::enterCampusInterior,
                    selectedLighting = studioLighting, onLightingChange = { studioLighting = it },
                    rent = EmpireCampusBuilding.entries.associateWith(save.rent::ready), onCollectRent = ::collectStudioRent)
            }
            FilledTonalButton(onClick = { studioPrototypeScene = StudioScene.Backlot },
                modifier = Modifier.fillMaxWidth().testTag("studio3d-open")) {
                Text("Explore 3D studio · Preview")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = ::openCraftStaff, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("All crafts & assets") }
                TextButton(onClick = { showFinances = true }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Finances") }
            }
            EmpireStudioOverview(save, visibleDeadlines, ::reviewDeadline, { showFinances = true },
                { tab = "Assets" }, { tab = "Market" })
        }
        if (guidedMode && tab != "Studio" && (tab != "Produce" || pending != null)) {
            EmpirePanel(accent = EmpireMint) {
                Text("Next step", color = EmpireMint, style = MaterialTheme.typography.titleSmall)
                Text(beginnerNextAction(tab, save, displayedSpeed, pausedDeadline))
                if (pausedDeadline != null && !incidentPending) {
                    TextButton(onClick = { reviewDeadline(pausedDeadline) }) { Text("Review deadline") }
                } else if (tab != "Produce" && (pending != null || save.slots.movies.isNotEmpty())) {
                    TextButton(onClick = { tab = "Produce" }) { Text("Open production") }
                } else if (tab == "Produce" && pending != null && !incidentPending && displayedSpeed == 0 &&
                    nextProductionClockDay(save.stage, save.gameDay, save.stageReadyDay, save.releaseDay) != null) {
                    TextButton(onClick = { chooseDeadlineSpeed(1) }) { Text("Resume Production · 1×") }
                } else if (tab == "Studio" && save.history.any { it.exhibition?.complete == false }) {
                    TextButton(onClick = { tab = "Career" }) { Text("See box office and payments") }
                } else if (tab == "Studio") {
                    TextButton(onClick = { tab = "Produce" }) { Text("Plan a movie") }
                }
                if (tab == "Studio" && c.completed == 0) {
                    TextButton(onClick = { clockSpeed = 0; showCraftLessons = true }) { Text("Meet the movie crew") }
                }
            }
        }
        if (tab == "Studio") {
        var editIdentity by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { editIdentity = true }) { Text("Edit studio identity") }
        if (editIdentity) {
            StudioIdentityEditor(
                save.studioIdentity,
                onApply = { identity ->
                    val updated = save.copy(studioIdentity = identity)
                    val written = store.write(updated)
                    if (written) save = updated
                    written
                },
                onDismiss = { editIdentity = false }
            )
        }
        EmpireCareerAchievements(save)
        StudioEvents.birthdays(save.gameDay).filter { it in castRoster }.forEach { Text("Birthday today: ${it.displayName}") }
        Text("Business arrears: ${CineCredits.lakh(save.accounts.arrears)} • Last annual tax: ${CineCredits.lakh(save.accounts.lastTax)}")
        fun openingFunds(difficulty: EconomicDifficulty) = if (save.requiresOwnedCrew) difficulty.newStudioCash else difficulty.openingCash
        val canSelectDifficulty = save.gameDay == 0 && c.completed == 0 &&
            c.cash == openingFunds(c.difficulty) && save.pending == null && save.slots.movies.isEmpty() &&
            save.loans.isEmpty() && save.owned.isEmpty() && save.theaters.isEmpty() &&
            save.contracts.isEmpty() && save.managers.isEmpty() && save.craftStaff.specialists.isEmpty() && save.craftAssets.levels.isEmpty() && save.research.isEmpty()
        Text("Difficulty · ${c.difficulty.playerLabel}")
        EmpireHelpIcon("Economic difficulty", c.difficulty.informationSummary)
        if (save.requiresOwnedCrew) {
            EmpireGameplayAction("Studio setup guide", "Learn which jobs to fund, how to save money for the movie, and how to start your first film.",
                onClick = { clockSpeed = 0; setupGuide = true })
        }
        if (canSelectDifficulty) {
            var chooseDifficulty by remember { mutableStateOf(false) }
            OutlinedButton(onClick = { clockSpeed = 0; chooseDifficulty = true }) { Text("Choose starting difficulty") }
            if (chooseDifficulty) {
                AlertDialog(
                    onDismissRequest = { chooseDifficulty = false },
                    title = { Text("Economic difficulty") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            EconomicDifficulty.entries.forEach { difficulty ->
                                TextButton(onClick = {
                                    val updated = save.copy(career = c.copy(cash = openingFunds(difficulty), difficulty = difficulty))
                                    if (store.write(updated)) {
                                        save = updated
                                        chooseDifficulty = false
                                        error = ""
                                    } else error = "Difficulty save failed."
                                }) { Text(difficulty.playerLabel) }
                                Text(difficulty.informationSummary, style = MaterialTheme.typography.bodySmall)
                                Text("${CineCredits.lakh(openingFunds(difficulty))} starting cash • ${difficulty.boxOfficeSharePercent}% of box office")
                                Text("Yearly loan rate at current credibility • ${difficulty.loanRateBps(c.credibility) / 100.0}%")
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { chooseDifficulty = false }) { Text("Close") } }
                )
            }
        }
        val cannotStartAnyFilm = remember(save) { save.cannotStartAnyFilm() }
        if (StudioEvents.distressed(c.cash, save.accounts.arrears + save.overdue.toLong()) ||
            c.cash < 0 || fundingRecovery || cannotStartAnyFilm) {
            EmpirePanel {
                Text("Financial recovery", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                Text("Save your studio before closing it. Your films and career history remain intact while you recover.")
                Text("Cash ${CineCredits.lakh(c.cash)} · Overdue bills ${CineCredits.lakh(save.accounts.arrears + save.overdue.toLong())}")
                Text("Production funding gap ${CineCredits.lakh(save.productionFundingGap())}")
                if (cannotStartAnyFilm) Text("The studio cannot fund even its cheapest film. Sell something, reduce monthly costs, or close the studio and start again.")
                Button(onClick = { tab = "Assets" }) { Text("Sell or mortgage assets") }
                OutlinedButton(onClick = { tab = "Studio"; openCraftStaff() }) { Text("Review staffing and operating costs") }
                OutlinedButton(onClick = { showFinances = true }) { Text("Review debts and upcoming bills") }
                Text("Existing bookings and production commitments still apply.", style = MaterialTheme.typography.bodySmall)
            }
            ProductionBridge(incidentCost.toLong())
            var confirmBankruptcy by remember { mutableStateOf(false) }
            OutlinedButton(onClick={confirmBankruptcy=true}) { Text("Close studio — last resort") }
            if(confirmBankruptcy) AlertDialog(onDismissRequest={confirmBankruptcy=false},title={Text("Close studio and restart?")},text={Text("This ends your current career, cancels productions and removes assets, debts and film history. Start a new studio.")},confirmButton={TextButton(onClick={
                val updated = newMarketStudio(kotlin.random.Random.nextInt(), c.difficulty).copy(studioIdentity = save.studioIdentity)
                if(store.write(updated, reason = "New studio")) { clockSpeed=0; save=updated; pending=null; cast=Talent.NEWCOMER; leadActress=Talent.SRAVYA_GUMMADI; director=Director.DEBUT; confirmBankruptcy=false; error="" } else error="Save failed."
            }) { Text("Restart career") }},dismissButton={TextButton(onClick={confirmBankruptcy=false}) { Text("Cancel") }})
        }
        if(save.managers.isNotEmpty()) Text("Managers send affordable birthday gifts to studio contacts.")
        EmpireIndustryNews(save.gameDay, c, save.history)
        val last = save.history.lastOrNull()
        if (last != null) {
            EmpirePanel {
                EmpirePremierePoster(last, onLooks = { changePosterLooks(save.history.lastIndex, it) },
                    onStyle = { changePosterStyle(save.history.lastIndex, it) })
                val liveRun = last.exhibition?.takeUnless { it.complete }
                if (liveRun != null) {
                    liveRun.track?.let { track ->
                        val price = track.plan.price(track.age)
                        Button(onClick = {
                            save.changePrice(save.history.indexOf(last),price.nextPrice())?.let { updated ->
                                if(store.write(updated)) save=updated else error="Save failed."
                            }
                        }) { Text("Remaining shows · $price → "+price.nextPrice()) }
                    }
                    Text("Theatrical run · Day ${liveRun.daysCollected}/${ExhibitionRun.DURATION} · Box office to date ${CineCredits.lakh(last.gross)}")
                } else {
                    Text("Box office ${CineCredits.lakh(last.gross)} · Studio profit ${CineCredits.lakh(last.profit)}",
                        color = if (last.profit >= 0) EmpireMint else EmpireCoral)
                }
            }
        }
        }
        if (tab == "Produce") {
            EmpireSection("Movies · ${save.slots.movies.size + if (pending != null) 1 else 0} in production", "Greenlight commits cash and principal cast. Park an active project to start another. Parked films continue to reserve their budgets and talent.")
            if (pending != null) {
                EmpireGameplayAction("Park & start new",
                    "Switch away from this film and open a new draft. Its budget, crew bookings and signed agreements stay committed.",
                    onClick = {
                    val current = pending ?: return@EmpireGameplayAction
                    val slot = ProductionSlot(java.util.UUID.randomUUID().toString(), current, save.stage, save.response, save.crafts, save.releaseDay, save.stageReadyDay, save.ottDeal, save.ottOffers)
                    val parked = ProductionSlots(save.slots.movies + slot)
                    val updated = save.copy(slots = parked, pending = null, stage = 0, response = null, crafts = emptyMap(), releaseDay = null, ottDeal = null, ottOffers = emptyList())
                    if (store.write(updated)) { save = updated; pending = null; title = ""; error = "" } else error = "Save failed."
                })
            }
            if (save.slots.movies.isNotEmpty()) {
                Text("Parked movies · ${save.slots.movies.size} · Swipe to browse",
                    style = MaterialTheme.typography.labelMedium)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    save.slots.movies.forEach { slot ->
                        EmpirePanel(Modifier.width(200.dp)) {
                            Text(slot.production.plan.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            Text(stages[slot.stage.coerceIn(0, 3)], style = MaterialTheme.typography.bodySmall)
                            Text("Budget ${CineCredits.lakh(slot.production.plan.budget)}", style = MaterialTheme.typography.labelMedium)
                            slot.releaseDay?.let { Text("Release ${empireCalendarDate(it)}", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(onClick = { activateSlot(slot) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Resume")
                            }
                        }
                    }
                }
            }

        val p = pending
        if (p != null) {
            val stage = save.stage.coerceIn(0,3)
            val timeline = p.timelineSnapshot(stage, save.stageReadyDay, save.gameDay, save.releaseDay)
            val forecastRelease = timeline.forecastReleaseDay
            val addedDays = timeline.stageDelayDays
            val remaining = timeline.stageDaysLeft
            val fraction = timeline.stageFraction
            val overall = timeline.productionFraction
            var expandedLiveSet by remember(p.seed,stage) { mutableStateOf(false) }
            var shortcutPanel by remember(p.seed) { mutableStateOf<ProductionShortcut?>(null) }
            val releaseRequester = remember(p.seed) { BringIntoViewRequester() }
            val shortcutScope = rememberCoroutineScope()
            fun openOttOffers() {
                if (save.ottDeal == null && save.ottOffers.all { it.hasExpired(save.gameDay) }) {
                    val updated = save.copy(ottOffers = OttValuation.openOffers(save))
                    if (store.write(updated)) { save = updated; ottDialogSeed = p.seed } else error = "Save failed."
                } else ottDialogSeed = p.seed
            }
            LaunchedEffect(incidentPending, queuedEvent, pausedDeadline) {
                if (incidentPending || queuedEvent != null || pausedDeadline != null) {
                    expandedLiveSet = false
                    shortcutPanel = null
                }
            }
            if(expandedLiveSet) Dialog(onDismissRequest={expandedLiveSet=false},
                properties=DialogProperties(usePlatformDefaultWidth=false)) {
                Surface(Modifier.fillMaxSize(),color=Color(0xFF151E2C)) {
                    Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.plan.title,color=Color.White,style=MaterialTheme.typography.titleLarge,maxLines=2)
                                Text(stages[stage],color=Color(0xFFFFD18A),style=MaterialTheme.typography.labelLarge)
                            }
                            TextButton(onClick={expandedLiveSet=false},modifier=Modifier.testTag("live-scene-close")) {
                                Text("Close",color=Color(0xFFFFD18A))
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp))) {
                            EmpireLiveProductionScene(stage,p.plan.genre,fraction,
                                running=displayedSpeed>0 && !incidentPending && remaining>0,
                                reducedMotion=deadlineReducedMotion,interactive=true,
                                craftStatus={ craft ->
                                    val source=save.crafts[craft]
                                    val equipment=save.craftAssets.level(craft,CraftAssetKind.EQUIPMENT)
                                    val facility=save.craftAssets.level(craft,CraftAssetKind.FACILITY)
                                    buildString {
                                        append(source?.sourceLabel ?: "Not assigned")
                                        if(source!=null)append(" · ${CineCredits.lakh(p.payableCraftFee(craft,source))} booked")
                                        append("\nEquipment: ${equipment?.label ?: "Not owned"} · Facility: ${facility?.label ?: "Not owned"}")
                                    }
                                },
                                onInspectCraft={ craft -> expandedLiveSet=false;openCampusCraft(craft) })
                        }
                        Text(if(remaining>0) "$remaining game days remaining" else "Stage ready",color=Color.White)
                        LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth(),color=EmpireMint)
                        Text("Tap a station · Drag to rotate · Pinch to zoom",color=Color(0xFFD0D4DD),style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
            EmpirePanel(Modifier.fillMaxWidth(), accent = Color(0xFFFFD18A)) {
                Text(p.plan.title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                Text(stages[stage], color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpireMetric("Production", "${(overall * 100).toInt()}%", EmpireMint, Modifier.weight(1f))
                    EmpireMetric(if (stage == 3 && save.releaseDay == null) "Release date" else if (stage == 3) "Days to release" else "Stage days left",
                        if (stage == 3 && save.releaseDay == null) "Not set" else
                            (if (stage == 3) timeline.daysToRelease else remaining).toString(),
                        MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
                LinearProgressIndicator(progress = { overall }, modifier = Modifier.fillMaxWidth(), color = EmpireMint)
                Text(if (save.releaseDay == null) "Estimated release · ${empireCalendarDate(forecastRelease)}"
                    else "Booked release · ${empireCalendarDate(save.releaseDay!!)}", style = MaterialTheme.typography.labelLarge)
                if (save.releaseDay != null && forecastRelease > save.releaseDay!!) {
                    Text("Updated earliest release · ${empireCalendarDate(forecastRelease)}", color = EmpireCoral,
                        style = MaterialTheme.typography.labelMedium)
                }
                Row(Modifier.fillMaxWidth().height(220.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp))) {
                        EmpireStageScene(stage, reducedMotion = deadlineReducedMotion, hero = true)
                        FilledTonalButton(onClick = { expandedLiveSet = true }, modifier = Modifier.align(Alignment.BottomStart)
                            .padding(6.dp).testTag("live-scene-expand")) {
                            Text("View live set")
                        }
                    }
                    EmpireProductionShortcutRail(
                        openOffers = save.ottOffers.count { it.isOpenOn(save.gameDay) },
                        signed = save.ottDeal != null,
                        onSelect = { shortcut ->
                            if (shortcut == ProductionShortcut.OTT) openOttOffers() else shortcutPanel = shortcut
                        }
                    )
                }
                Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    EmpireProductionPhaseStrip(timeline)
                    if (addedDays > 0) Text("Stage delays · +$addedDays days", color = EmpireCoral, style = MaterialTheme.typography.labelMedium)
                    val activities = listOf(
                        listOf(if (p.originalBrief != null) "Story and script planning" else "Script development","Casting discussions","Location scouting","Crew and schedule preparation"),
                        listOf("Set preparation","Principal photography","Action and dialogue scenes","Final scenes and pickups"),
                        listOf("Rough cut editing","Visual effects and sound design","Music and color grading","Final mastering"),
                        listOf("Premiere preparation")
                    )[stage]
                    val activityIndex = (fraction * activities.size).toInt().coerceIn(0, activities.lastIndex)
                    Text("Now: ${activities[activityIndex]}", color = Color.White)
                    val activity = when {
                        queuedEvent != null -> queuedEvent.title
                        remaining > 0 -> "Stage ready ${empireCalendarDate(save.stageReadyDay)}"
                        stage == 3 && save.releaseDay == null -> "Choose a date with Release"
                        stage == 3 && forecastRelease > save.gameDay -> "Waiting for release date"
                        save.blockedCrewRoles().isNotEmpty() -> "Resolve crew bookings below"
                        !stageIsReady(p) -> "Resolve remaining production decisions"
                        else -> "Ready to continue"
                    }
                    Text(activity, color = Color.White)
                    if (c.difficulty == EconomicDifficulty.EXPERT && displayedSpeed == 0 && !incidentPending &&
                        nextProductionClockDay(stage, save.gameDay, save.stageReadyDay, save.releaseDay) != null) {
                        if (pausedDeadline != null) {
                            Text("The clock is paused for an urgent deadline.", color = Color.White)
                            Button(onClick = { reviewDeadline(pausedDeadline) }) { Text("Review deadline") }
                        } else {
                            Button(onClick = { chooseDeadlineSpeed(1) }) { Text("Resume Production · 1×") }
                        }
                    }
                    if (stage < 3) Text("Current stage · ${(fraction*100).toInt()}%", color = Color.White,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
            EmpireProductionCastStrip(
                cast = p.plan.leads.map { it.role.label to it.profile() } +
                    p.plan.supportingCast.map { it.role.label to it.talent.profile() } +
                    listOf("Director" to p.plan.director.profile()),
                gameDay = save.gameDay, onProfile = { selectedCelebrity = it })

            if (shortcutPanel == ProductionShortcut.DETAILS) {
                EmpireProductionSidePanel("Film details & agreements", onClose = { shortcutPanel = null }) {
                    Text(p.plan.title, style = MaterialTheme.typography.titleMedium)
                    Text("Approved budget: ${CineCredits.lakh(p.plan.budget)}")
                    Text("Cast and director fees · ${CineCredits.lakh(p.plan.remuneration)}")
                    if(p.plan.chemistryTest) Text("Screen test and rehearsal · ${CineCredits.lakh(p.plan.chemistryTestCost)}")
                    Text("${p.plan.creativeControl.label} · Director fee ${CineCredits.lakh(p.plan.directorFee)}")
                    p.script?.let { Text("Story · ${it.title}") }
                    p.script?.detail?.let { Text(it.brief) }
                    p.originalPremise?.let { Text("Original story · $it") }
                    p.originalBrief?.let { OriginalStoryOverview(it, locked = true, prepAdjustment = p.plan.creativeControl.preproductionDaysAdjustment) }
                }
            }
            val payrollReserve = monthlyPayroll
            val responseReserve = p.crisisReserve(save.response)

            // Reprice only open negotiations using the change in committed craft investment.
            fun repriceCraftOffers(plan: CraftSourcingPlan): List<RightsNegotiation> {
                if (save.ottDeal != null) return save.ottOffers
                val oldCost = EmpireProductionCrafts.assess(save.crafts, save.pending?.craftFees.orEmpty()).extraCost
                val newCost = plan.cost
                fun factor(cost: Int) = 100 + (cost.toLong()*30 / p.plan.budget.coerceAtLeast(1)).toInt().coerceIn(0,30)
                return save.ottOffers.map { deal ->
                    if (deal.basis != null || !deal.isOpenOn(save.gameDay)) deal else deal.copy(offer=deal.offer.copy(
                        guaranteedLakh=(deal.offer.guaranteedLakh.toLong()*factor(newCost)/factor(oldCost)).toInt().coerceAtLeast(1)))
                }
            }

            val craftStage = CraftStage.entries[stage]
            val craftBudget = productionFundsAvailable(
                productionCash, p.plan.chargeableBase, payrollReserve, p.eventLedger.totalCost, responseReserve,
            )
            val craftMarket = save.resourceMarket(p)
            val craftPlan = p.sourcingPlan(save.crafts)
            fun applyCraftPlan(plan: CraftSourcingPlan) {
                val movie = save.pending ?: return
                val updated = OttValuation.reprice(save.copy(
                    pending = movie.copy(craftFees = plan.fees, craftSuppliers = plan.suppliers),
                    crafts = plan.assignments,
                    ottOffers = repriceCraftOffers(plan),
                ))
                if (store.write(updated)) { save = updated; pending = updated.pending; audio.cue(); error = "" }
                else error = "Save failed."
            }

            val estimate = MovieBudgetEstimate(p.plan.chargeableBase, craftPlan.cost,
                p.eventLedger.totalCost, responseReserve, save.unattributedStoryRights(p.script), if(save.response==null) p.plan.bufferFor(stage) else 0)
            val extra = estimate.crew + estimate.decisions
            val financingRoom = craftBudget - craftPlan.cost
            var showCraftSources by remember(p.seed, stage) { mutableStateOf(false) }
            var sourcingResumeSpeed by remember(p.seed, stage) { mutableIntStateOf(0) }
            fun openCraftSources() {
                sourcingResumeSpeed = clockSpeed
                clockSpeed = 0
                showCraftSources = true
            }
            EmpireBudgetPlanner(estimate, p.plan, financingRoom, releaseCrewCost(save.crafts, p.craftFees),
                onOptimize = ::openCraftSources,
                compact = true,
                onAdoptEstimate = if (stage == 0 && p.plan.itemizedBudget && estimate.total <= Int.MAX_VALUE) {
                    {
                        val updated = OttValuation.reprice(save.copy(
                            pending = p.copy(plan = p.plan.copy(budget = estimate.total.toInt())),
                        ))
                        if (store.write(updated)) { save = updated; pending = updated.pending; error = "" }
                        else error = "Save failed."
                    }
                } else null,
            )
            EmpireProductionEventReaction(p, c.difficulty)
            if (save.managers.isNotEmpty()) {
                Button(onClick = {
                    var plan = craftPlan
                    val roles = EmpireProductionCrafts.available(c.completed, craftStage)
                    save.managers.forEach { manager ->
                        val limit = minOf(craftBudget, plan.cost + 30L)
                        val remaining = (limit - plan.cost).coerceIn(0L, 30L).toInt()
                        val report = EmpireManagers.recommend(
                            manager, ManagerPolicy(Delegation.AUTOMATIC, 30),
                            roles.filter { it !in plan.assignments }, remaining,
                        )
                        report.choices.forEach { (role, recommendation) ->
                            val source = if (recommendation == CraftInvestment.PREMIUM) CraftInvestment.OUTSOURCED
                                else CraftInvestment.FREELANCE
                            plan = plan.assign(craftStage, listOf(role), source, limit, craftMarket)
                                ?: plan.assign(craftStage, listOf(role), CraftInvestment.FREELANCE, limit, craftMarket)
                                ?: plan
                        }
                    }
                    if (plan != craftPlan) applyCraftPlan(plan)
                }) { Text("Apply manager recommendations • max 30K CC each") }
            }
            val stageRoleCount = FilmCraft.entries.count { it.stage.ordinal >= craftStage.ordinal }
            val assignedRoleCount = save.crafts.keys.count { it.stage.ordinal >= craftStage.ordinal }
            EmpireGameplayAction("Department sourcing · $assignedRoleCount/$stageRoleCount roles assigned",
                "Compare fees, quality and availability by stage. Available internal resources are assigned when a stage begins. Review quotes before booking.",
                onClick = ::openCraftSources)
            if (shortcutPanel == ProductionShortcut.CREW) {
                EmpireProductionSidePanel("Film crew", onClose = { shortcutPanel = null }) {
                    Text("$assignedRoleCount/$stageRoleCount roles assigned", style = MaterialTheme.typography.titleMedium)
                    Text("Compare fees, quality and availability by stage. Review quotes before booking.")
                    val blocked = save.blockedCrewRoles()
                    if (blocked.isNotEmpty()) Text("Bookings to resolve: " + blocked.joinToString { performanceLabel(it.name) },
                        color = EmpireCoral)
                    Button(onClick = { shortcutPanel = null; openCraftSources() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Manage crew")
                    }
                }
            }
            if (shortcutPanel == ProductionShortcut.RELEASE) {
                EmpireProductionSidePanel("Release & distribution", onClose = { shortcutPanel = null }) {
                    Text(if (save.releaseDay == null) "Estimated premiere" else "Booked premiere",
                        style = MaterialTheme.typography.labelMedium)
                    Text(empireCalendarDate(save.releaseDay ?: forecastRelease), style = MaterialTheme.typography.headlineSmall)
                    Text(when {
                        save.ottDeal?.directStreaming == true -> "Streaming exclusive"
                        save.ottDeal != null -> "Theatrical first · ${save.ottDeal!!.theatricalWindowDays}-day window"
                        else -> "Theatrical release · streaming rights not signed"
                    })
                    if (stage == 3) {
                        Button(onClick = {
                            shortcutPanel = null
                            shortcutScope.launch { releaseRequester.bringIntoView() }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Open release planner") }
                    } else Text("Release booking and ticket strategy open during the release stage.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { shortcutPanel = null; openOttOffers() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Review OTT rights")
                    }
                }
            }
            if (showCraftSources) {
                EmpireCraftSourcing(
                    craftStage, craftPlan, craftBudget, p.plan.budget, craftMarket,
                    difficulty = c.difficulty, production = p,
                    onAssign = { roles, investment ->
                        val latest = CraftSourcingPlan(save.crafts, save.pending?.craftFees.orEmpty(), save.pending?.craftSuppliers.orEmpty())
                        latest.assign(craftStage, roles, investment ?: CraftInvestment.BASE_CREW, craftBudget, craftMarket)?.let(::applyCraftPlan)
                    },
                    onApplyPlan = ::applyCraftPlan,
                    onDismiss = { showCraftSources = false; clockSpeed = sourcingResumeSpeed },
                    planningBudget = estimate.crewLimit(p.plan.budget, craftBudget),
                )
            }
            if (ottDialogSeed == p.seed) {
                val signed = save.ottDeal
                EmpireProductionSidePanel("OTT offers", onClose = { ottDialogSeed = null }) {
                        Text(p.plan.title, style = MaterialTheme.typography.titleMedium)
                        EmpireInfo("OTT exclusivity", "A streaming-only agreement replaces theatrical revenue. A theatrical window keeps cinemas first and schedules payment after the agreed number of days.")
                        if (signed != null) {
                            Text("${signed.buyer} · Signed guarantee ${CineCredits.lakh(signed.guaranteedLakh)}")
                            Text(if (signed.directStreaming) "Streaming exclusive · Pays at release"
                                else "Theatrical-first · Pays ${signed.theatricalWindowDays} days after release")
                            if (signed.bonusLakh > 0) {
                                Text("Additional ${CineCredits.lakh(signed.bonusLakh)} if theatrical gross reaches ${CineCredits.lakh(signed.grossThresholdLakh)}.")
                            }
                        }
                        else {
                            val offers = save.ottOffers
                            fun persistOffers(next: List<RightsNegotiation>) {
                                val updated = save.copy(ottOffers=next)
                                if(store.write(updated)) save=updated else error="Save failed."
                            }
                            var selectedOffer by remember(p.seed, offers.size) {
                                mutableIntStateOf(offers.indexOfFirst { it.isOpenOn(save.gameDay) }.coerceAtLeast(0))
                            }
                            if (offers.isEmpty()) Text("No streaming offers are available.")
                            EmpireOttOfferPicker(offers, save.gameDay, selectedOffer) { selectedOffer = it }
                            val index = selectedOffer
                            offers.getOrNull(index)?.let { deal ->
                                StreamingComparisonCard(
                                    deal,
                                    day = save.gameDay,
                                    changeWindow = changeWindow@{ window ->
                                        if (save.ottOffers.getOrNull(index) != deal || !deal.isOpenOn(save.gameDay)) return@changeWindow
                                        val previous = deal.offer.theatricalWindowDays
                                        if (window == previous) return@changeWindow
                                        val revised = deal.offer.copy(
                                            theatricalWindowDays = window,
                                            guaranteedLakh = (deal.offer.guaranteedLakh.toLong() *
                                                (150 - window) / (150 - previous).coerceAtLeast(1))
                                                .coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
                                        )
                                        persistOffers(offers.mapIndexed { i, old -> if (i == index) old.changeTerms(revised) else old })
                                    },
                                    counter = counter@{
                                        if (save.ottOffers.getOrNull(index) != deal || !deal.isOpenOn(save.gameDay)) return@counter
                                        persistOffers(offers.mapIndexed { i, old ->
                                            if (i == index) old.counter(
                                                (old.offer.guaranteedLakh.toLong() * 120 / 100).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                                                c.credibility,
                                            ) else old
                                        })
                                    },
                                    accept = accept@{
                                        if (save.ottDeal != null || save.ottOffers.getOrNull(index) != deal ||
                                            !deal.isOpenOn(save.gameDay)) return@accept
                                        val updated = save.copy(ottDeal = deal.offer)
                                        if (store.write(updated)) {
                                            save = updated
                                            ottDialogSeed = null
                                            showCinematicCue(EmpireCinematicCue.OTT)
                                        } else error = "Save failed."
                                    },
                                    reject = reject@{
                                        if (save.ottOffers.getOrNull(index) != deal || !deal.isOpenOn(save.gameDay)) return@reject
                                        persistOffers(offers.mapIndexed { i, old ->
                                            if (i == index) old.copy(status = DealStatus.WALKED_AWAY) else old
                                        })
                                    }
                                )
                            }
                        }
                }
            }
            val ready = stageIsReady(p)
            val blockedCrew = save.blockedCrewRoles()
            if (blockedCrew.isNotEmpty()) {
                Text("Resolve these crew bookings to continue: " +
                    blockedCrew.joinToString { it.name.lowercase().replace('_', ' ') } + ".")
            }

            if (stage == 1 && p.event && save.response == null) {
                if (ready) {
                    AlertDialog(onDismissRequest = {}, title = { Text("Equipment failure") },
                        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text("Choose a response to continue production.")
                            val committedCash = c.cash.toLong() - otherMovieReserve - p.plan.chargeableBase - extra
                            val responseCash = maxOf(
                                productionFundsAvailable(productionCash, p.plan.chargeableBase, payrollReserve, extra),
                                minOf(committedCash, responseReserve.toLong()),
                            )
                            if (responseCash < responseReserve) {
                                ProductionBridge()
                                TextButton(onClick = { tab = "Studio" }) { Text("Open studio recovery options") }
                            }
                            Response.entries.forEach { response ->
                                Button(enabled = responseCash >= p.plan.lock(response.cost), onClick = { advanceStage(p, response) }) {
                                    Text("${response.name} • ${CineCredits.lakh(p.plan.lock(response.cost))} • Left ${CineCredits.lakh(responseCash - p.plan.lock(response.cost))}")
                                }
                            }
                            Text("Your decision is saved and affects the final film.")
                        } }, confirmButton = {})
                }
            } else if (stage == 3) {
                Box(Modifier.fillMaxWidth().height(1.dp).bringIntoViewRequester(releaseRequester))
                if (p.plan.pricing > 0) {
                    val offer = ticketPlan ?: Rollout(Price.Standard,Price.Standard,3,Reach.Wide)
                    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
                        Text("Theatrical release strategy", style = MaterialTheme.typography.titleMedium)
                        Text(if (ticketPlan == null) "Automatic theatrical pricing and reach" else "Custom release",
                            style = MaterialTheme.typography.labelMedium)
                        Text("Tap a setting to change it.", style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(opening=offer.opening.nextPrice()) }) {
                                Column { Text("Opening price", style = MaterialTheme.typography.labelSmall); Text(offer.opening.toString(), style = MaterialTheme.typography.titleSmall) }
                            }
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(later=offer.later.nextPrice()) }) {
                                Column { Text("Later price", style = MaterialTheme.typography.labelSmall); Text(offer.later.toString(), style = MaterialTheme.typography.titleSmall) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(window=10-offer.window) }) {
                                Column { Text("Opening days", style = MaterialTheme.typography.labelSmall); Text("${offer.window} days", style = MaterialTheme.typography.titleSmall) }
                            }
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(reach=Reach.entries[(offer.reach.ordinal+1)%3]) }) {
                                Column { Text("Reach", style = MaterialTheme.typography.labelSmall); Text(offer.reach.toString(), style = MaterialTheme.typography.titleSmall) }
                            }
                        }
                        if(ticketPlan!=null) TextButton(onClick={ticketPlan=null}) { Text("Restore automatic") }
                    }
                }
                val gap = save.productionFundingGap()
                save.releaseDay?.takeIf { it > save.gameDay }?.let { day ->
                    val projected = save.projectedCashAtPremiere(day, save.activeCommitment())
                    Text("Projected cash after commitments and scheduled bills · ${CineCredits.lakh(projected)}")
                    if (projected < 0) Text("Some bills may go unpaid by this date. Check the finance dashboard.")
                }
                if (gap > 0) {
                    Text("Premiere funding shortfall · ${CineCredits.lakh(gap)}", color = MaterialTheme.colorScheme.error)
                    ProductionBridge()
                    TextButton(onClick = { tab = "Assets" }) { Text("Sell or mortgage a facility") }
                    TextButton(onClick = { tab = "Studio" }) { Text("Open studio recovery options") }
                }
                val earliest = maxOf(save.gameDay, save.stageReadyDay)
                val releaseCalendar = remember(earliest / 365) { ReleaseSeasonPlanner.around(earliest, "Telugu", 0) }
                ReleaseDatePicker(
                    releaseCalendar,
                    earliest, "Telugu", p.releaseAppeal(), 100, save.releaseDay, p.plan.genre, ::studioScreensOnDay,
                    directStreaming = save.ottDeal?.directStreaming == true,
                ) { day ->
                    val updated = OttValuation.reprice(save.copy(releaseDay = day))
                    if (store.write(updated)) save=updated else error="Save failed."
                }

            }
            var confirmCancel by remember(p.seed, stage) { mutableStateOf(false) }
            if (stage == 0) TextButton(onClick = { clockSpeed = 0; confirmCancel = true }) { Text("Cancel uncommitted production") }
            if (stage == 0 && confirmCancel) AlertDialog(onDismissRequest = { confirmCancel = false },
                title = { Text("Cancel ${p.plan.title}?") },
                text = { Text("The film, its cast and crew bookings and any signed streaming deal are removed. This cannot be undone. Story rights you bought stay yours.") },
                confirmButton = { TextButton(onClick = {
                    confirmCancel = false
                    val updated = save.copy(pending = null, stage = 0, response = null, crafts = emptyMap(), releaseDay = null, ottDeal = null, ottOffers = emptyList())
                    if (store.write(updated)) { save = updated; pending = null } else error = "Save failed."
                }) { Text("Cancel film") } },
                dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Keep film") } })
        } else {
            val ownedScripts = save.storyLibrary.owned
            val script = selectedScript?.takeIf { it in ownedScripts && it.genre == genre }
            val premise = originalPremise.trim().takeIf { originalSelected && it.isNotEmpty() }
            val hybrid = genrePlan(StoryGenre.valueOf(genre.name), secondaryGenres, c.completed, scale)
            val originalBrief = remember(premise, genre, originalScope, hybrid) {
                premise?.let { OriginalStoryPlanner.generate(it, genre, originalScope, hybrid.originalStoryFeatures()) }
            }
            val estimateDay = save.gameDay + (script?.detail?.days?.sum() ?: originalBrief?.days?.sum() ?: ProductionEventSchedule.baseDuration) + creativeControl.preproductionDaysAdjustment
            var searchCast by remember { mutableStateOf(false) }
            var searchedRole by remember { mutableStateOf<LeadRole?>(null) }
            val activeSupporting = supportingSelection.filterKeys { supportingCharacter(it, genre, script, originalBrief) != null }
            var chemistryTest by remember(cast, leadActress, genre, script) { mutableStateOf(false) }
            val testCost = if (chemistryTest) save.marketCost(CHEMISTRY_TEST_COST,save.gameDay) else 0
            val leadQuote = save.leadRemuneration(cast)
            val actressQuote = save.leadRemuneration(leadActress)
            val leadFee = save.marketCost(leadQuote.total, save.gameDay)
            val actressFee = save.marketCost(actressQuote.total, save.gameDay)
            val directorFee = save.marketCost(creativeControl.directorFee(director), save.gameDay)
            var searchDirectors by remember { mutableStateOf(false) }
            val supportingCast = activeSupporting.map { (role, talent) -> save.quoteSupportingCast(role, talent) }
            val payrollReserve = monthlyPayroll
            val contingency = Response.entries.minOf { it.cost }
            val castConflicts = (listOf(cast, leadActress) + activeSupporting.values).mapNotNull { actor ->
                save.slots.bookedProduction(actor)?.let { actor to it }
            }
            val directorConflict = save.slots.bookedProduction(director)
            val baseBudget = budget.toIntOrNull() ?: 0
            val draft = FilmPlan(title.trim(), genre, cast, director, baseBudget.coerceAtLeast(0), hybrid, creativeControl,
                supportingCast, chemistryTest, leadPremiumLakh = leadQuote.total - cast.fee, otherLead = leadActress,
                otherLeadPremiumLakh = actressQuote.total - leadActress.fee, itemizedBudget = true, indexTerms = save.marketEconomy, studioSaving = save.studioSaving, studioRebate = save.studioRebate, posterLooks = posterLooks.filterKeys { it == cast || it == leadActress }, posterStyle = posterStyle, pricing = if(save.marketEconomy) Prices.basis(save.gameDay) else 0).scoped(script, originalBrief)
            val sourcingBudget = productionFundsAvailable(productionCash, draft.chargeableBase, payrollReserve, contingency = contingency)
            val draftMarket = remember(save,draft,script,originalBrief,premise) {
                save.resourceMarket(Production(draft, false, c.seed, script = script, originalPremise = premise, originalBrief = originalBrief))
            }
            var sourcing by remember(draftMarket.copy(day = (draftMarket.day / 7) * 7, stageStarts = emptyMap())) { mutableStateOf(if (script != null && draft.ensemble!=null && save.requiresOwnedCrew)
                CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,Long.MAX_VALUE,baseBudget,draftMarket)
                else CraftSourcingPlan(emptyMap())) }
            var showDraftSourcing by remember { mutableStateOf(false) }
            val estimate = MovieBudgetEstimate(draft.chargeableBase, sourcing.cost, 0, contingency, save.unattributedStoryRights(script), draft.bufferFor(0))
            val financingRoom = sourcingBudget - sourcing.cost
            val planningBudget = estimate.crewLimit(baseBudget, sourcingBudget)
            fun openDraftSourcing() {
                clockSpeed = 0
                sourcing = contractedTalentCrafts.fold(sourcing) { plan, role ->
                    plan.assign(CraftStage.PRE_PRODUCTION, listOf(role), CraftInvestment.CONTRACTED_TALENT,
                        sourcingBudget, draftMarket) ?: plan
                }
                sourcing = CraftStage.entries.fold(sourcing) { plan, stage ->
                    plan.reserveInHouse(stage, sourcingBudget, draftMarket)
                }
                showDraftSourcing = true
            }
            val hasStory = script != null || premise != null
            val missingCrew = FilmCraft.entries.filterNot { it in sourcing.assignments }
            val leadsAvailable = cast in castRoster && leadActress in castRoster &&
                castConflicts.isEmpty() && activeSupporting.all { (role, talent) ->
                    generation.canCastSupporting(role, talent) && save.talentRoster.isAvailable(talent, c.completed)
                }
            val directorAvailable = director in directorRoster && directorConflict == null
            val guide = DraftGuidance.from(title.isNotBlank(), hasStory, leadsAvailable, directorAvailable,
                baseBudget >= draft.minimumCost && financingRoom >= 0,
                if (save.requiresOwnedCrew) missingCrew.size else 0, FilmCraft.entries.size, estimate.total > baseBudget)
            val scope = rememberCoroutineScope()
            val titleFocus = remember { FocusRequester() }
            var planningSection by rememberSaveable { mutableStateOf<String?>(null) }
            val startAnchor = remember { BringIntoViewRequester() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Film planning", style = MaterialTheme.typography.titleMedium)
                FilterChip(selected = guidedMode, onClick = {
                    guidedMode = !guidedMode
                    guidancePrefs.edit { putBoolean(slot, guidedMode) }
                }, label = { Text("Guided") })
            }
            if (guidedMode) EmpireGuidanceCard(guide) {
                when (guide.next) {
                    DraftStep.TITLE -> titleFocus.requestFocus()
                    DraftStep.STORY -> planningSection = "Story"
                    DraftStep.LEADS -> {
                        planningSection = "Cast"
                    }
                    DraftStep.DIRECTOR -> planningSection = "Director"
                    DraftStep.BUDGET -> planningSection = "Budget"
                    DraftStep.CREW -> openDraftSourcing()
                    DraftStep.START -> scope.launch { startAnchor.bringIntoView() }
                }
            }
            OutlinedTextField(title, { title = it }, label = { Text("Movie title") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus))
            val planningTiles = listOf(
                Triple("Story", script?.title ?: if (hasStory) "Original story" else "Choose story", hasStory),
                Triple("Cast", "${cast.displayName} / ${leadActress.displayName}", leadsAvailable),
                Triple("Director", director.displayName, directorAvailable),
                Triple("Budget", CineCredits.lakh(baseBudget), baseBudget >= draft.minimumCost && financingRoom >= 0),
                Triple("Film crew", if (save.requiresOwnedCrew) "${sourcing.assignments.size}/${FilmCraft.entries.size} assigned" else "Included", !save.requiresOwnedCrew || missingCrew.isEmpty()),
                Triple("Release forecast", empireCalendarDate(estimateDay), hasStory)
            )
            val readyTiles = planningTiles.count { it.third }
            EmpirePanel(Modifier.fillMaxWidth(), accent = if (readyTiles == planningTiles.size) EmpireMint else MaterialTheme.colorScheme.primary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Planning checklist", style = MaterialTheme.typography.titleSmall)
                    Text("$readyTiles / ${planningTiles.size}", style = MaterialTheme.typography.labelLarge)
                }
                LinearProgressIndicator(progress = { readyTiles.toFloat() / planningTiles.size },
                    modifier = Modifier.fillMaxWidth().height(6.dp), color = EmpireMint)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpireMetric("Estimated cost", CineCredits.lakh(estimate.total), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    EmpireMetric("Remaining to fund", CineCredits.lakh(estimate.remaining), EmpireLilac, Modifier.weight(1f))
                }
                Text("Release forecast · ${empireCalendarDate(estimateDay)}", style = MaterialTheme.typography.labelMedium)
                if (readyTiles < planningTiles.size) Text("Review: " + planningTiles.filterNot { it.third }.joinToString { it.first },
                    style = MaterialTheme.typography.bodySmall)
            }
            planningTiles.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (label, summary, ready) ->
                        Button(
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 1.dp),
                            onClick = {
                                if (label == "Film crew" && save.requiresOwnedCrew && hasStory) openDraftSourcing()
                                else planningSection = label
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 76.dp).testTag("planning-tile-$label"),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                if (label == "Cast") Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    CelebrityInitials(cast.profile(), 36.dp, save.gameDay)
                                    CelebrityInitials(leadActress.profile(), 36.dp, save.gameDay)
                                }
                                if (label == "Director") CelebrityInitials(director.profile(), 36.dp, save.gameDay)
                                Text(summary, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                                Text(if (ready) "Ready" else "Review", color = if (ready) EmpireMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            if (planningSection == "Story") EmpirePlanningWindow("Story and genre", { planningSection = null }) {
            Text("Story · required", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = originalSelected, onClick = {
                    originalSelected = true
                    selectedScript = null
                }, label = { Text("Write your own premise") })
                (listOfNotNull(script) + ownedScripts.filterNot { it == script }.take(4)).forEach { owned ->
                    FilterChip(selected = owned == script, onClick = { chooseScript(owned) },
                        enabled = save.activeAdaptation(owned) == null, label = { Text(owned.title) })
                }
            }
            if (originalSelected) {
                Text("Describe your movie. The game estimates cast, locations, crew and shooting requirements from your genre and words. No story rights fee.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(originalPremise, { originalPremise = it.take(240) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Story premise") }, maxLines = 3)
                originalBrief?.let { brief ->
                    Text("Production scope", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = originalScope == null, onClick = { originalScope = null }, label = { Text("Auto") })
                        StoryProductionScope.entries.forEach { option ->
                            FilterChip(selected = originalScope == option, onClick = { originalScope = option }, label = { Text(option.label) })
                        }
                    }
                    OriginalStoryOverview(brief, baseCost = draft.minimumCost, crewBooked = sourcing.cost,
                        prepAdjustment = draft.creativeControl.preproductionDaysAdjustment)
                }
            }
            script?.let {
                Text(it.premise)
                c.difficulty.planningRating(it.scriptQuality)?.let { rating -> Text("Script · $rating") }
            }
            Button(onClick = { showScripts = true }, elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)) { Text("Buy existing script") }
            Text("Genre · ${empireCalendarDate(estimateDay)} forecast", style = MaterialTheme.typography.titleSmall)
            val genreSignals = MarketIntelligence.genreSignals(save.gameDay, estimateDay, c.rivals)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                genreSignals.forEach { signal ->
                    FilterChip(
                        selected = genre == signal.genre,
                        onClick = {
                            genre = signal.genre
                            if (selectedScript?.genre != genre) selectedScript = null
                        },
                        label = { Text("${signal.genre.name} · ${signal.demandAtPremiere}%") }
                    )
                }
            }
            val signal = genreSignals.first { it.genre == genre }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmpireMetric("Demand today", "${signal.demandToday}%", EmpireMint, Modifier.weight(1f).testTag("genre-demand-today"))
                EmpireMetric("Rival studios", "${signal.rivalsFocused}", EmpireLilac, Modifier.weight(1f).testTag("genre-rival-count"))
            }
            val primaryGenre = StoryGenre.valueOf(genre.name)
            val blend = genrePlan(primaryGenre, secondaryGenres, c.completed, scale)
            val extras = blend?.genres.orEmpty().drop(1)
            EmpireGameplayAction("Extra genres · " + if (extras.isEmpty()) "None" else extras.joinToString { it.name },
                "Add up to two unlocked genres. A sports comedy can reach sports fans and may need stunt workers.") {
                genrePopup = true
            }
            if (genrePopup) AlertDialog(onDismissRequest = { genrePopup = false }, title = { Text("Mix in other genres") },
                text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text("Release your first film to unlock Sports and College. Other types unlock as you make more films.")
                    StoryGenre.entries.filter { it != primaryGenre }.forEach { option ->
                        val unlocked = c.completed >= option.unlockAfter()
                        val selected = option in extras
                        FilterChip(selected = selected, enabled = unlocked && (selected || extras.size < 2),
                            onClick = { secondaryGenres = if (selected) extras - option else extras + option },
                            label = {
                                val label = option.name.lowercase().replace('_', '-').replaceFirstChar { it.titlecase() }
                                Text(if (unlocked) label else "$label · ${option.unlockAfter()} films")
                            })
                    }
                } }, confirmButton = { TextButton(onClick = { genrePopup = false }) { Text("Done") } })
            if (blend != null && extras.isNotEmpty()) {
                val forecast = ((blend.audienceAdjustment(estimateDay) - 1.0) * 100).toInt()
                Text("Audience forecast change: $forecast%")
                val extraNeeds = extras.flatMap { it.needs }.toSet() - primaryGenre.needs
                if (extraNeeds.isNotEmpty()) Text("Extra crew or gear: ${extraNeeds.sorted().joinToString()}")
            }
            if (c.completed >= 3) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    ProductionScale.values().forEach { s -> FilterChip(scale == s,{ scale = s },{ Text(s.name) }) }
                }
            }
            }
            val leadQuoteFor: (Talent) -> Int = { save.marketCost(save.leadRemuneration(it).total,save.gameDay) }
            if (planningSection == "Cast") EmpirePlanningWindow("Cast", { planningSection = null }) {
            Text("Lead actor", style = MaterialTheme.typography.titleMedium)
            EmpireCastingCards(castRoster.filter { it.role == LeadRole.ACTOR }, cast, Talent::profile, ::selectLead,
                Modifier.testTag("lead-cast-roster"), save.slots::bookedProduction, save.gameDay, leadQuoteFor) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = cast.profile() }) { Text(cast.displayName) }
                OutlinedButton(onClick = { searchedRole = LeadRole.ACTOR; searchCast = true }) { Text("Find lead talent") }
            }
            Text("Lead actress")
            EmpireCastingCards(castRoster.filter { it.role == LeadRole.ACTRESS }, leadActress, Talent::profile, ::selectLead,
                Modifier.testTag("lead-actress-roster"), save.slots::bookedProduction, save.gameDay, leadQuoteFor) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = leadActress.profile() }) { Text(leadActress.displayName) }
                OutlinedButton(onClick = { searchedRole = LeadRole.ACTRESS; searchCast = true }) { Text("Find lead actress") }
            }
            HorizontalDivider()
            EmpireSection("Poster preview", "Add photos in different clothes to a lead's album. The poster picks the look that suits your story, or you can choose one yourself.")
            EmpirePremierePoster(posterDraft(draft, save.studioIdentity, script, premise.takeIf { script == null }), onLooks = { posterLooks = it }, onStyle = { posterStyle = it })
            if (searchCast) {
                EmpireRosterPicker(
                    title = searchedRole?.label ?: "Lead talent",
                    entries = generation.performers.filter { save.talentRoster.canBrowse(it) &&
                        (searchedRole == null || it.role == searchedRole) }.map { talent ->
                        RosterPickerEntry(talent, talent.profile(), talent.requiredFilms,
                            save.slots.bookedProduction(talent)?.production?.plan?.title)
                    },
                    selected = if (searchedRole == LeadRole.ACTRESS) leadActress else cast,
                    completedFilms = c.completed,
                    onSelect = { selectLead(it); searchCast = false },
                    onDismiss = { searchCast = false },
                    scoutingLeads = generation.performers.count { !save.talentRoster.canBrowse(it) },
                    difficulty = c.difficulty,
                    quoteFor = leadQuoteFor,
                    visible = selectedCelebrity == null,
                    gameDay = save.gameDay,
                    onProfile = { selectedCelebrity = it }
                )
            }
            script?.let {
                Text("Lead role: ${it.lead}")
                listOf(cast, leadActress).forEach { lead ->
                    c.difficulty.castingFit(it.suitability(lead))?.let { fit -> Text("${lead.displayName} · $fit") }
                }
            }
            if (script != null || premise != null) {
                script?.detail?.let { Text(it.brief) }
                originalBrief?.let { brief ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EmpireMetric("Supporting roles", brief.roles.size.toString(), EmpireLilac, Modifier.weight(1f))
                        EmpireMetric("Background cast", brief.background.toString(), EmpireMint, Modifier.weight(1f))
                    }
                }
                val supportingFeePool = (budget.toIntOrNull() ?: 0) - leadFee - actressFee - directorFee - testCost - 60
                EmpireSupportingCastPicker(
                    activeSupporting, setOf(cast, leadActress), genre, script, save.talentRoster, generation, save.slots, c,
                    director, supportingFeePool, onProfile = { selectedCelebrity = it }, quote = save::quoteSupportingCast, profileOpen = selectedCelebrity != null, originalBrief = originalBrief, gameDay = save.gameDay
                ) { supportingSelection = it }
                FilterChip(selected = chemistryTest, onClick = { chemistryTest = !chemistryTest },
                    label = { Text("Test lead chemistry · ${CineCredits.lakh(CHEMISTRY_TEST_COST)}") })
                if (chemistryTest) {
                    val chemistry = castChemistry(cast, leadActress, genre, script, originalBrief)
                    if (c.difficulty != EconomicDifficulty.EXPERT) Text(
                        if (c.difficulty == EconomicDifficulty.ACCESSIBLE) "${chemistry.label} · Rehearsal adds 1 quality point"
                        else "${chemistry.label} · Rehearsal may help"
                    ) else Text("Screen test and rehearsal booked in the estimate.")
                }
            }
            }
            if (planningSection == "Director") EmpirePlanningWindow("Director", { planningSection = null }) {
            Text("Director", style = MaterialTheme.typography.titleMedium)
            EmpireCastingCards(directorRoster, director, Director::profile, { director = it },
                booking = save.slots::bookedProduction, gameDay = save.gameDay,
                quoteFor = creativeControl::directorFee) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = director.profile() }) { Text(director.displayName) }
                OutlinedButton(onClick = { searchDirectors = true }) { Text("Find a director") }
            }
            if (searchDirectors) {
                EmpireRosterPicker(
                    title = "Directors",
                    entries = generation.directors.map { person ->
                        RosterPickerEntry(person, person.profile(), person.requiredFilms,
                            save.slots.bookedProduction(person)?.production?.plan?.title)
                    },
                    selected = director,
                    completedFilms = c.completed,
                    onSelect = { director = it; searchDirectors = false },
                    onDismiss = { searchDirectors = false },
                    difficulty = c.difficulty,
                    quoteFor = creativeControl::directorFee,
                    visible = selectedCelebrity == null,
                    gameDay = save.gameDay,
                    onProfile = { selectedCelebrity = it }
                )
            }
            DirectorCreativeControlPicker(creativeControl, director, genre, c.difficulty) { creativeControl = it }
            }
            castConflicts.forEach { (actor, booking) -> Text("${actor.displayName} is assigned to ${booking.production.plan.title}.") }
            directorConflict?.let { Text("${director.displayName} is assigned to ${it.production.plan.title}.") }
            if (planningSection == "Budget") EmpirePlanningWindow("Budget", { planningSection = null }) {
            EmpireBudgetPlanner(estimate, draft, financingRoom, releaseCrewCost(sourcing.assignments, sourcing.fees),
                onBudget = { budget = it }, draftBudget = budget,
                completeQuote = !save.requiresOwnedCrew || missingCrew.isEmpty(),
                onOptimize = if (save.requiresOwnedCrew && hasStory) ::openDraftSourcing else null,
                onAdoptEstimate = if (estimate.total <= Int.MAX_VALUE) { { budget = estimate.total.toString() } } else null,
                forecast = if (hasStory && (missingCrew.isEmpty() || !save.requiresOwnedCrew)) {
                    remember(save, draft, script, originalBrief, sourcing, estimateDay) {
                        save.previewTheatricalRevenue(
                            Production(draft, false, 0, script = script, craftFees = sourcing.fees, originalPremise = premise, originalBrief = originalBrief), sourcing.assignments, estimateDay)
                    }
                } else null,
            )
            }
            if (planningSection == "Film crew") EmpirePlanningWindow("Film crew", { planningSection = null }) {
                Text(if (!save.requiresOwnedCrew) "Crew is included in this career mode." else "Choose a story before planning the crew.")
            }
            if (planningSection == "Release forecast") EmpirePlanningWindow("Release forecast", { planningSection = null }) {
                Text("Estimated premiere: ${empireCalendarDate(estimateDay)}")
                Text("The release date is booked during production. This forecast may change with delays.")
            }
            if (save.requiresOwnedCrew) {
                if (showDraftSourcing) {
                    EmpireCraftSourcing(CraftStage.PRE_PRODUCTION, sourcing, sourcingBudget, baseBudget, draftMarket,
                        difficulty = c.difficulty,
                        production = Production(draft, false, c.seed, script = script, originalPremise = premise, originalBrief = originalBrief),
                        onAssign = { roles, source ->
                            sourcing.assign(CraftStage.PRE_PRODUCTION, roles, source, sourcingBudget, draftMarket)?.let { sourcing = it }
                        },
                        onApplyPlan = { sourcing = it },
                        onDismiss = { showDraftSourcing = false },
                        planningBudget = planningBudget)
                }
            }
            val greenlightBlock = when {
                save.rentalBlockedUntil() != null -> "Studio assets are rented until ${empireCalendarDate(save.rentalBlockedUntil()!!)}. Prepare your movie now and start after the booking ends."
                title.isBlank() -> "Give your movie a name."
                script == null && premise == null -> "Pick a story or write one sentence about your movie."
                cast !in castRoster || leadActress !in castRoster ->
                    "Choose lead actors who are available for this production."
                activeSupporting.any { (role, talent) ->
                    !generation.canCastSupporting(role, talent) || !save.talentRoster.isAvailable(talent, c.completed)
                } -> "Choose available supporting cast. Retired performers can only take eligible special appearances."
                director !in directorRoster -> "Choose a director who can work with your studio."
                castConflicts.isNotEmpty() || directorConflict != null ->
                    "Choose people who aren’t booked on another movie."
                baseBudget < draft.minimumCost -> "Set a target of at least ${CineCredits.lakh(draft.minimumCost)} for the booked cast and core operations."
                save.requiresOwnedCrew && missingCrew.isNotEmpty() ->
                    "${missingCrew.size} crew assignments are missing. Open Plan film crew to see which jobs need people."
                financingRoom < 0 -> "The studio cannot fund the remaining payments after other commitments. Review crew savings or change the cast."
                else -> null
            }
            if (greenlightBlock != null) {
                EmpirePanel(accent = EmpireMint) {
                    Text("Before you start", style = MaterialTheme.typography.titleSmall)
                    Text(greenlightBlock)
                }
            }
            val remaining = baseBudget.toLong() - estimate.total
            val projected = save.projectedCashAtPremiere(estimateDay, estimate.remaining)
            if (projected < 0) Text("Projected cash after premiere and scheduled bills: ${CineCredits.lakh(projected)}. Review crew or cast costs.")
            var confirmOverrun by remember(draft, sourcing) { mutableStateOf(false) }
            fun startProduction(approved: FilmPlan = draft) {
                val updated = save.greenlight(approved, script, premise, estimateDay, sourcing, originalBrief)
                if (updated == null) {
                    error = "Review story rights, bookings, and available funds before greenlight."
                } else if (store.write(updated)) {
                    save = updated
                    pending = updated.pending
                    clockSpeed = 1
                    error = ""
                    showCinematicCue(EmpireCinematicCue.GREENLIGHT)
                    selectedScript = null
                    originalSelected = false
                    originalPremise = ""
                    originalScope = null
                    posterLooks = emptyMap()
                    posterStyle = null
                    supportingSelection = emptyMap()
                    secondaryGenres = emptyList()
                } else error = "Save failed."
            }
            Box(Modifier.bringIntoViewRequester(startAnchor)) {
                EmpireGreenlightAction(enabled = greenlightBlock == null,
                    onClick = { if (remaining < 0) confirmOverrun = true else startProduction() })
            }
            if (confirmOverrun) AlertDialog(
                onDismissRequest = { confirmOverrun = false },
                title = { Text("Start over budget?") },
                text = { Text("Estimated total ${CineCredits.lakh(estimate.total)}. ${CineCredits.lakh(estimate.remaining)} remains to fund, and ${CineCredits.lakh(estimate.paidRights)} was paid. Starting approves this total as the revised target. You can review crew savings first.") },
                confirmButton = {
                    Button(enabled = estimate.total <= Int.MAX_VALUE, onClick = {
                        confirmOverrun = false
                        startProduction(draft.copy(budget = estimate.total.toInt()))
                    }) { Text("Start anyway") }
                },
                dismissButton = { TextButton(onClick = { confirmOverrun = false }) { Text("Review budget") } },
            )

        }
        }
            if (showScripts) StoryMarketplaceDialog(
                day = save.gameDay, marketEconomy = save.marketEconomy,
                difficulty = c.difficulty,
                library = save.storyLibrary,
                activeAdaptation = save::activeAdaptation,
                adaptations = save.adaptationCounts(),
                spendableCash = studioSpendingCash,
                error = error,
                onBuy = { script ->
                    val updated = save.acquireStory(script, studioSpendingCash)
                    if (updated != null) {
                        if (store.write(updated, reason = "Story rights · ${script.title}")) {
                            save = updated
                            error = ""
                        } else error = "Save failed."
                    }
                },
                onSell = { script ->
                    val updated = save.sellStory(script)
                    if (updated != null) {
                        if (store.write(updated, reason = "Story resale · ${script.title}")) {
                            if (selectedScript == script) selectedScript = null
                            save = updated
                            error = ""
                        } else error = "Save failed."
                    }
                },
                onUse = if (pending == null) ::chooseScript else null,
                onDismiss = { showScripts = false },
            )
        if (tab == "Market") {
            val marketDate = pending?.timelineSnapshot(save.stage, save.stageReadyDay, save.gameDay, save.releaseDay)?.forecastReleaseDay
                ?: save.releaseDay
            EmpireMarketLanding(save.gameDay, onStories = { showScripts = true })
            EmpireMarketDashboard(save.gameDay, c, save.history, marketDate, movie = pending,
                directStreaming = save.ottDeal?.directStreaming == true, studioScreensAt = ::studioScreensOnDay,
                rivalCredits = save.rivalFilmCredits) { tab = "Produce" }
            var archive by remember { mutableStateOf<String?>(null) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { archive = "Performers" }) { Text("Past actors and actresses") }
                OutlinedButton(onClick = { archive = "Directors" }) { Text("Past directors") }
            }
            fun openArchiveProfile(profile: CelebrityProfile) {
                archive = null
                selectedCelebrity = profile
            }
            val year = careerYear(save.gameDay)
            if (archive == "Performers") {
                EmpireRosterPicker(
                    title = "Past actors and actresses",
                    entries = Talent.entries.filter { it.debutYear <= year && it !in generation.performers }.map {
                        val status = save.careerStatus(it)
                        RosterPickerEntry(it, it.profile(), 0, details = if (status == TalentCareerStage.RETIRED)
                            "Retired · View career" else "Outside active roster · View career")
                    },
                    selected = null, completedFilms = c.completed,
                    onSelect = { openArchiveProfile(it.profile()) }, onDismiss = { archive = null },
                    gameDay = save.gameDay, browseOnly = true,
                )
            } else if (archive == "Directors") {
                EmpireRosterPicker(
                    title = "Past directors",
                    entries = Director.entries.filter { it.debutYear <= year && it !in generation.directors }.map {
                        val status = save.careerStatus(it)
                        RosterPickerEntry(it, it.profile(), 0, details = if (status == TalentCareerStage.RETIRED)
                            "Retired · View career" else "Outside active roster · View career")
                    },
                    selected = null, completedFilms = c.completed,
                    onSelect = { openArchiveProfile(it.profile()) }, onDismiss = { archive = null },
                    gameDay = save.gameDay, browseOnly = true,
                )
            }
            Text("Talent scouting", style = MaterialTheme.typography.titleLarge)
            val roster = save.talentRoster
            val prospect = roster.prospect(save.rosterSeed, save.gameDay, c.completed)
            val scoutingCash = studioSpendingCash
            if (prospect == null) {
                val nextUnlock = roster.nextScoutingUnlock(c.completed)
                Text(if (nextUnlock == null) "All scouting prospects are available for casting."
                    else "More scouting prospects open after $nextUnlock released films.")
            }
            else if (save.gameDay < roster.nextScoutingDay) Text("Next scouting session opens ${empireCalendarDate(roster.nextScoutingDay)}.")
            else {
                Text("${prospect.displayName} • Skill ${prospect.skill} • Audience appeal ${prospect.appeal}")
                Text("Casting fee ${CineCredits.lakh(prospect.fee)}. Scouting adds this person to your casting roster.")
                Button(enabled = scoutingCash >= TalentRoster.SCOUT_COST, onClick = {
                    val updatedRoster = save.talentRoster.discover(prospect, save.rosterSeed, save.gameDay, scoutingCash, save.career.completed)
                    if (updatedRoster != null) {
                        val updated = save.copy(
                            career = save.career.copy(cash = save.career.cash - TalentRoster.SCOUT_COST),
                            accounts = save.accounts.record(-TalentRoster.SCOUT_COST.toLong()),
                            talentRoster = updatedRoster,
                        )
                        if (store.write(updated)) { save = updated; error = "" } else error = "Save failed."
                    }
                }) { Text("Scout ${prospect.displayName} • ${CineCredits.lakh(TalentRoster.SCOUT_COST)}") }
            }
        }
        if (tab == "Assets" && productionBooked) {
            Text(if (fundingRecovery) "Sell an eligible asset or borrow against a facility to fund production."
                else "Finish current productions to change studio assets.")
        }
        if (tab == "Assets" && (!productionBooked || fundingRecovery)) {
        var assetSection by rememberSaveable { mutableStateOf("Equipment") }
        LaunchedEffect(fundingRecovery, deadlineJump?.key) {
            if (fundingRecovery || deadlineJump?.key?.startsWith("booking:") == true) assetSection = "Equipment"
        }
        EmpireAssetsLanding(save, assetSection, onSelect = { assetSection = it }, onCrafts = ::openCraftStaff)
        if (assetSection == "Theaters") {
        Text("Theater business", style = MaterialTheme.typography.titleLarge)
        EmpireSection("Theater occupancy", "Occupancy estimates the share of seats filled. At 60%, a 100-seat screening sells about 60 tickets. The studio only receives its contracted share.")
        if (save.theaters.isNotEmpty()) {
            val nextBillDay = (save.gameDay + 1..save.gameDay + 32).first(BusinessCalendar::monthBoundary)
            val open = save.theaters.count { it.operating(save.gameDay) }
            val available = StudioExhibition.availableScreens(save.gameDay, save.theaters, save.history, false)
            EmpirePanel(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth()) {
                    EmpireMetric("Open screens", "$open", EmpireLilac, Modifier.weight(1f))
                    EmpireMetric("Available for premiere", "$available", EmpireMint, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth()) {
                    EmpireMetric("Reserved today", "${open - available}", EmpireLilac, Modifier.weight(1f))
                    EmpireMetric("Under construction", "${save.theaters.size - open}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
                Text("Next theater bill · ${CineCredits.lakh(save.monthlyTheaterBills(nextBillDay))} · ${empireCalendarDate(nextBillDay)}", style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress = { if (open == 0) 0f else (available.toFloat() / open).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(), color = EmpireMint)
            }
        }
        save.theaters.forEachIndexed { index, t ->
            key(t.id) {
            var confirmExit by remember { mutableStateOf(false) }
            EmpirePanel(Modifier.fillMaxWidth()) {
            // Hide generated storage IDs, preserve explicitly named legacy halls.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmpireAssetThumbnail("theater:${t.id}", "theater")
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (t.id.matches(Regex("Cinema [0-9a-fA-F]{8}"))) "Cinema ${index + 1}" else t.id,
                        style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(t.city?.label, performanceLabel(t.acquisition.name)).joinToString(" · "), style = MaterialTheme.typography.labelMedium)
                    Text(if (t.operating(save.gameDay)) "Open" else "Opens ${empireCalendarDate(t.openingDay)}",
                        color = if (t.operating(save.gameDay)) EmpireMint else MaterialTheme.colorScheme.primary)
                }
            }
            if (!t.operating(save.gameDay)) Text("${t.openingDay - save.gameDay} days until opening", style = MaterialTheme.typography.bodySmall)
            Text("Monthly when open · ${CineCredits.lakh(save.marketCost(t.monthly,save.gameDay))}", style = MaterialTheme.typography.bodySmall)
            val exitValue = save.marketCost(StudioEvents.resale(t),save.gameDay)
            OutlinedButton(onClick = { clockSpeed = 0; confirmExit = true }) {
                Text("Sell / exit · ${CineCredits.lakh(exitValue)}")
            }
            if (confirmExit) AlertDialog(onDismissRequest = { confirmExit = false },
                title = { Text("Exit theater?") },
                text = { Text("Receive ${CineCredits.lakh(exitValue)} and remove this theater. An open theater reduces your private screen capacity when sold.") },
                confirmButton = { TextButton(onClick = {
                    if (save.theaters.any { it.id == t.id }) {
                        val updated = save.copy(theaters = save.theaters.filterNot { it.id == t.id },
                            career = save.career.copy(cash = Math.addExact(save.career.cash, exitValue)))
                        if (store.write(updated)) { save = updated; error = "" } else error = "Save failed."
                    }
                    confirmExit = false
                }) { Text("Confirm exit") } },
                dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Cancel") } })
            }
            }
        }
        var theaterCity by rememberSaveable { mutableStateOf(TheaterCity.GUNTUR) }
        val cityCount = save.theaterCount(theaterCity)
        Text("Open a new theater", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TheaterCity.entries.forEach { city ->
                FilterChip(selected = theaterCity == city, onClick = { theaterCity = city }, label = { Text(city.label) })
            }
        }
        Text("Prices and earnings depend on the city. ${theaterCity.label} has room for ${theaterCity.limit} of your theaters. You have $cityCount there. A theater takes at least four full years to earn back its price, so treat it as a slow, steady income.",
            style = MaterialTheme.typography.bodySmall)
        if (save.marketEconomy) Text(save.buildingMarketNews(), style = MaterialTheme.typography.bodySmall)
        TheaterAcquisition.entries.forEach { mode ->
            val price = save.theaterPrice(theaterCity, mode)
            OutlinedButton(enabled = !productionBooked && cityCount < theaterCity.limit && studioSpendingCash >= price, onClick = {
                val updated = save.openTheater("Cinema ${java.util.UUID.randomUUID().toString().take(8)}", theaterCity, mode, studioSpendingCash.toLong())
                if (updated != null && store.write(updated)) { save = updated; error = "" } else error = "Save failed."
            }) { Text("${performanceLabel(mode.name)} in ${theaterCity.label} · ${CineCredits.lakh(price)}") }
            Text("${if (mode.buildDays == 0) "Opens immediately" else "Opens in ${mode.buildDays} days"} · up to ${CineCredits.lakh(save.marketCost(theaterCity.yearlyPotential(mode), save.gameDay))} profit a year after bills · ${CineCredits.lakh(save.marketCost(theaterCity.monthly(mode), save.gameDay))} monthly bill",
                style = MaterialTheme.typography.bodySmall)
        }
        }
        if (assetSection == "Relationships") {
        Text("Celebrity relationships", style = MaterialTheme.typography.titleLarge)
        EmpireRosterPages(castRoster) { talent ->
            TextButton(onClick = { selectedCelebrity = talent.profile() }) { Text(talent.displayName) }
            OutlinedButton(enabled=studioSpendingCash>=5,onClick={
                val updated=save.copy(relationships=save.relationships.gift(talent.name,5),career=c.copy(cash=c.cash-5))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("Gift ${talent.displayName} • 5K CC • Trust ${save.relationships.score(talent.name)}") }
        }
        }
        if (assetSection == "Equipment") {
        Text("Asset marketplace", style = MaterialTheme.typography.titleLarge)
        val year = empireCalendarYear(save.gameDay)
        val discovered = setOf("digital4k","largeformat","ledstage") + save.research +
            EmpireTechnologyRoadmap.variants.filter { it.generation.year == 2026 }.map { it.technology.id }
        val industry = IndustryTechnology(year, discovered)
        Text("Industry year: $year")
        var category by remember { mutableStateOf("camera") }
        var page by remember(category) { mutableIntStateOf(0) }
        Text("Browse asset categories")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EmpireTechnologyRoadmap.families.forEach { f -> FilterChip(category == f.id, { category = f.id }, { Text(f.id) }) }
        }
        val achievements = save.technologyAchievements()
        val eligibility = AssetEligibility(c.completed, achievements)
        val inventory = EmpireAssetCatalog.initialAssets(industry).filter { a -> save.owned.none { it.id == a.id } } + save.owned
        val economy = AssetEconomy(inventory, c.rivals.associate { it.name to it.cash } + ("player" to c.cash)).releaseBookings(save.gameDay)
        fun transact(rental: Boolean = false, action: () -> AssetEconomy) {
            try {
                val result = action()
                val playerCash = result.balances.getValue("player")
                val accounts = if (rental) save.accounts.record(playerCash.toLong() - c.cash) else save.accounts
                val updated = save.copy(accounts = accounts, career = c.copy(cash = playerCash, rivals = c.rivals.map { it.copy(cash = result.balances[it.name] ?: it.cash) }),
                    owned = result.assets.filter { it.owner != null })
                if (store.write(updated, reason = if (rental) "Facility rental" else "Facility transaction")) { save = updated; error = ""; audio.event("purchase") } else error = "Save failed."
            } catch (e: Exception) { error = e.message ?: "Asset transaction failed." }
        }
        var rentalsOpen by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { clockSpeed = 0; rentalsOpen = true }) { Text("Rental business") }
        if (rentalsOpen) {
            var selectedId by remember { mutableStateOf<String?>(null) }
            var rentalDays by remember { mutableIntStateOf(30) }
            val assets = economy.assets.filter { it.owner == "player" }
            val selected = assets.firstOrNull { it.id == selectedId }
            val quotedState = save
            val quote = selected?.let { economy.rentalQuote(it, quotedState.gameDay, rentalDays) }
            val idle = pending == null && save.slots.movies.isEmpty()
            AlertDialog(onDismissRequest = { rentalsOpen = false }, title = { Text("Rental business") },
                text = {
                    Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Business manager · Review equipment bookings")
                        if (assets.isEmpty()) Text("Buy a studio asset to receive rental offers.")
                        assets.forEach { asset ->
                            val name = EmpireAssetCatalog.allTechnologies.first { it.id == asset.technologyId }.name
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Switch(checked = asset.autoRental, onCheckedChange = { enabled ->
                                    transact { economy.copy(assets = economy.assets.map { if (it.id == asset.id) it.copy(autoRental = enabled) else it }) }
                                })
                                Text("Auto-rent $name")
                            }
                            if (asset.renter != null) {
                                Text("$name · ${asset.renter} until ${empireCalendarDate(asset.bookedUntil)}")
                            } else if (asset.debt == 0) {
                                FilterChip(selected = selectedId == asset.id, onClick = { selectedId = asset.id },
                                    label = { Text("$name · available") })
                            } else Text("$name · used as loan security")
                        }
                        if (selected != null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(10, 20, 30).forEach { days ->
                                    FilterChip(selected = days == rentalDays, onClick = { rentalDays = days },
                                        label = { Text("$days days") })
                                }
                            }
                            if (quote == null) Text("No rival can fund these terms today.")
                            else {
                                Text("${quote.renter} offers ${CineCredits.lakh(quote.fee)} up front.")
                                Text("${empireCalendarDate(quote.startDay)} to ${empireCalendarDate(quote.endDay)}")
                                Text("Regular maintenance continues while the asset is booked.")
                            }
                        }
                        if (!idle) Text("Finish or cancel your productions before making a new rental booking.")
                    }
                }, confirmButton = {
                    Button(enabled = quote != null && idle, onClick = {
                        if (quote != null && idle && selectedId == selected.id && save === quotedState) {
                            selectedId = null
                            transact(rental = true) {
                                economy.rent(selected.id, quote.renter, quote.startDay, quote.days, quote.fee)
                            }
                        }
                    }) { Text("Accept booking") }
                }, dismissButton = { TextButton(onClick = { rentalsOpen = false }) { Text("Close") } })
        }
        Text("Research and development")
        val candidates = EmpireTechnologyRoadmap.variants.filter { v ->
            v.category == category && v.technology.id !in discovered &&
                v.technology.earliestYear <= year && discovered.containsAll(v.technology.prerequisites)
        }
        if (candidates.isEmpty()) Text("No research available in this category yet.")
        candidates.take(5).forEach { v ->
            val cost = v.generation.crewTraining * 20
            val qualified = c.completed >= v.technology.requiredFilms &&
                achievements.containsAll(v.technology.requiredAchievements)
            Text(v.technology.name + " • Research ${CineCredits.lakh(cost)}")
            Button(enabled = !productionBooked && qualified && c.cash >= cost, onClick = {
                val result = EmpireTechnologyRoadmap.discover(industry,v.technology.id,v.generation.crewTraining*100)
                val updated = save.copy(career = c.copy(cash = c.cash-cost), research = save.research + (result.discovered-discovered))
                if (store.write(updated)) { save = updated; error = "" } else error = "Save failed."
            }) { Text("Develop technology") }
        }
        var auctionAsset by remember { mutableStateOf<StudioAsset?>(null) }
        var bidText by remember { mutableStateOf("") }
        auctionAsset?.let { asset ->
            val technology = EmpireAssetCatalog.allTechnologies.first { it.id == asset.technologyId }
            // Prototype rival experience follows industry rounds until individual careers are implemented.
            val bidders = listOf(AssetBidder("player",eligibility,0,emptySet())) +
                c.rivals.map { rival -> AssetBidder(rival.name,AssetEligibility(c.completed,achievements),100,
                    when(rival.preferredGenre) {
                        Genre.ACTION -> setOf("stunt","camera")
                        Genre.DRAMA -> setOf("sets","lighting")
                        Genre.COMEDY -> setOf("sound","studio")
                        Genre.THRILLER -> setOf("camera","post")
                        Genre.ROMANCE -> setOf("music","costume")
                    }) }
            val amount = bidText.toIntOrNull() ?: 0
            AlertDialog(onDismissRequest = { auctionAsset = null },
                title = { Text("Sealed auction • ${technology.name}") },
                text = { Column {
                    Text("Minimum bid · ${CineCredits.lakh(technology.price)}")
                    Text("Available cash · ${CineCredits.lakh(studioSpendingCash.coerceAtLeast(0))}")
                    Text("Highest qualifying bid wins. You pay only if you win.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(bidText,{ bidText = it.filter(Char::isDigit).take(8) },label = { Text("Your bid (K CC)") })
                } },
                confirmButton = { Button(enabled = amount >= technology.price && amount.toLong() <= studioSpendingCash && !productionBooked,
                    onClick = {
                        val bids = bidders.drop(1).mapNotNull { EmpireAssetCompetition.rivalBid(economy,asset,it,industry) } + AssetBid("player",amount)
                        val result = EmpireAssetCompetition.settle(economy,asset.id,bidders,bids,industry,technology.price)
                        transact { result.economy }
                        error = result.winner?.let { "Auction winner: ${it.studio} • ${CineCredits.lakh(it.amount)}" } ?: "No qualifying bids"
                        auctionAsset = null
                    }) { Text("Submit bid") } },
                dismissButton = { TextButton(onClick = { auctionAsset = null }) { Text("Cancel") } })
        }
        val listings = EmpireAssetCatalog.listings(category, industry)
        if (listings.isEmpty()) Text("No assets listed in this category yet.")
        if (listings.size > 10) Row {
            TextButton(enabled = page > 0, onClick = { page-- }) { Text("Previous") }
            TextButton(enabled = (page+1)*10 < listings.size, onClick = { page++ }) { Text("Next") }
        }
        listings.drop(page*10).take(10).forEach { t ->
            val available = inventory.filter { it.technologyId == t.id && it.owner == null }
            val eligible = AssetEconomy.eligible(t,eligibility,industry)
            Card { Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EmpireAssetThumbnail("asset:" + t.id, category)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(t.name, style = MaterialTheme.typography.titleMedium)
                        Text(CineCredits.lakh(t.price), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text(when {
                            !eligible -> "Locked · Requirements below"
                            available.isEmpty() -> "Out of stock"
                            else -> "${available.size} available"
                        }, color = if (eligible && available.isNotEmpty()) EmpireMint else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text("Annual maintenance ${t.maintenancePercent}% · Depreciation ${t.annualDepreciationPercent}%",
                    style = MaterialTheme.typography.bodySmall)
                if (!eligible) {
                    val remaining = (t.requiredFilms - c.completed).coerceAtLeast(0)
                    if (remaining > 0) Text("Release $remaining more ${if (remaining == 1) "film" else "films"} to unlock.")
                    (t.requiredAchievements - achievements).forEach {
                        Text(when (it) {
                            "cinematography" -> "Cinematography: make three films rated 75 or higher."
                            "technical" -> "Technical: make three films rated 80 or higher."
                            else -> "Requires the $it achievement."
                        })
                    }
                }
                val canBuy = pending == null && save.slots.movies.isEmpty() && eligible && studioSpendingCash >= t.price && available.isNotEmpty()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = canBuy, onClick = { transact { economy.buy(available.first().id,"player",t.price,eligibility,industry) } }) { Text("Purchase") }
                    OutlinedButton(enabled = canBuy, onClick = { auctionAsset = available.first(); bidText = t.price.toString() }) { Text("Enter auction") }
                }
            } }
        }
        var recoveryAsset by remember { mutableStateOf<String?>(null) }
        val recoveryIdle = pending == null && save.slots.movies.isEmpty()
        val recoveryBidders = c.rivals.associate { it.name to eligibility }
        economy.assets.filter { it.owner == "player" && it.bookedUntil <= save.gameDay && !it.auction }.forEach { asset ->
            val name = EmpireAssetCatalog.allTechnologies.first { it.id == asset.technologyId }.name
            OutlinedButton(enabled = recoveryIdle, onClick = { clockSpeed = 0; recoveryAsset = asset.id }) {
                Text("Recovery auction · $name")
            }
        }
        recoveryAsset?.let { id ->
            val quotedState = save
            val result = if (recoveryIdle) economy.recoveryAuction(id, "player", save.gameDay,
                recoveryBidders, industry, emptySet(), c.seed) else null
            val asset = result?.assets?.firstOrNull { it.id == id }
            AlertDialog(onDismissRequest = { recoveryAsset = null }, title = { Text("Emergency asset sale") },
                text = { Column {
                    if (asset == null) Text("No eligible funded bid, or the asset is needed for production.")
                    else {
                        Text("Winning offer: ${asset.owner} · ${CineCredits.lakh(asset.value)}")
                        Text("Secured debt settled: ${CineCredits.lakh(economy.assets.first { it.id == id }.debt)}")
                        Text("Cash received: ${CineCredits.lakh(result.balances.getValue("player").toLong() - c.cash)}")
                        Text("You permanently transfer ownership if you accept.")
                    }
                } }, confirmButton = {
                    Button(enabled = result != null, onClick = {
                        if (result != null && save === quotedState) { transact { result }; recoveryAsset = null }
                    }) { Text("Accept sale") }
                }, dismissButton = { TextButton(onClick = { recoveryAsset = null }) { Text("Cancel") } })
        }
        Text("Owned assets: ${save.owned.count { it.owner == "player" }}")
        economy.assets.filter { it.owner == "player" }.forEach { a ->
            EmpirePanel(Modifier.fillMaxWidth(), accent = if (a.debt > 0) EmpireCoral else EmpireMint) {
            Text(EmpireAssetCatalog.allTechnologies.first { it.id == a.technologyId }.name, style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireMetric("Asset value", "${CineCredits.lakh(a.value)}", EmpireLilac, Modifier.weight(1f))
                EmpireMetric("Secured debt", "${CineCredits.lakh(a.debt)}", if (a.debt > 0) EmpireCoral else EmpireMint, Modifier.weight(1f))
            }
            Text(when {
                a.auction -> "In auction"
                a.renter != null -> "Rented out"
                a.debt > 0 -> "Used as loan security"
                else -> "No active rental"
            }, color = if (a.debt > 0 || a.auction) EmpireCoral else EmpireMint, style = MaterialTheme.typography.labelMedium)
            Text("Auto-rental · ${if (a.autoRental) "On" else "Off"}", style = MaterialTheme.typography.bodySmall)
            DeadlineAnchor(deadlineJump?.takeIf { it.key == "booking:${a.id}" }) { deadlineJump = null }
            if (a.renter != null) { Text("Booked by ${a.renter} until ${empireCalendarDate(a.bookedUntil)}") }
            else if (a.debt == 0) {
                OutlinedButton(onClick = { clockSpeed = 0; rentalsOpen = true }) { Text("Review rental terms") }
                Button(enabled = a.value >= 2, onClick = {
                    transact { economy.mortgage(a.id,"player",a.value/2) }
                }) { Text("Borrow ${CineCredits.lakh(a.value/2)}") }
                Button(onClick = {
                    // Dealer buyback at a discount; returned stock is available for repurchase.
                    transact { economy.copy(assets = economy.assets.map { if (it.id == a.id) it.copy(owner = null) else it },
                        balances = economy.balances + ("player" to (c.cash + a.value*70/100))) }
                }) { Text("Sell to dealer ${CineCredits.lakh(a.value*70/100)}") }
            } else {
                Button(enabled = pending == null && save.slots.movies.isEmpty() && c.cash >= a.debt, onClick = {
                    transact { economy.repay(a.id,"player",a.debt) }
                }) { Text("Repay principal ${CineCredits.lakh(a.debt)}") }
            }
            }
        }
        }
        }
        if (tab == "Career") {
            EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
                EmpireCareerBanner()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmpireMetric("In production", "${save.slots.movies.size + if (pending != null) 1 else 0}", EmpireLilac, Modifier.weight(1f))
                    EmpireMetric("Released", "${save.history.size}", EmpireMint, Modifier.weight(1f))
                }
                var showProjects by remember { mutableStateOf(false) }
                if (pending != null || save.slots.movies.isNotEmpty()) {
                    OutlinedButton(onClick = { showProjects = !showProjects }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showProjects) "Hide active projects" else "Show active projects")
                    }
                    if (showProjects) {
                        pending?.let { movie ->
                            EmpirePortfolioProject(movie, save.stage, save.stageReadyDay, save.releaseDay, save.gameDay, false)
                        }
                        save.slots.movies.forEach { slot ->
                            EmpirePortfolioProject(slot.production, slot.stage, slot.stageReadyDay, slot.releaseDay, save.gameDay, true)
                        }
                    }
                }
                Button(onClick = { tab = "Produce" }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (pending != null || save.slots.movies.isNotEmpty()) "Manage productions" else "Plan new movie")
                }
            }
            EmpireCareerAchievements(save)
            EmpireMovieLibrary(
                history = save.history,
                pendingPayments = save.streamingPayments,
                gameDay = save.gameDay,
                deadline = deadlineJump?.takeIf { it.destination == DeadlineDestination.LIBRARY },
                onDeadlineReached = { deadlineJump = null },
                availableCash = studioSpendingCash,
                difficulty = c.difficulty,
                onPrice = { index, price ->
                    save.changePrice(index, price)?.let { updated ->
                        if (store.write(updated, reason = "Ticket pricing")) save = updated else error = "Save failed."
                    }
                },
                onLooks = ::changePosterLooks,
                onStyle = ::changePosterStyle,
                onDistribution = { index, action ->
                    save.manageDistribution(index, action, studioSpendingCash)?.let { updated ->
                        val reason = if (action == DistributionAction.PROMOTE) "Theatrical promotion" else "Screen allocation"
                        if (store.write(updated, reason = reason)) save = updated else error = "Save failed."
                    }
                },
            ) { index, film ->
                val openRound = PostReleaseStreaming.openRound(film, save.gameDay)
                if (openRound != null) {
                    val market = PostReleaseStreaming.offers(film, film.actualReleaseDay, save.gameDay, false, save.relationships, save.career.credibility)
                    val round = openRound
                    val offers = if(market.isEmpty()) emptyList() else if(film.ottRound==round && film.ottNegotiationJson.isNotEmpty()) decodeNegotiations(JSONArray(film.ottNegotiationJson)) else market.map { RightsNegotiation(it) }
                    fun canUseOffer(): Boolean = save.history.getOrNull(index) == film &&
                        PostReleaseStreaming.openRound(film, save.gameDay) == round
                    fun reviseOffer(updatedOffer: RightsNegotiation) {
                        if (!canUseOffer()) return
                        val revised = film.copy(ottRound=round,ottNegotiationJson=encodeNegotiations(offers.map { if(it.offer.buyer==updatedOffer.offer.buyer) updatedOffer else it }).toString())
                        val updated = save.copy(history=save.history.mapIndexed { i,f -> if(i==index) revised else f })
                        if(store.write(updated)) save=updated else error="Save failed."
                    }
                    val openOffers = offers.filter { it.status == DealStatus.OPEN }
                    if (openOffers.isEmpty()) Text("No open offers in the current negotiation round.")
                    openOffers.forEach { negotiation ->
                        val offer = negotiation.offer
                        EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireMint) {
                        Text(offer.buyer, style = MaterialTheme.typography.titleMedium)
                        Text("${CineCredits.lakh(offer.guaranteedLakh)}", color = EmpireMint, style = MaterialTheme.typography.headlineSmall)
                        Text("Guaranteed offer", style = MaterialTheme.typography.labelMedium)
                        negotiation.expiresDay?.let { Text("Expires ${empireCalendarDate(it)}", style = MaterialTheme.typography.labelSmall) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick={ reviseOffer(PostReleaseStreaming.counter(negotiation,film,save.career.credibility,offers.count { it.status==DealStatus.OPEN }-1,save.gameDay-film.actualReleaseDay)) }) { Text("Counter +20%") }
                            TextButton(onClick={ reviseOffer(negotiation.copy(status=DealStatus.WALKED_AWAY)) }) { Text("Reject") }
                        }
                        Button(modifier = Modifier.fillMaxWidth(), onClick = {
                            if (canUseOffer()) save.acceptPostReleaseOtt(index, film, offer)?.let { updated ->
                                if (store.write(updated, reason = "OTT rights · ${film.title}")) {
                                    save = updated
                                    showCinematicCue(EmpireCinematicCue.OTT)
                                } else error = "Save failed."
                            }
                        }) { Text("Sell OTT: ${offer.buyer} • ${CineCredits.lakh(offer.guaranteedLakh)}") }
                        }
                    }
                }
            }
            Text("Upcoming streaming payments", style = MaterialTheme.typography.titleMedium)
            if (save.streamingPayments.isEmpty()) Text("No outstanding streaming payments")
            save.streamingPayments.sortedBy { it.dueDay }.forEach {
                Text("${it.film} • ${it.buyer} • ${CineCredits.lakh(it.amount)} • ${empireCalendarDate(it.dueDay)}")
            }
        }
        if (tab == "Assets" || tab == "Career") {
        OutlinedButton(onClick = ::openCraftStaff) {
            Text("Craft ownership and staff · ${save.craftStaff.specialists.size}/${CraftStaffRole.entries.size}")
        }
        }
        if (showCraftStaff) {
            StudioCraftStaffDialog(price = { save.marketCost(it, save.gameDay) }, buyPrice = save::buildingPrice, resaleValue = save::craftResaleValue,
                condition = { if (save.marketEconomy) save.care.condition(it) else 100 }, upkeep = save.yearlyUpkeep(),
                marketNews = if (save.marketEconomy) save.buildingMarketNews() else "", demandNews = save::rentalDemandNews, workingAssets = save.workingAssets, staff = save.craftStaff, availableCash = save.craftSpendingCash(reserves), save.managers.sumOf { it.salary }, save.craftAssets,
                canChange = pending == null && save.slots.movies.isEmpty(),
                canInvest = save::canInvestInCraft,
                onInvest = { role, kind ->
                    val updated = save.investInCraft(role, kind)
                    if (updated == null || !store.write(updated, reason = "${kind.label} investment · ${role.name}")) false
                    else { save = updated; true }
                },
                onSell = { role, kind ->
                    val updated = save.sellCraftAsset(role, kind)
                    if (updated == null || !store.write(updated, reason = "${kind.label} resale · ${role.name}")) false
                    else { save = updated; true }
                },
                gameDay = save.gameDay,
                firstFilmReserve = save.firstFilmReserve,
                onLearnCrafts = { showCraftStaff = false; showCraftLessons = true },
                rentalOffer = save::craftRentalOffer,
                onAutoRental = { role, kind, enabled ->
                    val updated = save.copy(craftAssets = save.craftAssets.withAutoRental(role, kind, enabled))
                    if (!store.write(updated, reason = "Craft rental preference")) false
                    else { save = updated; true }
                },
                onRent = { role, kind ->
                    val updated = save.rentCraftAsset(role, kind)
                    if (updated == null || !store.write(updated, reason = "${kind.label} rental · ${role.name}")) false
                    else { save = updated; true }
                },
                onSave = { change ->
                    val updated = save.applyStaffChange(change)
                    if (updated == null || !store.write(updated, reason = "Craft staff transaction")) {
                        false
                    } else {
                        save = updated
                        true
                    }
                },
                onDismiss = { showCraftStaff = false; campusBuilding = null; campusCraft = null },
                initialBuilding = campusBuilding,
                initialCraft = campusCraft,
                activeCrafts = if (pending == null) emptySet() else FilmCraft.entries.filter {
                    it.stage.ordinal == save.stage && save.craftAssets.level(it, CraftAssetKind.FACILITY) != null &&
                        save.crafts[it] == CraftInvestment.IN_HOUSE
                }.toSet(),
            )
        }
        if (tab == "Career") {
            EmpireManagerDashboard(save,
                onHire = { department ->
                    val updated = save.hireManager(department)
                    if (updated == null) error = "Not enough unreserved cash or manager already hired."
                    else if (store.write(updated, reason = "Manager recruitment")) { save = updated; error = "" }
                    else error = "Save failed."
                },
                onTrain = { id ->
                    val updated = save.trainManager(id)
                    if (updated == null) error = "Training unavailable."
                    else if (store.write(updated, reason = "Manager training")) { save = updated; error = "" }
                    else error = "Save failed."
                },
                onDismiss = { id ->
                    val updated = save.dismissManager(id)
                    if (updated == null) error = "Dismissal unavailable."
                    else if (store.write(updated, reason = "Manager dismissal")) { save = updated; error = "" }
                    else error = "Save failed."
                })
            DeadlineAnchor(deadlineJump?.takeIf { it.destination == DeadlineDestination.CONTRACTS }) { deadlineJump = null }
            EmpireTalentAgreements(save, castRoster, onProfile = { selectedCelebrity = it.profile() },
                onSign = { talent ->
                    val before = save
                    val updated = before.signMultiFilmAgreement(talent, java.util.UUID.randomUUID().toString())
                    if (updated == null) error = "Check studio bills and talent availability before signing."
                    else if (store.writeFinancialTransition(before, updated,
                        listOf("Talent signing fee · ${talent.displayName}" to -(talent.fee / 2).toLong()))) {
                        save = updated
                        error = ""
                    } else error = "Save failed."
                })
        }
        if (tab == "Career" && (pending != null || save.slots.movies.isNotEmpty())) { Text("Finish or cancel all productions before changing studio finances or staff.") }
        if (tab == "Career" && pending == null && save.slots.movies.isEmpty()) {
        Text("Studio financing",style=MaterialTheme.typography.titleLarge)
        Text("Outstanding: ${CineCredits.lakh(save.loans.sumOf { it.outstanding })} • Unpaid interest: ${CineCredits.lakh(save.overdue)}")
        save.loans.forEach { loan ->
            Text("${CineCredits.lakh(loan.outstanding)} • ${loan.annualRateBps/100.0}% APR • ${loan.monthsRemaining} months")
            val ledger = FinanceLedger(c.cash, save.loans, save.overdue)
            var extensionOpen by remember(loan.id) { mutableStateOf(false) }
            val offers = listOf(6, 12, 24).mapNotNull { months ->
                ledger.restructure(loan.id, months)?.let { months to it }
            }
            OutlinedButton(enabled = offers.isNotEmpty(), onClick = { extensionOpen = true }) { Text("Reduce monthly payment") }
            if (extensionOpen) AlertDialog(
                onDismissRequest = { extensionOpen = false },
                title = { Text("Extend bank loan") },
                text = { Column {
                    Text("Current next bank bill: ${CineCredits.lakh(ledger.nextPaymentDue())}")
                    Text("Interest rises by 2 percentage points. Total interest may increase. Existing overdue bills remain due.")
                    offers.forEach { (months, revised) ->
                        TextButton(onClick = {
                            val updated = save.copy(loans = revised.loans)
                            if (store.write(updated, reason = "Loan restructuring")) {
                                save = updated
                                extensionOpen = false
                            } else error = "Save failed."
                        }) { Text("+$months months · Next bank bill ${CineCredits.lakh(revised.nextPaymentDue())}") }
                    }
                } },
                confirmButton = { TextButton(onClick = { extensionOpen = false }) { Text("Cancel") } }
            )
        }
        if(c.completed>=3) Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf(50,100,250).forEach { amount ->
                Button(enabled=pending==null && c.credibility>=40 && amount<=c.cash.toLong()*c.credibility/100-save.loans.sumOf { it.outstanding.toLong() },onClick={
                    val ledger=FinanceLedger(c.cash,save.loans,save.overdue).borrow(java.util.UUID.randomUUID().toString(),amount,12,c.credibility,c.difficulty)
                    val updated=save.copy(career=c.copy(cash=ledger.cash),loans=ledger.loans)
                    if (store.write(updated, reason = "Bank loan")) {
                        save = updated
                        showCinematicCue(EmpireCinematicCue.LOAN)
                    } else error = "Save failed."
                }) { Text("${CineCredits.lakh(amount)}") }
            }
        }
        }
        }
        }
        if (tab == "Produce") save.pending?.let { movie ->
            if (stageIsReady(movie) && !(save.stage == 1 && movie.event && save.response == null)) {
                val canRelease = save.stage == 3 && save.releaseDay?.let { it <= save.gameDay } == true
                if (save.stage < 3 || canRelease) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        val action = if (canRelease) {
                            if (save.ottDeal?.directStreaming == true) "Release on OTT" else "Premiere movie"
                        } else "Complete ${stages[save.stage]}"
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                            EmpireGameplayAction(action, if (canRelease) {
                                "Settle production costs and start collecting revenue on the selected release path. Signed streaming payments follow their contract dates."
                            } else {
                                "Lock this stage's decisions and begin the next stage. Available studio crews are assigned automatically at no rental cost."
                            }, emphasized = true) {
                                if (canRelease) finish(movie, save.response) else advanceStage(movie)
                            }
                        }
                    }
                }
            }
        }
        EmpireBottomNavigation(tab) { name -> audio.cue(); tab = name }
        // Compose the profile after its planning/picker dialogs so it is the topmost modal.
        selectedCelebrity?.let { profile ->
            val talent = profile.talent
            val agreement = talent?.let { actor ->
                save.contracts.firstOrNull { it.talent == actor.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay }
            }
            val roleFees = if (talent == null) emptyList() else buildList {
                if (talent in generation.performers) {
                    val quote = save.leadRemuneration(talent)
                    add("${if (quote.comeback) "Comeback lead" else "Lead"} estimate · ${CineCredits.lakh(save.marketCost(quote.total,save.gameDay))}")
                }
                if (talent in generation.supportingPerformers) {
                    val quote = save.quoteSupportingCast(SupportingRole.SUPPORTING, talent)
                    add("${if (talent in generation.specialAppearances) "Special appearance" else "Supporting"} estimate · ${CineCredits.lakh(quote.feeLakh)}")
                }
            }
            val trust = (talent?.name ?: profile.director?.name)?.let(save.relationships::score)
            EmpireCelebrityProfile(profile, trust, agreement,
                studioFilms = profile.studioFilmography(save.history).size,
                filmography = profile.careerCredits(save.history, save.rivalFilmCredits),
                availability = save.celebrityAvailability(profile, generation), gameDay = save.gameDay,
                difficulty = save.career.difficulty,
                roleFees = roleFees,
                careerStage = talent?.let { save.careerStatus(it) }
                    ?: profile.director?.let { save.careerStatus(it) }) {
                selectedCelebrity = null
            }
        }
    }
        if (foreground) EmpireCinematicFeedback(cinematicCue, deadlineReducedMotion) {
            if (cinematicCue === it) cinematicCue = null
        }
        SimulationDeadlineOverlay(
            if (incidentPending || !foreground || deadlineSettingsOpen || learningOpen) emptyList() else visibleDeadlines,
            save.gameDay, simulationSpeed, deadlineReducedMotion, ::chooseDeadlineSpeed,
            ::acknowledgeDeadline, ::reviewDeadline
        )
    }
}
}
}
}

@Composable
private fun EmpirePlanningWindow(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(12.dp).heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClose, modifier = Modifier.testTag("planning-window-done")) { Text("Done") }
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            }
        }
    }
}
