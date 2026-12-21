package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class EmpireSimulationScenarioDeviceTest {
    @get:Rule val compose=createComposeRule()

    @Test fun savedScenarioCanBeReopenedAndCompared() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val storage=EmpireSimulationScenarioStore(context)
        val oldIds=storage.list().map { it.id }.toSet()
        try {
            compose.setContent { MaterialTheme { EmpireSimulationMode(onBack={}) } }
            compose.onNodeWithTag("simulation-save").performScrollTo().performClick()
            compose.waitForIdle()
            val created=storage.list().first { it.id !in oldIds }
            assertEquals(created.spec,EmpireSimulationScenarioStore(context).list().first { it.id==created.id }.spec)
            compose.onNodeWithTag("simulation-load").performScrollTo().performClick()
            compose.onNodeWithTag("simulation-select-saved-${created.id}").assertIsDisplayed().performClick()
            compose.onNodeWithTag("simulation-baseline").performScrollTo().performClick()
            compose.onNodeWithTag("simulation-select-baseline-${created.id}").assertIsDisplayed().performClick()
            compose.onNodeWithTag("simulation-run").performScrollTo().performClick()
            compose.waitUntil(timeoutMillis=60000) {
                compose.onAllNodesWithTag("simulation-comparison-result").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("simulation-comparison-result").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Challenger: 0 better · 1 tied · 0 worse").performScrollTo().assertIsDisplayed()
        } finally {
            storage.list().filter { it.id !in oldIds }.forEach { storage.delete(it.id) }
        }
    }
}
