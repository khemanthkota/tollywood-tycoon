package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.onAllNodesWithText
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
            compose.onNode(hasText("Market") and isSelectable()).performClick()
            compose.onNodeWithText("Scout ${prospect.displayName} • 12K CC").performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(setOf(prospect), store.load().talentRoster.discovered)
            assertEquals(988, store.load().career.cash)
            assertEquals(-12L, store.load().accounts.taxableProfit)

            compose.onNode(hasText("Produce") and isSelectable()).performClick()
            compose.onNodeWithText("Movie title").performScrollTo().performTextInput("Scouted debut")
            compose.openPlanning("Budget")
            compose.onNodeWithText("Total budget (K CC)").performScrollTo().performTextReplacement("350")
            compose.finishPlanning()
            compose.openPlanning("Cast")
            val recruited = store.load()
            val castIndex = recruited.generationalRoster().performers.filter { candidate ->
                candidate.role == prospect.role && recruited.talentRoster.isAvailable(candidate, recruited.career.completed)
            }.indexOf(prospect)
            assertTrue("Scouted talent should appear in the casting roster", castIndex >= 0)
            val roster = if (prospect.role == LeadRole.ACTOR) "lead-cast-roster" else "lead-actress-roster"
            compose.onNodeWithTag(roster).performScrollTo().performScrollToIndex(castIndex)
            compose.onNodeWithContentDescription("Select ${prospect.displayName}").performClick()
            compose.finishPlanning()
            compose.openPlanning("Story")
            compose.onNodeWithText("Write your own premise").performScrollTo().performClick()
            compose.onNodeWithText("Story premise").performScrollTo().performTextInput("A touring troupe returns to its first stage.")
            compose.finishPlanning()
            compose.onNodeWithText("Start Production").performScrollTo().performClick()
            val overrun = compose.onAllNodesWithText("Start anyway")
            if (overrun.fetchSemanticsNodes().isNotEmpty()) overrun[0].performClick()
            compose.waitForIdle()
            val plan = store.load().pending?.plan
            assertEquals(prospect, if (prospect.role == LeadRole.ACTOR) plan?.leadActor else plan?.leadActress)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
