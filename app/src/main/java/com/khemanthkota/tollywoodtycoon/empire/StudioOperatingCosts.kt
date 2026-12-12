package com.khemanthkota.tollywoodtycoon.empire

internal data class StudioOperatingCosts(
    val maintenance: Long = 0,
    val utilities: Long = 0,
    val insurance: Long = 0,
) {
    val total: Long get() = maintenance + utilities + insurance
}

private val studioTechnologyById by lazy { EmpireAssetCatalog.allTechnologies.associateBy { it.id } }

internal fun Save.monthlyOperatingCosts(day: Int): StudioOperatingCosts {
    if (!BusinessCalendar.monthBoundary(day)) return StudioOperatingCosts()
    val assets = owned.filter { it.owner == "player" }
    val internalCrew = CraftInvestment.IN_HOUSE in crafts.values ||
        slots.movies.any { CraftInvestment.IN_HOUSE in it.crafts.values }
    val operating = craftAssets.levels.isNotEmpty() || assets.isNotEmpty() || internalCrew || craftStaff.specialists.isNotEmpty() || managers.isNotEmpty()
    val annualMaintenance = assets.sumOf {
        (it.value.toLong() * (studioTechnologyById[it.technologyId]?.maintenancePercent ?: 0) / 100).coerceAtLeast(1)
    }
    val annualInsurance = assets.sumOf { it.value.toLong() } / 100
    val period = (day.toLong() * 12 / 365 - 1) % 12 + 1
    fun monthlyShare(annual: Long): Long = annual * period / 12 - annual * (period - 1) / 12
    val real = StudioOperatingCosts(
        maintenance = craftAssets.upkeep.toLong() + if (internalCrew && assets.isEmpty()) 1 else monthlyShare(annualMaintenance),
        utilities = if (operating) 1 else 0,
        insurance = if (internalCrew && assets.isEmpty()) 1 else monthlyShare(annualInsurance),
    )
    return StudioOperatingCosts(marketCost(real.maintenance.toInt(),day).toLong(),marketCost(real.utilities.toInt(),day).toLong(),marketCost(real.insurance.toInt(),day).toLong())
}

internal fun Save.monthlyTheaterBills(day: Int): Long =
    if (BusinessCalendar.monthBoundary(day)) {
        theaters.filter { it.operating(day) }.sumOf { marketCost(it.acquisition.monthly,day).toLong() }
    } else 0L

internal fun Save.nextStudioOperatingCosts(): StudioOperatingCosts =
    monthlyOperatingCosts((gameDay + 1..gameDay + 32).first(BusinessCalendar::monthBoundary))
