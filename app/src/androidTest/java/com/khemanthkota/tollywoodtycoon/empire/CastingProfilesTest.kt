package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CastingProfilesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun actorAndDirectorCardsOpenTheirIndividualProfiles() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val trust = StudioRelationships().change(Talent.NEWCOMER.name, 12)
            assertTrue(CareerStore(context).write(Save(career = Career(seed = 42), relationships = trust)))
            assertEquals("Trust must survive save/load", 62, CareerStore(context).load().relationships.score(Talent.NEWCOMER.name))
            compose.setContent { MaterialTheme { EmpireScreen(onBack = {}) } }

            compose.onNodeWithText("Start / resume production").performScrollTo().performClick()
            compose.onNodeWithContentDescription("Profile for ${Talent.NEWCOMER.displayName}")
                .performScrollTo().performSemanticsAction(SemanticsActions.OnClick) { action -> check(action()) }
            compose.waitForIdle()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("About").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("About").assertIsDisplayed()
            compose.onNodeWithText("Studio trust 62/100", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(Talent.NEWCOMER.profile().biography).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Close").performClick()

            compose.onNodeWithContentDescription("Profile for ${Director.DEBUT.displayName}")
                .performScrollTo().performSemanticsAction(SemanticsActions.OnClick) { action -> check(action()) }
            compose.onNodeWithText(Director.DEBUT.profile().biography).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Booking fee ₹${Director.DEBUT.profile().fee}L").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Skills").performClick()
            compose.onNodeWithText("Skill ratings").performScrollTo().assertIsDisplayed()
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
