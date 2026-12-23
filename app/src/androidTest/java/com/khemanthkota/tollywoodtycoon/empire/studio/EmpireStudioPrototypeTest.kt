package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.ui.test.*
import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.EDITING, managed) }
        compose.onNodeWithText("Backlot").performScrollTo().performClick()
        awaitScene()
        capture("studio3d-backlot")
        compose.onNodeWithTag("studio3d-controls-toggle").performClick()
        compose.onNodeWithTag("studio3d-bottom-panel").assertDoesNotExist()
        compose.onNodeWithTag("studio3d-camera-panel").assertDoesNotExist()
        compose.onNodeWithTag("studio3d-ready").assertExists()
        compose.onNodeWithTag("studio3d-close").assertIsDisplayed()
        saveGameplayScreenshot("studio3d-clear-view")
        compose.onNodeWithTag("studio3d-controls-toggle").performClick()
        compose.onNodeWithTag("studio3d-bottom-panel").assertIsDisplayed()
        compose.onNodeWithTag("studio3d-camera-panel").assertIsDisplayed()
        val cameraBounds = compose.onNodeWithTag("studio3d-camera-panel").fetchSemanticsNode().boundsInRoot
        val bottomBounds = compose.onNodeWithTag("studio3d-bottom-panel").fetchSemanticsNode().boundsInRoot
        val closeBounds = compose.onNodeWithTag("studio3d-close").fetchSemanticsNode().boundsInRoot
        assertTrue(cameraBounds.bottom <= bottomBounds.top + 1f)
        assertTrue(closeBounds.bottom <= cameraBounds.top + 1f)
        chooseLighting(CampusLighting.GOLDEN)
        capture("studio3d-golden-hour")
        chooseLighting(CampusLighting.NIGHT)
        compose.runOnIdle { assertEquals(CampusLighting.NIGHT, sharedLighting.value) }
        capture("studio3d-night")
        compose.onNodeWithTag("studio3d-Soundstage").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithText("Preview · You don't own this facility yet.").assertIsDisplayed()
        awaitLighting(CampusLighting.NIGHT)
        compose.onNodeWithTag("studio3d-lighting-NIGHT").assertIsSelected()
        chooseLighting(CampusLighting.DAY)
        capture("studio3d-soundstage")
        compose.onNodeWithText("Zoom +").performScrollTo().performClick()
        compose.onNodeWithTag("studio3d-orbit-left").performScrollTo().performClick()
        compose.onNodeWithTag("studio3d-orbit-right").performScrollTo().performClick()
        compose.onNodeWithTag("studio3d-camera-views").performScrollTo().performClick()
        compose.onNodeWithTag("studio3d-view-CLOSE").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-camera-views").performScrollTo().assertIsDisplayed().assertTextContains("Close-up")
        compose.onNodeWithTag("studio3d-camera-reset").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-camera-views").performScrollTo().assertIsDisplayed().assertTextContains("Overview")
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.CINEMATOGRAPHY, managed) }
        compose.onNodeWithText("Backlot").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Editing").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithText("In use · Professional facility").assertIsDisplayed()
        capture("studio3d-editing")
        compose.onNodeWithText("Open current production").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(true, openedProduction) }
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.EDITING, managed) }
        compose.onNodeWithText("Backlot").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Recording").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithText("In use · Preview only, not owned").assertIsDisplayed()
        compose.onNodeWithText("Open current production").assertExists()
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.MUSIC, managed) }
        compose.onNodeWithText("Backlot").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Wardrobe").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.COSTUME, managed) }
        compose.onNodeWithText("Backlot").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Effects").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.VISUAL_EFFECTS, managed) }
        compose.onNodeWithText("All craft facilities").performScrollTo().performClick()
        compose.onNodeWithTag("studio3d-facility-filter").performClick()
        compose.onNodeWithTag("studio3d-facility-search").performTextInput("set workshop")
        compose.onNodeWithTag("studio3d-facility-SET_CONSTRUCTION").performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.SET_CONSTRUCTION, managed) }
        compose.onNodeWithText("Backlot").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-district-CreativeDistrict").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-ScriptStudio").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.WRITING, managed) }
        compose.onNodeWithText("Creative district").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-district-Backlot").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-Soundstage").assertExists()
        compose.onNodeWithTag("studio3d-district-TechnicalDistrict").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-ArtStudio").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.ART_DIRECTION, managed) }
        compose.onNodeWithText("Technical district").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-district-FinishingDistrict").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-animation-ready").assertExists()
        // Surface detail mode can have been changed by a prior test or device preference.
        if(compose.onAllNodesWithTag("studio3d-detail-ready").fetchSemanticsNodes().isEmpty()) {
            compose.onNodeWithTag("studio3d-detail-toggle").performScrollTo().performClick()
            awaitScene()
        }
        compose.onNodeWithTag("studio3d-detail-ready").assertExists()
        capture("studio3d-finishing-detail")
        val detailImage = captureClearDistrict("studio3d-finishing-detail-clear")
        val initialRate = if(compose.onAllNodesWithTag("studio3d-frame-rate-30").fetchSemanticsNodes().isNotEmpty()) 30 else 60
        val otherRate = if(initialRate == 30) 60 else 30
        compose.onNodeWithTag("studio3d-frame-rate-$initialRate").assertExists()
        compose.onNodeWithTag("studio3d-frame-rate-toggle").performScrollTo().performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("studio3d-frame-rate-$otherRate").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("studio3d-ready").assertExists()
        compose.onNodeWithTag("studio3d-frame-rate-toggle").performScrollTo().performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("studio3d-frame-rate-$initialRate").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithTag("studio3d-detail-toggle").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-detail-ready").assertDoesNotExist()
        capture("studio3d-finishing-plain")
        val plainImage = captureClearDistrict("studio3d-finishing-plain-clear")
        try {
            assertNoSurfaceBlackout(plainImage,detailImage)
        } finally {
            plainImage.recycle()
            detailImage.recycle()
        }
        compose.onNodeWithTag("studio3d-detail-toggle").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-detail-ready").assertExists()
        compose.onNodeWithTag("studio3d-ProductionSound").performScrollTo().performClick()
        awaitScene()
        compose.onNodeWithTag("studio3d-animation-ready").assertExists()
        compose.onNodeWithTag("studio3d-manage").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.PRODUCTION_SOUND, managed) }
        compose.onNodeWithText("Finishing district").performScrollTo().performClick()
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

    private fun captureClearDistrict(name:String):Bitmap {
        compose.onNodeWithTag("studio3d-controls-toggle").performClick()
        compose.onNodeWithTag("studio3d-bottom-panel").assertDoesNotExist()
        compose.waitForIdle()
        Thread.sleep(400)
        saveGameplayScreenshot(name)
        val screenshot=checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        val image=checkNotNull(screenshot.copy(Bitmap.Config.ARGB_8888,false))
        if(screenshot!==image) screenshot.recycle()
        compose.onNodeWithTag("studio3d-controls-toggle").performClick()
        return image
    }

    // Compare the same daylight camera with controls hidden. Ignore the flat sky and
    // already-dark surfaces; a large drop on previously lit geometry catches material blackouts.
    private fun assertNoSurfaceBlackout(plain:Bitmap,detail:Bitmap) {
        assertEquals(plain.width,detail.width)
        assertEquals(plain.height,detail.height)
        fun luma(rgb:Int)=(54*Color.red(rgb)+183*Color.green(rgb)+19*Color.blue(rgb))/256
        val sky=plain.getPixel(plain.width/2,plain.height/6)
        fun isSky(rgb:Int)=abs(Color.red(rgb)-Color.red(sky))+
            abs(Color.green(rgb)-Color.green(sky))+abs(Color.blue(rgb)-Color.blue(sky))<12
        var eligible=0
        var blackened=0
        for(y in plain.height*3/10 until plain.height*8/10 step 3) {
            for(x in plain.width/20 until plain.width*19/20 step 3) {
                val source=plain.getPixel(x,y)
                val light=luma(source)
                if(light<75 || isSky(source)) continue
                eligible++
                if(luma(detail.getPixel(x,y))<light*.45f) blackened++
            }
        }
        android.util.Log.i("EmpireStudio3D","Surface blackout eligible=$eligible darkened=$blackened")
        assertTrue("Not enough lit foreground geometry for material comparison: $eligible",eligible>100)
        assertTrue("Surface blackout: $blackened / $eligible lit pixels",blackened<eligible*.12f)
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
