package com.khemanthkota.tollywoodtycoon

import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FilmCityLauncherTest {
    @get:Rule val compose = createAndroidComposeRule<CombinedGameSelectionActivity>()

    @Test fun menuArtworkThemePersistenceAndEmpireRoute() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_visual_preferences", android.content.Context.MODE_PRIVATE)
        val original = prefs.getString("theme", null)
        try {
            val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.film_city_launcher_atlas)
            assertEquals(1152, bitmap.width)
            assertEquals(768, bitmap.height)
            bitmap.recycle()

            listOf("Cinema Auction", "Cinema Empire", "Trivia Break", "Cinema Codewords", "TV & LAN PARTY PLAY").forEach {
                compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
            }
            screenshot("launcher")
            compose.onNodeWithText("Settings").performScrollTo().performClick()
            compose.onNodeWithText("Change theme").assertIsDisplayed()
            compose.onNodeWithText("Royal Cinema").performScrollTo().performClick()
            compose.onNodeWithText("Apply theme").performClick()
            compose.waitForIdle()
            assertEquals("ROYAL", prefs.getString("theme", null))
            compose.activityRule.scenario.recreate()
            compose.waitForIdle()
            assertEquals("ROYAL", prefs.getString("theme", null))
            compose.onNodeWithText("Settings").performScrollTo().performClick()
            compose.onNodeWithText("Royal Cinema").assertExists()
            screenshot("theme-settings")
            compose.onNodeWithText("Cancel").performClick()
            compose.onNodeWithText("Cinema Empire").performScrollTo().performClick()
            compose.waitUntil(timeoutMillis = 15_000) {
                compose.onAllNodesWithText("New career").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("New career").assertIsDisplayed()
            screenshot("empire-careers")
        } finally {
            assertTrue(prefs.edit().apply {
                if (original == null) remove("theme") else putString("theme", original)
            }.commit())
        }
    }

    private fun screenshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        listOf("mkdir -p /data/local/tmp/film-city-screenshots",
            "screencap -p /data/local/tmp/film-city-screenshots/$name.png").forEach { command ->
            ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).use { it.readBytes() }
        }
    }
}
