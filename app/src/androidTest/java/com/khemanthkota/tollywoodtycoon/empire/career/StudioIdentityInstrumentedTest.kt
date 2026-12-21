package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudioIdentityInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun editorPersistsIdentityAndKeepsTheCreditOnAnEarlierRelease() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        try {
            val earlier = StudioIdentity("Old label", "Original credit", StudioPalette.PLUM, StudioEmblem.FRAME)
            val film = FilmResult("A prior release", 67, 210, 25, 120, 100, 0, studioIdentity = earlier)
            assertTrue(store.write(Save(history = listOf(film), studioIdentity = earlier)))
            compose.setContent { EmpireScreen(onBack = {}) }
            compose.onNodeWithText("Edit studio identity").performScrollTo().performClick()
            compose.onNodeWithText("Studio name").performTextReplacement("Blue Harbor Studios")
            compose.onNodeWithText("Tagline").performTextReplacement("Stories beyond the shore")
            compose.onNodeWithText("Ocean").performScrollTo().performClick()
            compose.onNodeWithText("Spotlight").performScrollTo().performClick()
            compose.onNodeWithText("Save identity").performClick()
            compose.onNodeWithText("Blue Harbor Studios").performScrollTo().assertIsDisplayed()

            val restored = store.load()
            assertEquals(
                StudioIdentity("Blue Harbor Studios", "Stories beyond the shore", StudioPalette.OCEAN, StudioEmblem.SPOTLIGHT),
                restored.studioIdentity
            )
            assertEquals(earlier, restored.history.single().studioIdentity)

            val legacy = JSONObject(requireNotNull(prefs.getString("career", null)))
            legacy.remove("studioIdentity")
            legacy.getJSONArray("history").getJSONObject(0).remove("studioIdentity")
            assertTrue(prefs.edit().putString("career", legacy.toString()).commit())
            assertEquals(StudioIdentity(), store.load().studioIdentity)
            assertEquals(StudioIdentity(), store.load().history.single().studioIdentity)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
