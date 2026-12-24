package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test

class EmpireHelpAnswersTest {
    @get:Rule val compose = createComposeRule()

    @Test fun searchAndGroupsOpenAnswers() {
        compose.setContent {
            MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { EmpireHelpAnswers { Text("Screen tips") } } }
        }
        compose.onNodeWithText("Screen tips").assertIsDisplayed()
        compose.onNodeWithTag("help-group-Buildings").performScrollTo().performClick()
        compose.onNodeWithText("What is the Camera building for?", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("For cameras, camera movement and lighting.", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("empire-help-search").performScrollTo().performTextInput("auto rent")
        compose.onNodeWithText("Screen tips").assertDoesNotExist()
        compose.onNodeWithText("What does Auto-rent do?", substring = true).performClick()
        compose.onNodeWithText("Turn it off for any item you like.", substring = true).assertIsDisplayed()
        saveGameplayScreenshot("empire-help")
    }
}
