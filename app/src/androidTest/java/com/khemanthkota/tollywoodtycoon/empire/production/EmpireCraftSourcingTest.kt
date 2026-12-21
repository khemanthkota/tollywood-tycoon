package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmpireCraftSourcingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun longCrewPreviewKeepsConfirmationVisibleAndAppliesReviewedQuotes() {
        val empty = CraftSourcingPlan(emptyMap())
        val market = CraftQuoteMarket(0, ProductionScale.INDEPENDENT, requiresOwnedCrew = true, itemized = true)
        val target = 500L
        val expected = empty.autoPlan(CraftStage.PRE_PRODUCTION, target, 700, market)
        assertTrue(expected.assignments.size >= 24)
        var applied: CraftSourcingPlan? = null
        compose.setContent {
            MaterialTheme {
                EmpireCraftSourcing(CraftStage.PRE_PRODUCTION, empty, 800, 700, market, EconomicDifficulty.STANDARD,
                    planningBudget = target, onAssign = { _, _ -> }, onApplyPlan = { applied = it }, onDismiss = {})
            }
        }

        compose.onNodeWithText("Crew target 500K CC · Cash limit 800K CC").assertIsDisplayed()
        compose.onNodeWithText("Auto-plan open roles").performScrollTo().performClick()
        compose.onNodeWithText("Review quote details").performScrollTo().performClick()
        assertNull(applied)
        compose.onNodeWithText("Confirm crew plan").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(expected, applied) }
    }
}
