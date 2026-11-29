package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DeadlineOverlayGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsADeadlineOverScrolledAssetsAtTenTimesAndRespondsToPauseAndReview() {
        val scroll = ScrollState(0)
        val day = 12
        val speed = mutableIntStateOf(10)
        val notices = mutableStateOf(emptyList<SimulationDeadline>())
        val deal = SimulationDeadline("offer", "Lotus Stream · New film", day + 1, DeadlineDestination.OTT)
        var reviewed: SimulationDeadline? = null
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().testTag("assets-scroll").verticalScroll(scroll)) {
                    repeat(28) { Text("Studio asset ${it + 1}", Modifier.height(64.dp)) }
                }
                SimulationDeadlineOverlay(notices.value, day, speed.intValue, reducedMotion = true,
                    onSpeed = { speed.intValue = it }, onAcknowledge = { notices.value = emptyList() },
                    onReview = { reviewed = it; notices.value = emptyList() })
            }
        }
        compose.onNodeWithTag("assets-scroll").performTouchInput { swipeUp() }
        compose.runOnIdle {
            assertTrue(scroll.value > 0)
            notices.value = listOf(deal)
        }

        compose.onNodeWithTag("deadline-overlay").assertIsDisplayed()
        compose.onNodeWithText("1 day left").assertIsDisplayed()
        compose.onNodeWithText("Lotus Stream · New film").assertIsDisplayed()
        compose.onNodeWithText("Pause").performClick()
        compose.runOnIdle { assertEquals(0, speed.intValue) }
        compose.onNodeWithText("Review").performClick()
        compose.runOnIdle { assertEquals(deal, reviewed) }
        compose.onNodeWithTag("deadline-overlay").assertDoesNotExist()
    }

    @Test fun keepsTheSelectedDeadlineWhenAnotherOfferChangesTheList() {
        val upcoming = SimulationDeadline("first", "First agreement", 14, DeadlineDestination.CONTRACTS)
        val selected = SimulationDeadline("second", "Second agreement", 15, DeadlineDestination.CONTRACTS)
        val added = SimulationDeadline("added", "Another agreement", 13, DeadlineDestination.ASSETS)
        val notices = mutableStateOf(listOf(upcoming, selected))
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                SimulationDeadlineOverlay(notices.value, 12, 1, reducedMotion = true,
                    onSpeed = {}, onReview = {}, onAcknowledge = {})
            }
        }
        compose.onNodeWithText("Deadline 1 of 2 · Next").performClick()
        compose.onNodeWithText("Second agreement").assertIsDisplayed()
        compose.runOnIdle { notices.value = listOf(added, selected) }
        compose.onNodeWithText("Second agreement").assertIsDisplayed()
        compose.onNodeWithText("Deadline 2 of 2 · Next").assertIsDisplayed()
    }
}
