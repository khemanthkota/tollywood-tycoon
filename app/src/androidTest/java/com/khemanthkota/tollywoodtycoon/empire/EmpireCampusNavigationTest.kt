package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EmpireCampusNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun everyBuildingIsSelectableAndCoversItsCrafts() {
        var selected: EmpireCampusBuilding? = null
        val covered = EmpireCampusBuilding.entries.flatMap { it.crafts }
        assertEquals(FilmCraft.entries.toSet(), covered.toSet())
        assertEquals(covered.size, covered.toSet().size)
        compose.setContent {
            MaterialTheme { EmpireFilmCityCampus("QA Studio", "Tap a building", onBuilding = { selected = it }) }
        }
        EmpireCampusBuilding.entries.forEach { building ->
            compose.onNodeWithTag("campus-${building.name.lowercase()}").assertIsDisplayed().performClick()
            compose.runOnIdle { assertEquals(building, selected) }
        }
    }
}
