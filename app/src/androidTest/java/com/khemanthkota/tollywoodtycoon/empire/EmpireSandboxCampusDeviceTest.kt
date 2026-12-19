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
            compose.onNodeWithTag("campus-lighting-NIGHT").performScrollTo().performClick().assertIsSelected()
            compose.onNodeWithTag("campus-rotate-right").performScrollTo().performClick()
            compose.onNodeWithTag("campus-lighting-GOLDEN").performScrollTo().performClick().assertIsSelected()
            compose.onNodeWithTag("campus-lighting-DAY").performScrollTo().performClick().assertIsSelected()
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
    @Test fun graphicsQualityPersistsAndFullScreenCampusRemainsInteractive() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = EmpireSandboxCampusStore(context)
        val prefs = context.getSharedPreferences("empire_graphics", 0)
        val originalQuality = prefs.getString("quality", null)
        val originalCampus = store.load()
        try {
            assertTrue(store.save(sandboxFullCampus(CraftCapability.PROFESSIONAL)))
            compose.setContent { MaterialTheme { EmpireSimulationCampus(onBack = {}) } }
            compose.onNodeWithTag("campus-open-fullscreen").performScrollTo().performClick()
            compose.onNodeWithTag("campus-construction-progress").assertIsDisplayed()
            compose.onNodeWithTag("campus-graphics").performClick()
            compose.onNodeWithTag("campus-quality-LOW").performClick()
            compose.waitForIdle()
            assertEquals("LOW", prefs.getString("quality", null))
            compose.onNodeWithTag("campus-graphics").performClick()
            compose.onNodeWithTag("campus-quality-HIGH").performClick()
            compose.onNodeWithTag("campus-rotate-right").performClick()
            compose.onNodeWithTag("campus-zoom-in").performClick()
            compose.onNodeWithTag("campus-3d-map").assertIsDisplayed()
            saveGameplayScreenshot("campus-fullscreen-high")
            compose.onNodeWithTag("campus-find-facility").performClick()
            compose.onNodeWithTag("campus-facility-EDITING").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-close-facility").assertExists()
            saveGameplayScreenshot("campus-editing-interior")
            assertEquals("HIGH", prefs.getString("quality", null))
        } finally {
            prefs.edit().putString("quality", originalQuality).commit()
            store.save(originalCampus)
        }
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
    @Test fun cameraWorkbenchControlsApplySettingsWithoutChangingAssets() {
        val store=EmpireSandboxCampusStore(InstrumentationRegistry.getInstrumentation().targetContext)
        val original=store.load()
        val originalSettings=store.loadEquipmentSettings()
        try {
            val equipped=sandboxFullCampus(CraftCapability.BASIC)
            assertTrue(store.save(equipped))
            assertTrue(store.saveEquipmentSettings(emptyMap()))
            compose.setContent { MaterialTheme { EmpireSimulationCampus(onBack={}) } }
            compose.onNodeWithTag("campus-find-facility").performScrollTo().performClick()
            compose.onNodeWithTag("campus-facility-CINEMATOGRAPHY").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-open-equipment").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-equipment-scene").assertExists()
            compose.onNodeWithTag("sandbox-equipment-capture").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithTag("sandbox-equipment-power").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-equipment-capture").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-equipment-power").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-equipment-samples").performScrollTo().assertTextContains("Samples logged: 1")
            compose.onNodeWithTag("sandbox-equipment-apply").performScrollTo().performClick()
            assertEquals(SandboxEquipmentSample(.5f,.5f),store.loadEquipmentSettings()[FilmCraft.CINEMATOGRAPHY])
            compose.onNodeWithTag("sandbox-equipment-close").performScrollTo().performClick()
            assertEquals(equipped,store.load())
        } finally {store.save(original);store.saveEquipmentSettings(originalSettings)}
    }
    @Test fun reservedDepartmentShowsAssignedMovie(){
        val store=EmpireSandboxCampusStore(InstrumentationRegistry.getInstrumentation().targetContext)
        val original=store.load()
        try {
            val campus=CraftAssets().sandboxSetTier(FilmCraft.WRITING,CraftAssetKind.EQUIPMENT,CraftCapability.BASIC)
                .sandboxSetTier(FilmCraft.WRITING,CraftAssetKind.FACILITY,CraftCapability.BASIC)
            assertTrue(store.save(campus))
            val spec=EmpireSimulationSpec("Booked movie",
                Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
                Director.entries.first(),Genre.ACTION,null,campusAssets=campus)
            val session=SandboxProductionSession(spec).choose(SandboxStageOption.STANDARD)
            val portfolio=SandboxProductionPortfolio(listOf(SandboxMovieProject("movie",session)),
                resourceLimits=SandboxResourceLimits(campusBookings=true))
            compose.setContent { MaterialTheme { EmpireSimulationCampus(onBack={},portfolio=portfolio) } }
            compose.onNodeWithTag("sandbox-campus-bookings").performScrollTo().assertTextContains("1 department reserved",substring=true)
            compose.onNodeWithTag("campus-find-facility").performScrollTo().performClick()
            compose.onNodeWithTag("campus-facility-WRITING").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-campus-booking-detail").performScrollTo().assertTextContains("Reserved: Booked movie")
        }finally{store.save(original)}
    }
}
