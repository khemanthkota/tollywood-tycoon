package com.khemanthkota.tollywoodtycoon

import android.content.Intent
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.cinematycoonbid.game", appContext.packageName)
    }

    @Test
    fun legacyGameShellKeepsContentClearOfWindowInsets() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, com.cinematycoonbid.game.MainActivity::class.java)
            .putExtra("game_page", "privacy.html")
        ActivityScenario.launch<com.cinematycoonbid.game.MainActivity>(intent).use { scenario ->
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val root = activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
                val insets = requireNotNull(ViewCompat.getRootWindowInsets(root)).getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                )
                assertEquals(insets.left, root.paddingLeft)
                assertEquals(insets.top, root.paddingTop)
                assertEquals(insets.right, root.paddingRight)
                assertEquals(insets.bottom, root.paddingBottom)
            }
        }
    }
}
