package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CastingProfilesTest {
    @get:Rule val compose = createComposeRule()

    @Test(timeout = 30_000) fun actorAndDirectorSearchOpenTheirIndividualProfiles() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val trust = StudioRelationships().change(Talent.NEWCOMER.name, 12)
            assertTrue(CareerStore(context).write(Save(career = Career(seed = 42), relationships = trust)))
            compose.setContent { MaterialTheme { EmpireScreen(onBack = {}) } }

            compose.onNodeWithTag("studio-plan-movie").performScrollTo().performClick()
            compose.openPlanning("Cast")
            compose.onNodeWithText("Find lead talent").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextReplacement(Talent.NEWCOMER.displayName)
            compose.onNodeWithTag("roster-results").performScrollTo()
            compose.onNodeWithContentDescription("Open profile for ${Talent.NEWCOMER.displayName}")
                .performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithTag("celebrity-profile-name")
                .assertIsDisplayed().assertTextEquals(Talent.NEWCOMER.displayName)
            compose.onNodeWithContentDescription("Studio trust")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(.62f, 0f..1f)))
            compose.onNodeWithTag("celebrity-profile-close").performClick()
            compose.onNodeWithTag("roster-picker-close").performClick() // Returning from the profile restores the picker.

            compose.finishPlanning()
            compose.openPlanning("Director")
            compose.onNodeWithText("Find a director").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextReplacement(Director.DEBUT.displayName)
            compose.onNodeWithTag("roster-results").performScrollTo()
            compose.onNodeWithContentDescription("Open profile for ${Director.DEBUT.displayName}")
                .performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithTag("celebrity-profile-name")
                .assertIsDisplayed().assertTextEquals(Director.DEBUT.displayName)
            compose.onNodeWithText("Booking fee 20K CC").assertExists()
            compose.onNodeWithTag("celebrity-profile-tab-Skills").performScrollTo().performClick()
            compose.onNodeWithText("Storytelling · estimated 60–69").assertExists()
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
