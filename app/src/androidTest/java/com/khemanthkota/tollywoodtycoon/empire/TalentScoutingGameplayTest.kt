package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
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
class TalentScoutingGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun scoutAndCastNewLead() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        val seed = 42
        val prospect = checkNotNull(TalentRoster().prospect(seed, 0))
        try {
            assertTrue(store.write(Save(career = Career(seed = seed))))
            compose.setContent { EmpireScreen(onBack = {}) }
            compose.onNodeWithText("Market").performClick()
            compose.onNodeWithText("Scout ${prospect.displayName} • ₹12L").performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(setOf(prospect), store.load().talentRoster.discovered)
            assertEquals(988, store.load().career.cash)
            assertEquals(-12L, store.load().accounts.taxableProfit)

            compose.onNodeWithText("Produce").performClick()
            compose.onNodeWithText("Movie title").performScrollTo().performTextInput("Scouted debut")
            compose.onNodeWithText("Total budget (lakh)").performScrollTo().performTextReplacement("250")
            val castIndex = store.load().let { it.talentRoster.available(it.career.completed).indexOf(prospect) }
            compose.onNodeWithTag("lead-cast-roster").performScrollTo().performScrollToIndex(castIndex)
            compose.onNodeWithContentDescription("Select ${prospect.displayName}").performClick()
            compose.onNodeWithText("Original story").performScrollTo().performClick()
            compose.onNodeWithText("Story premise").performScrollTo().performTextInput("A touring troupe returns to its first stage.")
            compose.onNodeWithText("Greenlight movie").performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(prospect, store.load().pending?.plan?.cast)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
