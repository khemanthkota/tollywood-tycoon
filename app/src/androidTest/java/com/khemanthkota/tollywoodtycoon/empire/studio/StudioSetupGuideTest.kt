package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class StudioSetupGuideTest {
    @get:Rule val compose = createComposeRule()

    @Test fun crewAndFilmChoicesUpdateThePracticeBudget() {
        compose.setContent { StudioSetupGuide {} }
        repeat(2) { compose.onNodeWithText("Next").performClick() }
        compose.onNodeWithText("Cash remaining 185K CC").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("3").performScrollTo().performClick()
        compose.onNodeWithText("Short by 45K CC. Reduce the film count or raise more cash.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Buy a kit").performScrollTo().performClick()
        compose.onNodeWithText("Short by 35K CC. Reduce the film count or raise more cash.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("2").performScrollTo().performClick()
        compose.onNodeWithText("Cash remaining 50K CC").performScrollTo().assertIsDisplayed()
    }
}
