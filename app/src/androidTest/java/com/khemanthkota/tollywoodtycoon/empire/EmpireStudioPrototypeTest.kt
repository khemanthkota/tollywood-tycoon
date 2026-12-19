package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EmpireStudioPrototypeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun loadsOfflineScenesAndRoutesToExistingOwnership() {
        var managed: FilmCraft? = null
        val assets = CraftAssets(levels = mapOf(
            FilmCraft.EDITING to mapOf(CraftAssetKind.FACILITY to CraftCapability.PROFESSIONAL)))
        compose.setContent {
            EmpireStudioPrototype(assets, setOf(FilmCraft.EDITING), false, {}, { managed = it })
        }
        awaitScene()
        capture("studio3d-backlot")
        compose.onNodeWithTag("studio3d-Soundstage").performClick()
        awaitScene()
        compose.onNodeWithText("Preview · You don't own this facility yet.").assertIsDisplayed()
        capture("studio3d-soundstage")
        compose.onNodeWithText("Zoom +").performClick()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.CINEMATOGRAPHY, managed) }
        compose.onNodeWithText("Backlot").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Editing").performClick()
        awaitScene()
        compose.onNodeWithText("In use · Professional facility").assertIsDisplayed()
        capture("studio3d-editing")
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.EDITING, managed) }
    }

    private fun awaitScene() {
        compose.waitUntil(25_000) {
            compose.onAllNodesWithTag("studio3d-ready").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(name: String) {
        // Allow a full three-second frame sample after assets have loaded.
        Thread.sleep(3700)
        saveGameplayScreenshot(name)
    }
}
