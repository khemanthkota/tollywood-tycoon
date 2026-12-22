package com.khemanthkota.tollywoodtycoon.empire

import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class EmpireGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun productionShortcutsOpenAndCloseSidePanelsOnNarrowScreen() {
        val opened = mutableStateOf<ProductionShortcut?>(null)
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Box(Modifier.widthIn(max = 320.dp).height(220.dp)) {
                    EmpireProductionShortcutRail(openOffers = 3, signed = false, onSelect = { opened.value = it })
                }
                opened.value?.let { selected ->
                    EmpireProductionSidePanel(selected.label, onClose = { opened.value = null }) {
                        androidx.compose.material3.Text("Selected " + selected.name)
                    }
                }
            }
        }
        ProductionShortcut.entries.forEach { shortcut ->
            compose.onNodeWithTag("production-shortcut-" + shortcut.name).assertIsDisplayed().performClick()
            compose.onNodeWithTag("production-side-panel").assertIsDisplayed()
            compose.onNodeWithText("Selected " + shortcut.name).assertIsDisplayed()
            compose.onNodeWithTag("production-panel-close").performClick()
            compose.onNodeWithTag("production-side-panel").assertDoesNotExist()
        }
    }

    @Test fun ottOfferSelectionDisplaysLiveAmountsAndClosedStateWithoutSigning() {
        val selection = mutableStateOf(0)
        val offers = listOf(
            RightsNegotiation(RightsOffer("StreamVista", RightsCategory.OTT, 320, theatricalWindowDays = 28), expiresDay = 12),
            RightsNegotiation(RightsOffer("CineCloud", RightsCategory.OTT, 270, directStreaming = true), expiresDay = 4)
        )
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp)) {
                    EmpireOttOfferPicker(offers, 5, selection.value) { selection.value = it }
                }
            }
        }
        compose.onNodeWithTag("production-ott-offer-0").assertIsSelected()
        compose.onNodeWithText(CineCredits.lakh(320)).assertExists()
        compose.onNodeWithText("Offer expired").assertExists()
        compose.onNodeWithTag("production-ott-offer-1").performClick().assertIsSelected()
        compose.runOnIdle {
            assertEquals(1, selection.value)
            assertEquals(DealStatus.OPEN, offers[0].status)
            assertEquals(320, offers[0].offer.guaranteedLakh)
        }
    }

    @Test fun ottSigningRequiresExplicitConfirmationAndRejectsChangedQuote() {
        val initial = RightsNegotiation(
            RightsOffer("StreamVista", RightsCategory.OTT, 320, directStreaming = true), expiresDay = 12)
        val quote = mutableStateOf(initial)
        val day = mutableStateOf(5)
        var signed = 0
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                StreamingComparisonCard(quote.value, day.value, changeWindow = {}, counter = {},
                    accept = { signed++ }, reject = {})
            }
        }
        compose.onNodeWithTag("ott-review-sign").performClick()
        compose.onNodeWithText("Sign OTT agreement?").assertIsDisplayed()
        compose.onNodeWithText("Streaming only. No theatrical release. Payment at release.").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, signed) }
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithTag("ott-confirm-sign").assertDoesNotExist()
        compose.onNodeWithTag("ott-review-sign").performClick()
        compose.runOnIdle { quote.value = initial.copy(offer = initial.offer.copy(guaranteedLakh = 340)) }
        compose.onNodeWithTag("ott-confirm-sign").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, signed) }
        compose.onNodeWithTag("ott-review-sign").performClick()
        compose.onNodeWithTag("ott-confirm-sign").performClick()
        compose.runOnIdle { assertEquals(1, signed) }
        compose.onNodeWithTag("ott-review-sign").performClick()
        compose.runOnIdle { day.value = 13 }
        compose.onNodeWithTag("ott-confirm-sign").assertDoesNotExist()
        compose.onNodeWithText("Offer expired").assertExists()
        compose.runOnIdle { assertEquals(1, signed) }
    }

    @Test fun assetOverviewSwitchesSectionsWithoutChangingStudioState() {
        val selected = mutableStateOf("Equipment")
        val state = Save(career = Career(cash = 1500))
        var craftOpened = false
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp)) {
                    EmpireAssetsLanding(state, selected.value, onSelect = { selected.value = it },
                        onCrafts = { craftOpened = true })
                }
            }
        }
        compose.onNodeWithTag("asset-section-Theaters").performClick()
        compose.runOnIdle { assertEquals("Theaters", selected.value); assertEquals(1500, state.career.cash) }
        compose.onNodeWithText("Craft facilities & staff").performClick()
        compose.runOnIdle { assertTrue(craftOpened) }
    }

    @Test fun studioHeroKeepsProductionAndLiveCampusActionsAccessible() {
        var openedProduction = false
        val campus = mutableStateOf(false)
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    EmpireStudioHero(Save(career = Career(cash = 1500, credibility = 54)),
                        onProduction = { openedProduction = true },
                        onExplore = { campus.value = !campus.value }, mapVisible = campus.value)
                }
            }
        }
        compose.onNodeWithTag("studio-hero").assertIsDisplayed()
        compose.onNodeWithTag("studio-plan-movie").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(openedProduction) }
        compose.onNodeWithTag("studio-campus-toggle").performScrollTo().performClick()
        compose.onNodeWithText("Hide interactive campus").assertIsDisplayed()
        compose.onNodeWithTag("studio-campus-toggle").performClick()
        compose.onNodeWithText("Explore interactive campus").assertIsDisplayed()
    }

    @Test fun careerAwardCardShowsRequirementsAndEarnedState() {
        val count = mutableStateOf(2)
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp)) {
                    EmpireCareerAwardCard(CareerAwardProgress("cinematography", "Cinematography recognition",
                        listOf(CareerRequirement("Films released", 8, 8), CareerRequirement("Films rated 75 or higher", count.value, 3))))
                }
            }
        }
        compose.onNodeWithText("In progress").assertIsDisplayed()
        compose.onNodeWithText("Films rated 75 or higher · 2/3").assertIsDisplayed()
        compose.runOnIdle { count.value = 3 }
        compose.onNodeWithText("Earned").assertIsDisplayed()
        compose.onNodeWithText("Films rated 75 or higher · 3/3").assertIsDisplayed()
    }

    @Test fun talentAgreementCardDisplaysExpiryAndRemainingFilms() {
        val agreement = mutableStateOf(TalentContract("a", Talent.NEWCOMER.name, "player", ContractType.MULTI_FILM,
            3, 20, 10, expiresDay = 360))
        val day = mutableStateOf(359)
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp)) {
                    TalentAgreementCard(agreement.value, day.value) {}
                }
            }
        }
        compose.onNodeWithText("Active · 3 films left · 20K CC per film").assertIsDisplayed()
        compose.onNodeWithText("1 day left", substring = true).assertExists()
        compose.runOnIdle { day.value = 360 }
        compose.onNodeWithText("Expired · 3 films left · 20K CC per film").assertIsDisplayed()
    }

    @Test fun studioFinanceBalanceShowsFullShortfallWithoutNegativeSpendableCash() {
        val plan = StudioCashPlan(42, 25, 20, 31,
            BusinessCharges(43, 18, 14, 6, 0), 137, 0, 18, 40, 130)
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    StudioCashBalanceCard(plan, -68)
                }
            }
        }
        compose.onNodeWithText("Spendable now").assertIsDisplayed()
        compose.onNodeWithText("Funding shortfall · 221K CC").assertIsDisplayed()
        compose.onNodeWithText("Active film reserve").assertExists()
        compose.onNodeWithText("Parked film reserves").assertExists()
        compose.onNodeWithText("Scheduled bills reserve").assertExists()
    }

    @Test fun liveDistributionShowsCircuitCapAndUpdatesTicketPrice() {
        val film = FilmResult("Opening", 77, 0, 0, 0, 100, 0, actualReleaseDay = 100,
            exhibition = ExhibitionRun(700, 350, distribution = LiveDistribution(100, 80, 0),
                track = Track(Rollout(Price.Standard, Price.Standard, 3, Reach.Wide), 120), ledger = Sales()))
        var requestedAction: DistributionAction? = null
        var price: Price? = null
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    EmpireLiveDistributionCard(film, 100, 100L, { requestedAction = it }, { price = it })
                }
            }
        }
        compose.onNodeWithText("Awaiting first settlement").assertIsDisplayed()
        compose.onNodeWithText("Screen cap · 80%").assertExists()
        compose.onNodeWithText("−10 pts").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(DistributionAction.DROP_SCREENS, requestedAction) }
        compose.onNodeWithText("Premium").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(Price.Premium, price) }
    }

    @Test fun openingChartUsesOnlyRecordedAndReconciledCollections() {
        val film = mutableStateOf(FilmResult("Opening", 77, 0, 0, 0, 100, 0,
            exhibition = ExhibitionRun(700, 350)))
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp)) {
                    EmpireOpeningPerformanceChart(film.value)
                }
            }
        }
        compose.onNodeWithTag("opening-collections-chart").assertDoesNotExist()
        compose.runOnIdle {
            film.value = film.value.copy(gross = 65,
                exhibition = ExhibitionRun(700, 350, daysCollected = 2, recordedDailyGross = listOf(40, 25)))
            assertEquals(listOf(0L, 40L, 65L), film.value.openingWeekCollections())
        }
        compose.onNodeWithTag("opening-collections-chart").assertIsDisplayed()
        compose.onNodeWithText("Cumulative theatrical gross · through day 2").assertIsDisplayed()
        compose.runOnIdle {
            film.value = film.value.copy(exhibition = ExhibitionRun(700, 350, daysCollected = 3, recordedDailyGross = listOf(25)))
            assertTrue(film.value.openingWeekCollections().isEmpty())
        }
        compose.onNodeWithTag("opening-collections-chart").assertDoesNotExist()
    }

    @Test fun filmArchiveOpensExactHistoryEntry() {
        val first = FilmResult("First Film", 77, 0, 0, 0, 100, 0, actualReleaseDay = 100)
        val second = first.copy(title = "Second Film", actualReleaseDay = 200)
        var opened = -1
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp)) {
                    EmpireFilmArchive(listOf(first, second)) { opened = it }
                }
            }
        }
        compose.onNodeWithTag("career-archive-1").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, opened) }
        compose.onNodeWithTag("career-archive-0").performClick()
        compose.runOnIdle { assertEquals(0, opened) }
    }

    @Test fun premiereReportKeepsNavigationVisibleWithLongResults() {
        var continued = false
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                EmpirePremiereReportDialog("Premiere", onContinue = { continued = true }, onLibrary = {}) {
                    repeat(40) { index -> androidx.compose.material3.Text("Report line $index") }
                }
            }
        }
        compose.onNodeWithTag("premiere-report-content").assertIsDisplayed()
        compose.onNodeWithText("Open movie library").assertIsDisplayed()
        compose.onNodeWithTag("premiere-continue").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(continued) }
    }

    @Test fun releaseSummaryDefersVerdictUntilCollectionsFinish() {
        val film = mutableStateOf(FilmResult("Opening", 77, 0, 0, 0, 100, 0,
            exhibition = ExhibitionRun(700, 350)))
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    EmpireReleaseSummary(film.value, reducedMotion = true)
                }
            }
        }
        compose.onNodeWithText("Awaiting collections").assertIsDisplayed()
        compose.onNodeWithTag("release-commercial-verdict").assertDoesNotExist()
        compose.runOnIdle {
            film.value = film.value.copy(gross = 700, revenue = 350,
                exhibition = ExhibitionRun(700, 350, daysCollected = 28, recordedDailyGross = List(28) { 25 }))
        }
        compose.onNodeWithTag("release-commercial-verdict").assertIsDisplayed()
        compose.onNodeWithText("Final theatrical gross").assertIsDisplayed()
        compose.onNodeWithText("First 3 days").assertExists()
        compose.onNodeWithText("First 7 days").assertExists()
        compose.onNodeWithText("Awaiting collections").assertDoesNotExist()
    }

    @Test fun premierePosterUsesCreditedCastAndSupportsOlderFilms() {
        val film = mutableStateOf(FilmResult("Ward of Madras", 77, 300, 100, 235, 200, 0,
            genre = Genre.THRILLER, credits = FilmCredits(
                Talent.MADHAV_KARAMSETTI, Talent.AVANI_MANEPALLI, Director.EXPERIENCED)))
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp)) {
                    EmpirePremierePoster(film.value)
                }
            }
        }
        compose.onNodeWithText("Ward of Madras").assertIsDisplayed()
        compose.onNodeWithText(Talent.MADHAV_KARAMSETTI.displayName).assertIsDisplayed()
        compose.onNodeWithText(Talent.AVANI_MANEPALLI.displayName).assertIsDisplayed()
        compose.onNodeWithText("Directed by ${Director.EXPERIENCED.displayName}").assertIsDisplayed()
        compose.onNodeWithTag("poster-lead-portrait-0").assertIsDisplayed()
        compose.onNodeWithTag("poster-lead-portrait-1").assertIsDisplayed()
        compose.runOnIdle { film.value = film.value.copy(credits = null) }
        compose.onNodeWithText("Ward of Madras").assertIsDisplayed()
        compose.onNodeWithTag("poster-lead-portrait-0").assertDoesNotExist()
        compose.onNodeWithText("Directed by ${Director.EXPERIENCED.displayName}").assertDoesNotExist()
    }

    @Test fun storyMarketplaceFiltersDoNotConsumeTheStoryList() {
        val story = StoryMarketplace.matching(StoryMarketplace.slate(0), null, null, "", StoryMarketOrder.PRICE).first()
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                StoryMarketplaceDialog(day = 0, difficulty = EconomicDifficulty.STANDARD, library = StoryLibrary(),
                    activeAdaptation = { null }, adaptations = emptyMap(), spendableCash = 1000L, error = "",
                    onBuy = {}, onSell = {}, onUse = null, onDismiss = {})
            }
        }
        compose.onNodeWithText("Close").assertIsDisplayed()
        compose.onNodeWithText("Search stories or writers").assertDoesNotExist()
        compose.onNodeWithTag("story-market-filters").assertIsDisplayed().performClick()
        compose.onNodeWithText("Search stories or writers").assertExists()
        compose.onNodeWithTag("story-market-list").performScrollToIndex(1)
        compose.onNodeWithTag("story-market-card-${story.name}").assertIsDisplayed()
        compose.onNodeWithText(story.title).assertIsDisplayed()
        // The dialog exit remains visible while the list scrolls, even when filters are expanded.
        compose.onNodeWithText("Close").assertIsDisplayed()
    }

    @Test fun originalStoryOverviewShowsResponsiveEstimateAndExpandableRequirements() {
        val brief = mutableStateOf(OriginalStoryPlanner.generate("Two friends repair a house.", Genre.DRAMA))
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(Modifier.widthIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    OriginalStoryOverview(brief.value, baseCost = 120, crewBooked = 45)
                }
            }
        }
        compose.onNodeWithTag("original-story-timeline").assertIsDisplayed()
        compose.onNodeWithTag("original-story-total-days").assertTextEquals("${brief.value.days.sum()} planned days")
        compose.onNodeWithTag("original-story-base-cost").assertExists()
        compose.onNodeWithTag("original-story-details").assertDoesNotExist()
        compose.onNodeWithTag("original-story-details-toggle").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag("original-story-details").assertExists()
        compose.onNodeWithText("Required crafts").assertExists()
        compose.runOnIdle {
            brief.value = OriginalStoryPlanner.generate("A superhero battles aliens in space.", Genre.DRAMA)
        }
        compose.onNodeWithTag("original-story-total-days").assertTextEquals("${brief.value.days.sum()} planned days")
        compose.onNodeWithTag("original-story-details-toggle").performScrollTo().performClick()
        compose.onNodeWithTag("original-story-details").assertDoesNotExist()
    }

    @Test fun reducedMotionKeepsStudioTabsFocusableAndSelectable() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val selected = mutableStateOf("Studio")
        lateinit var hostView: View
        compose.setContent {
            val view = LocalView.current
            SideEffect { hostView = view }
            androidx.compose.material3.MaterialTheme {
                CompositionLocalProvider(LocalEmpireReducedMotion provides true) {
                    EmpireBottomNavigation(selected.value) { selected.value = it }
                }
            }
        }

        // A real D-pad event must reach the focused activity. On a phone emulator,
        // changing touch mode alone can race the previous test/activity transition.
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.runOnIdle { hostView.hasWindowFocus() }
        }
        try {
            instrumentation.setInTouchMode(false)
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
            instrumentation.waitForIdleSync()
            compose.waitUntil(timeoutMillis = 10_000) {
                compose.runOnIdle { hostView.hasWindowFocus() && !hostView.isInTouchMode }
            }
            val studio = compose.onNodeWithText("Studio")
            studio.performSemanticsAction(SemanticsActions.RequestFocus)
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText("Studio") and isFocused()).fetchSemanticsNodes().isNotEmpty()
            }
            studio.assertIsFocused().assertIsSelected()

            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
            instrumentation.waitForIdleSync()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText("Produce") and isFocused()).fetchSemanticsNodes().isNotEmpty()
            }
            val produce = compose.onNodeWithText("Produce")
            produce.assertIsFocused().assertIsNotSelected()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            instrumentation.waitForIdleSync()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText("Produce") and isSelected()).fetchSemanticsNodes().isNotEmpty()
            }
            produce.assertIsSelected()
            studio.assertIsNotSelected()
        } finally {
            instrumentation.setInTouchMode(true)
            instrumentation.waitForIdleSync()
        }
    }

    @Test fun greenlightFeedbackDoesNotBlockAnotherControlWithReducedMotion() {
        val enabled = androidx.compose.runtime.mutableStateOf(false)
        val event = androidx.compose.runtime.mutableStateOf<EmpireCueEvent?>(null)
        var approvals = 0
        var otherClicks = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
                    androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        EmpireGreenlightAction(enabled.value) {
                            approvals++
                            enabled.value = false
                            event.value = EmpireCueEvent(EmpireCinematicCue.GREENLIGHT)
                        }
                        Spacer(Modifier.height(33.dp))
                        androidx.compose.material3.Button(onClick = { otherClicks++ }) {
                            androidx.compose.material3.Text("Check studio")
                        }
                    }
                    EmpireCinematicFeedback(event.value, reducedMotion = true) { event.value = null }
                }
            }
        }
        compose.onNodeWithText("Start Production").assertIsNotEnabled()
        compose.onNodeWithText("Production approved").assertDoesNotExist()
        compose.runOnIdle { enabled.value = true }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Start Production").assertIsEnabled().performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Production approved").assertExists()
        compose.onNodeWithText("Start Production").assertIsNotEnabled()
        compose.onNodeWithText("Check studio").performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(1, approvals)
            assertEquals(1, otherClicks)
        }
    }

    @Test fun produceAndPremiereFirstFilm() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slots = EmpireCareerSlots(context)
        val slot = requireNotNull(slots.create(StudioIdentity("Gameplay QA Studio"), EconomicDifficulty.STANDARD, false))
        val store = CareerStore(context, slot.id)
        try {
            assertTrue(store.write(newStudioSave(42), reason = "New studio"))
            compose.setContent {
                androidx.compose.material3.MaterialTheme {
                    EmpireCareerGame(onBack = {}, modifier = androidx.compose.ui.Modifier, slot = slot.id)
                }
            }
            fun action(label: String, substring: Boolean = false) =
                compose.onNode(hasText(label, substring = substring) and hasClickAction())

            fun tap(label: String) {
                action(label).performScrollTo().performClick()
                compose.waitForIdle()
            }
            compose.waitForIdle()
            saveGameplayScreenshot("campus-in-game")
            compose.onNodeWithTag("studio-plan-movie").assertIsDisplayed().performClick()
            saveGameplayScreenshot("film-preparation")
            compose.onNodeWithText("Movie title").performScrollTo().performTextInput("Smoke Test Film")
            compose.onNodeWithText("Start Production").performScrollTo().assertIsNotEnabled()
            compose.openPlanning("Story")
            tap("Write your own premise")
            compose.onNodeWithText("Story premise").performScrollTo().performTextInput("A producer races to save a local theater.")
            compose.onNodeWithText("Production scope").assertExists()
            compose.onNodeWithTag("original-story-overview").assertExists()
            compose.finishPlanning()
            compose.onNodeWithText("Start Production").performScrollTo().assertIsNotEnabled()
            compose.openPlanning("Budget")
            compose.onNodeWithText("Total budget (K CC)").performScrollTo().performTextReplacement("400")
            compose.finishPlanning()
            compose.openPlanning("Film crew")
            compose.waitForIdle()
            saveGameplayScreenshot("crew-sourcing")
            action("Auto-plan open roles").performClick()
            action("Confirm crew plan").assertIsDisplayed().performClick()
            action("Close").performClick()
            tap("Start Production")
            val overrun = compose.onAllNodes(hasText("Start anyway") and hasClickAction())
            if (overrun.fetchSemanticsNodes().isNotEmpty()) overrun[0].performClick()
            assertTrue(store.load().crafts.keys.containsAll(FilmCraft.entries))
            assertNotNull(store.load().pending?.originalBrief)
            compose.onNodeWithText("Complete Pre-production").assertDoesNotExist()
            compose.onNodeWithTag("production-phase-0").assertExists()
            compose.onNodeWithTag("production-phase-3").assertExists()
            compose.onNodeWithTag("live-scene-expand").performScrollTo().performClick()
            compose.onNodeWithTag("live-scene-station-WRITING").assertIsDisplayed().performClick()
            compose.onNodeWithTag("live-scene-station-detail").assertIsDisplayed()
            compose.onNodeWithTag("live-scene-manage-station").assertIsDisplayed()
            compose.onNodeWithTag("live-scene-rotate").assertIsDisplayed().performClick()
            compose.waitForIdle()
            saveGameplayScreenshot("live-production-planning")
            compose.onNodeWithTag("live-scene-close").assertIsDisplayed().performClick()
            compose.onNodeWithTag("live-scene-expand").assertIsDisplayed()
            compose.onNodeWithTag("clock-speed").performClick()
            action("10×").performClick()
            fun awaitDay(day: Int) {
                compose.waitUntil(timeoutMillis = 120000) {
                    val state = store.load()
                    val movie = state.pending
                    val event = movie?.eventLedger?.pendingId?.let(EmpireEventCatalog::find)
                    if (event != null) {
                        val choice = event.choices.minByOrNull { it.cost }!!
                        val node = compose.onAllNodes(hasText(choice.label) and hasClickAction())
                        if (node.fetchSemanticsNodes().size == 1) node[0].performScrollTo().performClick()
                        false
                    } else if (state.stage == 1 && movie?.event == true && state.response == null && state.gameDay >= state.stageReadyDay) {
                        val node = compose.onAllNodes(hasText("COMPROMISE •", substring = true) and hasClickAction())
                        if (node.fetchSemanticsNodes().size == 1) node[0].performScrollTo().performClick()
                        false
                    } else {
                        state.gameDay >= maxOf(day, state.stageReadyDay) &&
                            (movie == null || ProductionEventSchedule.complete(state.stage, movie) ||
                                (state.stage == 3 && state.releaseDay == null &&
                                    ProductionEventSchedule.due(3, movie, state.gameDay, state.stageReadyDay) == null))
                    }
                }
                compose.waitForIdle()
            }
            awaitDay(store.load().stageReadyDay)
            action("Complete Pre-production").assertIsDisplayed().performClick()
            awaitDay(store.load().stageReadyDay)
            if (store.load().stage == 1) action("Complete Principal photography").assertIsDisplayed().performClick()
            awaitDay(store.load().stageReadyDay)
            action("Complete Post-production").assertIsDisplayed().performClick()
            awaitDay(store.load().stageReadyDay)
            compose.onNodeWithTag("clock-speed").performClick()
            action("Pause").performClick()
            compose.onNodeWithTag("earliest-release").performScrollTo().assertHasClickAction().performClick()
            compose.waitForIdle()
            val releaseDay = requireNotNull(store.load().releaseDay)
            compose.onNodeWithTag("clock-speed").performClick()
            action("10×").performClick()
            awaitDay(releaseDay)
            action("Premiere movie").assertIsDisplayed().performClick()
            compose.waitForIdle()
            saveGameplayScreenshot("premiere")
            val saved = store.load()
            assertEquals(1, saved.career.completed)
            assertEquals("Smoke Test Film", saved.history.last().title)
            val decisions = saved.history.last().productionDecisions
            assertEquals(EventStage.values().toSet(), decisions.mapNotNull {
                EmpireEventCatalog.find(it.eventId)?.stage
            }.toSet())
            assertTrue(decisions.count { EmpireEventCatalog.find(it.eventId)?.stage == EventStage.SHOOTING } >= 2)
            assertNull(saved.pending)
        } finally {
            slots.delete(slot.id)
        }
    }

    @Test fun parkedMovieRetainsSchedule() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slots = EmpireCareerSlots(context)
        val slot = requireNotNull(slots.create(StudioIdentity("Gameplay QA Studio"), EconomicDifficulty.STANDARD, false))
        val store = CareerStore(context, slot.id)
        try {
            assertTrue(store.write(Save(career = Career(seed = 42))))
            compose.setContent {
                androidx.compose.material3.MaterialTheme {
                    EmpireCareerGame(onBack = {}, modifier = androidx.compose.ui.Modifier, slot = slot.id)
                }
            }
            fun tap(label: String) {
                compose.onNodeWithText(label).performScrollTo().performClick()
                compose.waitForIdle()
            }
            compose.onNodeWithTag("studio-plan-movie").assertIsDisplayed().performClick()
            compose.onNodeWithText("Movie title").performScrollTo().performTextInput("Smoke Test Film")
            compose.onNodeWithText("Start Production").performScrollTo().assertIsNotEnabled()
            compose.openPlanning("Story")
            tap("Write your own premise")
            compose.onNodeWithText("Story premise").performScrollTo().performTextInput("A producer races to save a local theater.")
            compose.onNodeWithText("Production scope").assertExists()
            compose.finishPlanning()
            tap("Start Production")
            val overrun = compose.onAllNodesWithText("Start anyway")
            if (overrun.fetchSemanticsNodes().isNotEmpty()) overrun[0].performClick()
            compose.onNodeWithText("Complete Pre-production").assertDoesNotExist()
            compose.onNodeWithTag("clock-speed").performClick()
            compose.onNodeWithText("10×").performClick()
            fun awaitDay(day: Int) {
                compose.waitUntil(timeoutMillis = 120000) {
                    val state = store.load()
                    val movie = state.pending
                    val event = movie?.eventLedger?.pendingId?.let(EmpireEventCatalog::find)
                    if (event != null) {
                        val choice = event.choices.minByOrNull { it.cost }!!
                        val node = compose.onAllNodesWithText(choice.label, substring = true)
                        if (node.fetchSemanticsNodes().size == 1) node[0].performClick()
                        false
                    } else if (state.stage == 1 && movie?.event == true && state.response == null && state.gameDay >= state.stageReadyDay) {
                        val node = compose.onAllNodesWithText("COMPROMISE •", substring = true)
                        if (node.fetchSemanticsNodes().size == 1) node[0].performClick()
                        false
                    } else {
                        state.gameDay >= maxOf(day, state.stageReadyDay) &&
                            (movie == null || ProductionEventSchedule.complete(state.stage, movie) ||
                                (state.stage == 3 && state.releaseDay == null &&
                                    ProductionEventSchedule.due(3, movie, state.gameDay, state.stageReadyDay) == null))
                    }
                }
                compose.waitForIdle()
            }
            awaitDay(store.load().stageReadyDay)
            compose.onNodeWithText("Complete Pre-production").assertIsDisplayed().performClick()
            awaitDay(store.load().stageReadyDay)
            if (store.load().stage == 1) compose.onNodeWithText("Complete Principal photography").assertIsDisplayed().performClick()
            awaitDay(store.load().stageReadyDay)
            compose.onNodeWithText("Complete Post-production").assertIsDisplayed().performClick()
            awaitDay(store.load().stageReadyDay)
            compose.onNodeWithTag("clock-speed").performClick()
            compose.onNodeWithText("Pause").performClick()
            compose.onNodeWithTag("earliest-release").performScrollTo().performClick()
            compose.waitForIdle()
            assertNotNull(store.load().releaseDay)
            val beforePark = store.load()
            tap("Park & start new")
            val parked = store.load().slots.movies.single()
            assertEquals(beforePark.stageReadyDay, parked.stageReadyDay)
            assertEquals(beforePark.releaseDay, parked.releaseDay)
            assertEquals(beforePark.stage, parked.stage)
            assertEquals(beforePark.pending?.eventLedger, parked.production.eventLedger)
            assertEquals("Smoke Test Film", parked.production.plan.title)
            assertNull(store.load().pending)
            compose.waitForIdle()
            val saved = store.load()
            assertEquals(0, saved.career.completed)
            assertNull(saved.pending)
        } finally {
            slots.delete(slot.id)
        }
    }
}

internal fun saveGameplayScreenshot(name: String) {
    val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
    instrumentation.waitForIdleSync()
    val location = "/data/local/tmp/empire-screenshots"
    fun shell(command: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command),
        ).use { it.readBytes() }
    }
    shell("mkdir -p $location")
    shell("screencap -p $location/$name.png")
}
