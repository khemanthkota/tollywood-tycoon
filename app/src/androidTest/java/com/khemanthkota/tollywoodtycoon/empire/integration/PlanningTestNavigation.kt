package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

/** Navigate the actual compact planning tiles, not the removed inline form. */
internal fun ComposeTestRule.openPlanning(section: String) {
    onNodeWithTag("planning-tile-" + section).performScrollTo().performClick()
    waitForIdle()
}

internal fun ComposeTestRule.finishPlanning() {
    onNodeWithTag("planning-window-done").performClick()
    waitForIdle()
}
