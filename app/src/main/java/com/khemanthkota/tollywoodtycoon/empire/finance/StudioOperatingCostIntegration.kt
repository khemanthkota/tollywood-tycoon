package com.khemanthkota.tollywoodtycoon.empire

internal fun Save.monthlyOperatingCosts(day: Int): StudioOperatingCosts {
    if (!BusinessCalendar.monthBoundary(day)) return StudioOperatingCosts()
    val internalCrew = CraftInvestment.IN_HOUSE in crafts.values ||
        slots.movies.any { CraftInvestment.IN_HOUSE in it.crafts.values }
    val real = studioOperatingCosts(day, owned, craftAssets.upkeep * care.plan.upkeepPercent / 100, craftAssets.levels.isNotEmpty(),
        internalCrew, craftStaff.specialists.isNotEmpty(), managers.isNotEmpty())
    return StudioOperatingCosts(marketCost(real.maintenance.toInt(),day).toLong(),marketCost(real.utilities.toInt(),day).toLong(),marketCost(real.insurance.toInt(),day).toLong())
}

internal fun Save.monthlyTheaterBills(day: Int): Long =
    if (BusinessCalendar.monthBoundary(day)) {
        theaters.filter { it.operating(day) }.sumOf { marketCost(it.monthly,day).toLong() }
    } else 0L

internal fun Save.nextStudioOperatingCosts(): StudioOperatingCosts =
    monthlyOperatingCosts((gameDay + 1..gameDay + 32).first(BusinessCalendar::monthBoundary))
