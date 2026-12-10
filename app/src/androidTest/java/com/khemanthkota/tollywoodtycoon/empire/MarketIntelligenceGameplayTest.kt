package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.assertIsDisplayed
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

    @Test fun compareGenresAndRivalsBeforeFirstFilm() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val career = Career(seed = 42)
            assertTrue(CareerStore(context).write(Save(career = career)))
            compose.setContent { EmpireScreen(onBack = {}) }

            compose.onNode(hasText("Market") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
            compose.onNodeWithText("Audience trends • 1 Jan 2026").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Rival studios").performScrollTo().assertIsDisplayed()

            compose.onNode(hasText("Produce") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
            val signal = MarketIntelligence.genreSignals(0, ProductionEventSchedule.baseDuration, career.rivals)
                .first { it.genre == Genre.DRAMA }
            compose.onNodeWithText("DRAMA · ${signal.demandAtPremiere}%")
                .performScrollTo().performClick()
            compose.onNodeWithText("Today ${signal.demandToday}% of normal • Rival studios focused: ${signal.rivalsFocused}")
                .performScrollTo().assertIsDisplayed()
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
