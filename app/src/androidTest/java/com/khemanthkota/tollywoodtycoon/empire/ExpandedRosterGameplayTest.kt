package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
            compose.setContent { EmpireScreen(onBack = {}) }
            compose.onNodeWithText("Start / resume production").performScrollTo().performClick()
            compose.onNodeWithText("Movie title").performScrollTo().performTextInput("New film")
            compose.onNodeWithText("Original story").performScrollTo().performClick()
            compose.onNodeWithText("Story premise").performScrollTo().performTextInput("A stage manager protects the crew.")
            compose.onNodeWithText("Greenlight movie").performScrollTo().assertIsNotEnabled()

            compose.onNodeWithText("Find lead talent").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextInput(Talent.VIHAN_RAYAPUDI.displayName)
            compose.onNodeWithText(Talent.VIHAN_RAYAPUDI.displayName).performClick()

            compose.onNodeWithText("Find lead actress").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextInput(Talent.KAVYA_PEDDANA.displayName)
            compose.onNodeWithText(Talent.KAVYA_PEDDANA.displayName).performClick()

            compose.onNodeWithText("Find a director").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextInput(Director.SUMAN_PATURI.displayName)
            compose.onNodeWithText(Director.SUMAN_PATURI.displayName).performClick()
            compose.onNodeWithText("Total budget (lakh)").performScrollTo().performTextReplacement("300")
            compose.onNodeWithText("Greenlight movie").performScrollTo().performClick()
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
