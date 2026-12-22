package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EmpireCampusNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun productionScenesRenderDistinctStagesAndKeepInspectionControls() {
        val stage = mutableStateOf(0)
        val genre = mutableStateOf(Genre.DRAMA)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize()) {
                    EmpireLiveProductionScene(stage.value,genre.value,.4f,running=true,
                        reducedMotion=true,interactive=true)
                }
            }
        }
        for (i in 0..3) {
            compose.runOnIdle { stage.value=i }
            compose.onNodeWithTag("live-production-scene").assertIsDisplayed()
            compose.onNodeWithText(productionSceneLook(i,Genre.DRAMA).label).assertIsDisplayed()
            compose.onNodeWithTag("live-scene-rotate").performClick()
            compose.waitForIdle()
            saveGameplayScreenshot("production-set-stage-$i")
        }
        compose.runOnIdle { stage.value=1; genre.value=Genre.COMEDY }
        compose.onNodeWithText("Comedy interior").assertIsDisplayed()
        compose.waitForIdle()
        saveGameplayScreenshot("production-set-comedy")
    }

    @Test fun finderFocusesAnActiveFacilityAndRoutesToManagement() {
        val plot = campusFacilities.first { it.craft == FilmCraft.WRITING }
        val point = CampusPoint(plot.x, .4f, plot.z)
        val pan = campusFocusPan(360f, 240f, .34f, 1.85f, point)
        val centered = CampusCamera(360f, 240f, .34f, 1.85f, pan.x, pan.y).project(point)
        assertEquals(180f, centered.x, .01f)
        assertEquals(120f, centered.y, .01f)
        var managed: FilmCraft? = null
        val assets = CraftAssets(levels = mapOf(FilmCraft.WRITING to mapOf(CraftAssetKind.FACILITY to CraftCapability.PROFESSIONAL)))
        compose.setContent {
            MaterialTheme {
                EmpireFilmCityCampus("QA Studio", "Tap a building", assets = assets,
                    activeCrafts = setOf(FilmCraft.WRITING), onCraft = { managed = it })
            }
        }
        compose.onNodeWithTag("campus-find-facility").performClick()
        compose.onNodeWithTag("campus-filter-ACTIVE").performScrollTo().performClick()
        compose.onNodeWithTag("campus-focus-WRITING").performScrollTo().performClick()
        compose.onNodeWithTag("campus-focused-WRITING").assertIsDisplayed()
        compose.onNodeWithTag("campus-manage-focused").performClick()
        compose.runOnIdle { assertEquals(FilmCraft.WRITING, managed) }
    }

    @Test fun tappingAnOwnedPlotEntersItsRoomWhileManagementStaysAvailable() {
        var entered: FilmCraft? = null
        var managed: FilmCraft? = null
        val craft = FilmCraft.WRITING
        val sharedLighting = mutableStateOf(CampusLighting.DAY)
        val plot = campusFacilities.first { it.craft == craft }
        val assets = CraftAssets(levels = mapOf(craft to mapOf(CraftAssetKind.FACILITY to CraftCapability.PROFESSIONAL)))
        compose.setContent {
            MaterialTheme {
                EmpireFilmCityCampus("QA Studio", "Tap a building", assets = assets,
                    layout = listOf(plot), onCraft = { managed = it }, onEnterInterior = { entered = it },
                    selectedLighting = sharedLighting.value, onLightingChange = { sharedLighting.value = it })
            }
        }
        compose.onNodeWithTag("campus-lighting-GOLDEN").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(CampusLighting.GOLDEN, sharedLighting.value); sharedLighting.value = CampusLighting.NIGHT }
        compose.onNodeWithTag("campus-lighting-NIGHT").assertIsSelected()
        fun focusPlot() {
            compose.onNodeWithTag("campus-find-facility").performClick()
            compose.onNodeWithTag("campus-focus-WRITING").performScrollTo().performClick()
            compose.onNodeWithTag("campus-focused-WRITING").assertIsDisplayed()
        }
        focusPlot()
        compose.onNodeWithTag("campus-enter-focused").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(craft, entered); entered = null }
        focusPlot()
        compose.onNodeWithTag("campus-manage-focused").performClick()
        compose.runOnIdle { assertEquals(craft, managed); managed = null }
        focusPlot()
        compose.onNodeWithTag("campus-3d-map").performTouchInput { click(center) }
        compose.runOnIdle { assertEquals(craft, entered); assertEquals(null, managed) }
    }

    @Test fun everyBuildingIsSelectableAndCoversItsCrafts() {
        var selected: EmpireCampusBuilding? = null
        val covered = EmpireCampusBuilding.entries.flatMap { it.crafts }
        assertEquals(FilmCraft.entries.toSet(), covered.toSet())
        assertEquals(covered.size, covered.toSet().size)
        compose.setContent {
            MaterialTheme { EmpireFilmCityCampus("QA Studio", "Tap a building", onBuilding = { selected = it }) }
        }
        compose.waitForIdle()
        saveGameplayScreenshot("campus-new-studio")
        compose.onNodeWithTag("campus-toggle-facilities").performClick()
        EmpireCampusBuilding.entries.forEach { building ->
            compose.onNodeWithTag("campus-${building.name.lowercase()}").assertIsDisplayed().performClick()
            compose.runOnIdle { assertEquals(building, selected) }
        }
    }
    @Test fun orbitAndZoomChangeProjectionAndAllCraftPlotsAreReachable() {
        val plot = CampusPoint(3f,1f,4f)
        val original = CampusCamera(360f,240f,0f,1f).project(plot)
        assertNotEquals(original, CampusCamera(360f,240f,1f,1f).project(plot))
        assertNotEquals(original, CampusCamera(360f,240f,0f,1.5f).project(plot))
        assertNotEquals(original, CampusCamera(360f,240f,0f,1f,.2f,.1f).project(plot))
        assertEquals(FilmCraft.entries.size, campusFacilities.size)
        assertEquals(FilmCraft.entries.toSet(), campusFacilities.map { it.craft }.toSet())
        val camera = CampusCamera(360f,240f,0f,1f)
        val first = campusFacilities.first()
        assertEquals(first.craft,camera.pickFacility(camera.project(CampusPoint(first.x,.12f,first.z)),CraftAssets()))
        var selected: FilmCraft? = null
        compose.setContent {
            MaterialTheme {
                val developed = CraftAssets(levels = FilmCraft.entries.associateWith {
                    mapOf(CraftAssetKind.FACILITY to CraftCapability.entries[it.ordinal % CraftCapability.entries.size])
                })
                EmpireFilmCityCampus("QA Studio", "Tap a building", assets = developed, onCraft = { selected = it })
            }
        }
        compose.onNodeWithTag("campus-rotate-right").performClick()
        compose.waitForIdle()
        saveGameplayScreenshot("campus-developed-rotated")
        compose.onNodeWithTag("campus-zoom-in").performClick()
        compose.onNodeWithTag("campus-pan-mode").performClick()
        compose.onNodeWithText("Drag: Pan").assertIsDisplayed()
        compose.onNodeWithTag("campus-reset").performClick()
        compose.onNodeWithTag("campus-open-fullscreen").performClick()
        compose.onNodeWithTag("campus-3d-map").assertIsDisplayed()
        compose.onNodeWithTag("campus-zoom-in").performClick()
        compose.waitForIdle()
        saveGameplayScreenshot("campus-fullscreen")
        compose.onNodeWithTag("campus-close-fullscreen").performClick()
        compose.onNodeWithTag("campus-3d-map").assertIsDisplayed()
        compose.onNodeWithTag("campus-find-facility").performClick()
        // Casting does not have a permanent specialist role; its facility must still be selectable.
        compose.onNodeWithTag("campus-facility-CASTING").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(FilmCraft.CASTING, selected) }
    }
    @Test fun facilityInspectionShowsPlannedAndOwnedModelsAndRotates() {
        val level = mutableStateOf<CraftCapability?>(null)
        val equipment = mutableStateOf<CraftCapability?>(null)
        val active = mutableStateOf(false)
        compose.setContent {
            MaterialTheme { EmpireFacilityModelPreview(FilmCraft.CINEMATOGRAPHY,level.value,equipment.value,active.value) }
        }
        compose.onNodeWithTag("facility-model-preview").assertIsDisplayed()
        compose.onNodeWithText("Planned · Basic").assertIsDisplayed()
        compose.onNodeWithTag("facility-model-interior").performClick()
        compose.onNodeWithText("Planned room").assertIsDisplayed()
        compose.onNodeWithTag("facility-model-rotate").performClick()
        compose.runOnIdle { level.value=CraftCapability.WORLD_CLASS }
        compose.onNodeWithText("Equipment unowned").assertIsDisplayed()
        compose.runOnIdle { equipment.value=CraftCapability.PROFESSIONAL }
        compose.onNodeWithText("Professional equipment").assertIsDisplayed()
        compose.runOnIdle { active.value=true }
        compose.onNodeWithText("Assigned to production").assertIsDisplayed()
        compose.waitForIdle()
        saveGameplayScreenshot("campus-facility-interior")
        compose.onNodeWithTag("facility-model-interior").performClick()
        compose.onNodeWithText("World-class · Owned").assertIsDisplayed()
        compose.waitForIdle()
        saveGameplayScreenshot("campus-facility-inspection")
    }
}
