package com.khemanthkota.tollywoodtycoon.content

import com.khemanthkota.tollywoodtycoon.empire.Director
import com.khemanthkota.tollywoodtycoon.empire.EmpireCampusBuilding
import com.khemanthkota.tollywoodtycoon.empire.EmpireAssetCatalog
import com.khemanthkota.tollywoodtycoon.empire.Talent

/** Stable engine identity allowlists; only the presentation layer reads them. */
internal object ContentPackTargets {
    val rosterIds = (Talent.entries.map { "talent:" + it.name } +
        Director.entries.map { "director:" + it.name }).toSet()
    val artworkIds = (EmpireCampusBuilding.entries.map { "building:" + it.name } +
        EmpireAssetCatalog.allTechnologies.map { "asset:" + it.id } +
        listOf("stage:planning", "stage:shooting", "stage:editing", "stage:premiere")).toSet()
}
