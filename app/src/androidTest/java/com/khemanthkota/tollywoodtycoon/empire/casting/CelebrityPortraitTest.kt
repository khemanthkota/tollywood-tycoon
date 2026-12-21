package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khemanthkota.tollywoodtycoon.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CelebrityPortraitTest {
    @get:Rule val compose = createComposeRule()

    @Test fun profileUsesExistingPortraitsAndKeepsSkillsAndFilmographyAvailable() {
        val profile = Talent.NEWCOMER.profile()
        val openingAge = profile.ageAt(0)
        assertEquals(R.drawable.empire_portrait_aadi, profile.portraitAt(0))
        assertEquals(R.drawable.empire_portrait_aadi_mature, profile.portraitAt((45 - openingAge) * 366))
        assertEquals(R.drawable.empire_portrait_aadi_senior, profile.portraitAt((60 - openingAge) * 366))
        assertEquals(R.drawable.empire_portrait_naveen, Talent.NAVEEN_CHERUVU.profile().portraitAt(0))
        compose.setContent {
            MaterialTheme { EmpireCelebrityProfile(profile, trust = 50, activeAgreement = null, onDismiss = {}) }
        }

        compose.onNodeWithText(profile.name).assertIsDisplayed()
        compose.onNodeWithText("Photos").assertDoesNotExist()
        compose.onNodeWithText("Skills").performClick()
        compose.onNodeWithText("Skill ratings").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Filmography").performClick()
        compose.onNodeWithText("No public feature credits yet.").assertIsDisplayed()
    }

    @Test fun premierePosterDisplaysItsSavedTitleAndStory() {
        val film = FilmResult("River premiere", 77, 300, 100, 235, 200, 0, genre = Genre.DRAMA,
            posterStory = StoryScript.RIVER_HOUSE)
        compose.setContent { MaterialTheme { EmpirePremierePoster(film) } }
        compose.onNodeWithText("River premiere").assertIsDisplayed()
        compose.onNodeWithText("Based on The River House").assertIsDisplayed()
    }

    @Test fun searchableCastingRosterOpensProfilesWithoutSelectingThePerformer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        try {
            assertTrue(store.write(Save(career = Career(seed = 42))))
            compose.setContent { MaterialTheme { EmpireScreen(onBack = {}) } }
            compose.onNodeWithTag("studio-plan-movie").performScrollTo().performClick()
            compose.openPlanning("Cast")
            compose.onNodeWithText("Find lead actress").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextInput(Talent.ESTABLISHED.displayName)
            compose.onNodeWithTag("roster-results").performScrollTo()
            compose.onNodeWithContentDescription("Open profile for ${Talent.ESTABLISHED.displayName}").performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithTag("celebrity-profile-name").assertIsDisplayed().assertTextEquals(Talent.ESTABLISHED.displayName)
            compose.onNodeWithTag("celebrity-profile-tab-Filmography").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("celebrity-profile-close").performClick()
            compose.onNodeWithText("Search by name").performTextReplacement(Talent.SRAVYA_GUMMADI.displayName)
            compose.onNodeWithTag("roster-results").performScrollTo()
            compose.onNodeWithTag("roster-select-${Talent.SRAVYA_GUMMADI.name}")
                .performScrollTo().assertIsDisplayed().assertIsNotEnabled().assertTextEquals("Selected")
            assertNull(store.load().pending)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
