package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class EmpireCraftLessonsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showTheEffectOfTryingAJobThenMoveToTheNextCraft() {
        compose.setContent { MaterialTheme { EmpireCraftLessons {} } }
        compose.onNodeWithText("Next craft").assertIsNotEnabled()
        compose.onNodeWithText("Try without this craft").performScrollTo().performClick()
        compose.onNodeWithText("Without this craft: The actors may tell different stories.").assertExists()
        compose.onNodeWithText("Next craft").performClick()
        compose.onNodeWithText("Meet the movie crew · 2/24").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Meet the movie crew · 1/24").assertExists()
    }
}
