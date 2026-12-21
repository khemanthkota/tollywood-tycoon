package com.khemanthkota.tollywoodtycoon.empire

import android.util.Log
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpandedRosterGameplayTest {
    @get:Rule val compose = createComposeRule()

    private fun selectSearchResult(person: Enum<*>) {
        compose.onNodeWithTag("roster-results").performScrollTo()
        compose.onNodeWithTag("roster-select-${person.name}")
            .performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
    }

    @Test fun searchesForUnbookedCastAndDirectorBeforeGreenlight() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        try {
            val parked = ProductionSlot("first", Production(
                FilmPlan("On set", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200), false, 42
            ), stage = 1, stageReadyDay = 30)
            assertTrue(store.write(Save(career = Career(seed = 42), slots = ProductionSlots(listOf(parked)))))
            Log.i("CinemaCastingTest", "Opening production screen")
            compose.setContent { EmpireScreen(onBack = {}) }
            compose.onNodeWithTag("studio-plan-movie").performScrollTo().performClick()
            Log.i("CinemaCastingTest", "Entering story and checking booking block")
            compose.onNodeWithText("Movie title").performScrollTo().performTextReplacement("New film")
            compose.openPlanning("Story")
            compose.onNodeWithText("Write your own premise").performScrollTo().performClick()
            compose.onNodeWithText("Story premise").performScrollTo().performTextReplacement("A stage manager protects the crew.")
            compose.finishPlanning()
            compose.onNodeWithText("Start Production").performScrollTo().assertIsNotEnabled()

            Log.i("CinemaCastingTest", "Searching actors")
            compose.openPlanning("Cast")
            compose.onNodeWithText("Find lead talent").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextReplacement(Talent.VIHAN_RAYAPUDI.displayName)
            selectSearchResult(Talent.VIHAN_RAYAPUDI)

            Log.i("CinemaCastingTest", "Searching actresses")
            compose.onNodeWithText("Find lead actress").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextReplacement(Talent.KAVYA_PEDDANA.displayName)
            selectSearchResult(Talent.KAVYA_PEDDANA)

            compose.finishPlanning()
            Log.i("CinemaCastingTest", "Searching directors")
            compose.openPlanning("Director")
            compose.onNodeWithText("Find a director").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextReplacement(Director.SUMAN_PATURI.displayName)
            selectSearchResult(Director.SUMAN_PATURI)
            compose.finishPlanning()
            Log.i("CinemaCastingTest", "Greenlighting with all three selections")
            compose.openPlanning("Budget")
            compose.onNodeWithText("Total budget (K CC)").performScrollTo().performTextReplacement("300")
            compose.finishPlanning()
            compose.onNodeWithText("Start Production").performScrollTo().performClick()
            val overrun = compose.onAllNodesWithText("Start anyway")
            if (overrun.fetchSemanticsNodes().isNotEmpty()) overrun[0].performClick()
            compose.waitForIdle()
            assertEquals(Talent.VIHAN_RAYAPUDI, store.load().pending?.plan?.leadActor)
            assertEquals(Talent.KAVYA_PEDDANA, store.load().pending?.plan?.leadActress)
            assertEquals(Director.SUMAN_PATURI, store.load().pending?.plan?.director)
            assertEquals(parked, store.load().slots.movies.single())
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
