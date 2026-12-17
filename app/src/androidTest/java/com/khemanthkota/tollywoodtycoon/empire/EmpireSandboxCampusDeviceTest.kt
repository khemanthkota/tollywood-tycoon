package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class EmpireSandboxCampusDeviceTest {
    @get:Rule val compose=createComposeRule()

    @Test fun presetAndSingleFacilityChangesPersist() {
        val store=EmpireSandboxCampusStore(InstrumentationRegistry.getInstrumentation().targetContext)
        val original=store.load()
        try {
            assertTrue(store.save(CraftAssets()))
            compose.setContent { MaterialTheme { EmpireSimulationCampus(onBack={}) } }
            compose.onNodeWithTag("sandbox-build-all").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-preset-BASIC").performClick()
            compose.waitForIdle()
            assertEquals(FilmCraft.entries.size,store.load().levels.size)
            compose.onNodeWithTag("campus-find-facility").performScrollTo().performClick()
            compose.onNodeWithTag("campus-facility-WRITING").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-tier-FACILITY-NONE").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-close-facility").performClick()
            compose.waitForIdle()
            val saved=store.load()
            assertNull(saved.level(FilmCraft.WRITING,CraftAssetKind.FACILITY))
            assertEquals(CraftCapability.BASIC,saved.level(FilmCraft.WRITING,CraftAssetKind.EQUIPMENT))
        } finally { store.save(original) }
    }
    @Test fun swapFacilitiesThroughMapPickerAndResetPersists() {
        val store=EmpireSandboxCampusStore(InstrumentationRegistry.getInstrumentation().targetContext)
        val original=store.loadLayout()
        try {
            assertTrue(store.saveLayout(SandboxCampusLayout()))
            val initial=store.loadLayout()
            compose.setContent { MaterialTheme { EmpireSimulationCampus(onBack={}) } }
            compose.onNodeWithTag("campus-find-facility").performScrollTo().performClick()
            compose.onNodeWithTag("campus-facility-WRITING").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-move-facility").performScrollTo().performClick()
            compose.onNodeWithTag("campus-find-facility").performScrollTo().performClick()
            compose.onNodeWithTag("campus-facility-EDITING").performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(initial.plot(FilmCraft.EDITING),store.loadLayout().plot(FilmCraft.WRITING))
            assertEquals(initial.plot(FilmCraft.WRITING),store.loadLayout().plot(FilmCraft.EDITING))
            compose.onNodeWithTag("sandbox-reset-layout").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-confirm-reset-layout").performClick()
            compose.waitForIdle()
            assertEquals(initial,store.loadLayout())
        } finally { store.saveLayout(original) }
    }
}
