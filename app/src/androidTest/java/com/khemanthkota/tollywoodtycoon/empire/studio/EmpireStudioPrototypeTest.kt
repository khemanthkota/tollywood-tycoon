package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EmpireStudioPrototypeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun loadsOfflineScenesAndRoutesToExistingOwnership() {
        var managed: FilmCraft? = null
        val assets = CraftAssets(levels = mapOf(
            FilmCraft.EDITING to mapOf(CraftAssetKind.FACILITY to CraftCapability.PROFESSIONAL)))
        var openedProduction = false
        val sharedLighting = mutableStateOf(CampusLighting.DAY)
        compose.setContent {
            EmpireStudioPrototype(assets, setOf(FilmCraft.EDITING, FilmCraft.MUSIC), false, {},
                { managed = it }, { openedProduction = true }, initialScene = StudioScene.Editing, selectedLighting = sharedLighting.value,
                onLightingChange = { sharedLighting.value = it })
        }
        awaitScene()
        compose.onNodeWithText("In use · Professional facility").assertIsDisplayed()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.EDITING, managed) }
        compose.onNodeWithText("Backlot").performClick()
        awaitScene()
        capture("studio3d-backlot")
        chooseLighting(CampusLighting.GOLDEN)
        capture("studio3d-golden-hour")
        chooseLighting(CampusLighting.NIGHT)
        compose.runOnIdle { assertEquals(CampusLighting.NIGHT, sharedLighting.value) }
        capture("studio3d-night")
        compose.onNodeWithTag("studio3d-Soundstage").performClick()
        awaitScene()
        compose.onNodeWithText("Preview · You don't own this facility yet.").assertIsDisplayed()
        awaitLighting(CampusLighting.NIGHT)
        compose.onNodeWithTag("studio3d-lighting-NIGHT").assertIsSelected()
        chooseLighting(CampusLighting.DAY)
        capture("studio3d-soundstage")
        compose.onNodeWithText("Zoom +").performClick()
        compose.onNodeWithTag("studio3d-orbit-left").performClick()
        compose.onNodeWithTag("studio3d-orbit-right").performClick()
        compose.onNodeWithTag("studio3d-camera-views").performClick()
        compose.onNodeWithTag("studio3d-view-CLOSE").performClick()
        awaitScene()
        compose.onNodeWithText("Close-up").assertIsDisplayed()
        compose.onNodeWithTag("studio3d-camera-reset").performClick()
        awaitScene()
        compose.onNodeWithText("Overview").assertIsDisplayed()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.CINEMATOGRAPHY, managed) }
        compose.onNodeWithText("Backlot").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Editing").performClick()
        awaitScene()
        compose.onNodeWithText("In use · Professional facility").assertIsDisplayed()
        capture("studio3d-editing")
        compose.onNodeWithText("Open current production").performClick()
        compose.runOnIdle { assertEquals(true, openedProduction) }
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.EDITING, managed) }
        compose.onNodeWithText("Backlot").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Recording").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithText("In use · Preview only, not owned").assertIsDisplayed()
        compose.onNodeWithText("Open current production").assertExists()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.MUSIC, managed) }
        compose.onNodeWithText("Backlot").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Wardrobe").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.COSTUME, managed) }
        compose.onNodeWithText("Backlot").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Effects").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.VISUAL_EFFECTS, managed) }
        compose.onNodeWithText("All craft facilities").performClick()
        compose.onNodeWithTag("studio3d-facility-filter").performClick()
        compose.onNodeWithTag("studio3d-facility-search").performTextInput("set workshop")
        compose.onNodeWithTag("studio3d-facility-SET_CONSTRUCTION").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.SET_CONSTRUCTION, managed) }
        compose.onNodeWithText("Backlot").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-district-CreativeDistrict").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-ScriptStudio").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.WRITING, managed) }
        compose.onNodeWithText("Creative district").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-district-Backlot").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Soundstage").assertExists()
        compose.onNodeWithTag("studio3d-district-TechnicalDistrict").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-ArtStudio").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.ART_DIRECTION, managed) }
        compose.onNodeWithText("Technical district").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-district-FinishingDistrict").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-animation-ready").assertExists()
        compose.onNodeWithTag("studio3d-ProductionSound").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-animation-ready").assertExists()
        compose.onNodeWithTag("studio3d-manage").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.PRODUCTION_SOUND, managed) }
        compose.onNodeWithText("Finishing district").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-district-Backlot").performScrollTo().performClick()
        awaitScene()
    }

    private fun chooseLighting(mode: CampusLighting) {
        compose.onNodeWithTag("studio3d-lighting-${mode.name}").performScrollTo().performClick().assertIsSelected()
        awaitLighting(mode)
    }

    private fun awaitLighting(mode: CampusLighting) {
        compose.waitUntil(25_000) {
            compose.onAllNodesWithTag("studio3d-lighting-applied-${mode.name}").fetchSemanticsNodes().isNotEmpty()
        }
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
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val automation = instrumentation.uiAutomation
        fun shell(command: String): String = android.os.ParcelFileDescriptor.AutoCloseInputStream(
            automation.executeShellCommand(command)).bufferedReader().use { it.readText() }
        val packageName = instrumentation.targetContext.packageName
        val layer = shell("dumpsys SurfaceFlinger --list").lineSequence()
            .firstOrNull { packageName in it && "BLAST" in it && '\'' !in it }
        val times = layer?.let {
            shell("dumpsys SurfaceFlinger --latency '$it'").lineSequence().drop(1).mapNotNull { row ->
                row.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull()
                    ?.takeIf { time -> time > 0 && time < Long.MAX_VALUE }
            }.distinct().sorted().toList()
        }.orEmpty()
        val presented = if (times.size > 1 && times.last() > times.first()) {
            (times.size - 1) * 1e9 / (times.last() - times.first())
        } else null
        val pss = shell("dumpsys meminfo $packageName").lineSequence()
            .firstOrNull { "TOTAL PSS:" in it }?.trim()
        android.util.Log.i("EmpireStudio3D", "$name SurfaceFlingerPresentedHz=$presented $pss")
    }
}
