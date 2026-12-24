package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EmpireStudioYardTest {
    @get:Rule val compose = createComposeRule()
    private fun owner() = newMarketStudio(42).let {
        it.copy(career = it.career.copy(cash = 20_000), craftAssets = sandboxFullCampus(CraftCapability.BASIC)).accrueRent(60)
    }

    @Test fun oneTapOnAnyCoinCollectsEveryBuilding() {
        val save = mutableStateOf(owner())
        val before = save.value
        var opened: EmpireCampusBuilding? = null
        compose.setContent {
            MaterialTheme {
                Column(Modifier.widthIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    EmpireStudioYard(save.value, onCollect = { save.value.collectRent()?.let { save.value = it } }, onBuilding = { opened = it }, onResearch = {}, onCare = { _, _ -> })
                }
            }
        }
        compose.onNodeWithTag("rent-SOUNDSTAGE").assertIsDisplayed()
        saveGameplayScreenshot("studio-rent")
        compose.onNodeWithTag("yard-OFFICE").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(EmpireCampusBuilding.OFFICE, opened); assertEquals(before, save.value) }
        compose.onNodeWithTag("rent-CAMERA").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(before.career.cash + before.rent.total, save.value.career.cash.toLong()) }
        compose.onNodeWithTag("rent-SOUNDSTAGE").assertDoesNotExist()
        compose.onNodeWithTag("rent-collect-all").performScrollTo().assertIsNotEnabled()
    }

    @Test fun wornBuildingsShowTheirConditionAndCanBeRepaired() {
        val worn = EmpireCampusBuilding.entries.associateWith { 45_000 }
        val save = mutableStateOf(owner().let { it.copy(care = StudioCare(CarePlan.FULL, worn)) })
        compose.setContent {
            MaterialTheme {
                Column(Modifier.widthIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    EmpireStudioYard(save.value, onCollect = {}, onBuilding = {}, onResearch = {}, onCare = { next, _ -> assertNotNull(next); next?.let { save.value = it } })
                }
            }
        }
        // The care plans sit in a sideways row, so bring that row onto the screen first.
        compose.onNodeWithTag("repair-all").performScrollTo()
        compose.onNodeWithTag("care-HALF").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(CarePlan.HALF, save.value.care.plan) }
        compose.onNodeWithTag("repair-CAMERA").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(100, save.value.care.condition(EmpireCampusBuilding.CAMERA)) }
        saveGameplayScreenshot("building-care")
        compose.onNodeWithTag("repair-all").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(save.value.care.wear.isEmpty()) }
    }

    @Test fun researchCenterBuildsThenStartsAProject() {
        val save = mutableStateOf(owner())
        compose.setContent {
            MaterialTheme { EmpireResearchCenterDialog(save.value, onChange = { next, _ -> assertNotNull(next); next?.let { save.value = it } }, onDismiss = {}) }
        }
        compose.onNodeWithTag("research-build").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(save.value.lab.built) }
        compose.onNodeWithTag("research-MOVING_SETS").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(LabProject.MOVING_SETS, save.value.lab.current) }
        compose.onNodeWithText("Working on Quick-change moving sets", substring = true).performScrollTo().assertIsDisplayed()
        saveGameplayScreenshot("research-center")
    }
}
