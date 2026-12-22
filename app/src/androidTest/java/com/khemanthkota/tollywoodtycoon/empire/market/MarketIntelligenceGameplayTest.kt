package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MarketIntelligenceGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun marketDistinguishesForecastFromRecordedRivalRelease() {
        val rival = RivalStudio("Studio A", 600, Genre.DRAMA, 20)
        val credit = RivalFilmCredit(31, rival.name, "Recorded film", Genre.DRAMA, 200, 450, 25, 75,
            FilmCredits(Talent.NEWCOMER, null, Director.DEBUT))
        compose.setContent {
            androidx.compose.material3.MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())
                ) {
                    EmpireMarketDashboard(32, Career(seed = 42, rivals = listOf(rival)), emptyList(),
                        releaseDay = 80, rivalCredits = listOf(credit)) {}
                }
            }
        }
        compose.onNodeWithText("Free public screens").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Recorded film").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Last 90 days · 1 film · Net 25K CC").performScrollTo().assertIsDisplayed()
    }

    @Test fun compareGenresAndRivalsBeforeFirstFilm() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val career = Career(seed = 42)
            assertTrue(CareerStore(context).write(Save(career = career)))
            compose.setContent { EmpireScreen(onBack = {}) }

            compose.onNode(hasText("Market") and isSelectable()).performClick()
            compose.onNodeWithText("Audience demand").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Rival studios").performScrollTo().assertIsDisplayed()

            compose.onNode(hasText("Produce") and isSelectable()).performClick()
            compose.openPlanning("Story")
            val signal = MarketIntelligence.genreSignals(0, ProductionEventSchedule.baseDuration, career.rivals)
                .first { it.genre == Genre.DRAMA }
            compose.onNodeWithText("DRAMA · ${signal.demandAtPremiere}%")
                .performScrollTo().performClick()
            compose.onNodeWithTag("genre-demand-today").performScrollTo().assertIsDisplayed()
            compose.onNode(hasAnyAncestor(hasTestTag("genre-demand-today")) and hasText("${signal.demandToday}%")).assertIsDisplayed()
            compose.onNodeWithTag("genre-rival-count").performScrollTo().assertIsDisplayed()
            compose.onNode(hasAnyAncestor(hasTestTag("genre-rival-count")) and hasText("${signal.rivalsFocused}")).assertIsDisplayed()
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
