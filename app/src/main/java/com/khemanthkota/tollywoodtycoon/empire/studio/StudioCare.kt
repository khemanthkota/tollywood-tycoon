package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import kotlin.math.roundToInt

/** How much of the yearly upkeep the studio pays, and how fast its buildings wear out in percent a year. */
internal enum class CarePlan(val label: String, val upkeepPercent: Int, val yearlyWear: Int) {
    FULL("Full care", 100, 3), HALF("Half care", 50, 10), NONE("No care", 0, 20)
}

/** At this condition or better a building works fully. Below it, savings and rent shrink. */
internal const val GOOD_CONDITION = 80
/** Below this condition a building is closed until it is repaired. */
internal const val CLOSED_CONDITION = 30
/** Repairing a completely worn building costs this percent of its price. */
private const val FULL_REPAIR_PERCENT = 25
private const val WORN_OUT = 100_000

/** [wear] is in thousandths of a percent. A building that is not listed is as good as new. */
internal data class StudioCare(val plan: CarePlan = CarePlan.FULL, val wear: Map<EmpireCampusBuilding, Int> = emptyMap()) {
    fun condition(building: EmpireCampusBuilding): Int = 100 - (wear[building] ?: 0) / 1000

    /** Percent of its normal work a building can still do. */
    fun performance(building: EmpireCampusBuilding): Int = condition(building).let {
        if (it >= GOOD_CONDITION) 100 else if (it < CLOSED_CONDITION) 0 else it * 100 / GOOD_CONDITION
    }

    fun encode(): JSONObject = JSONObject().put("plan", plan.name)
        .put("wear", JSONObject().apply { wear.forEach { (building, amount) -> put(building.name, amount) } })

    companion object {
        fun decode(json: JSONObject?): StudioCare {
            if (json == null) return StudioCare()
            val worn = json.optJSONObject("wear")
            return StudioCare(CarePlan.entries.firstOrNull { it.name == json.optString("plan") } ?: CarePlan.FULL,
                EmpireCampusBuilding.entries.filter { worn?.has(it.name) == true }.associateWith { worn!!.optInt(it.name).coerceIn(0, WORN_OUT) })
        }
    }
}

/** What everything in a building cost at opening-year prices. */
internal fun Save.buildingValue(building: EmpireCampusBuilding): Int =
    building.crafts.sumOf { craftAssets.value(it) } + lab.installed.filter { it.building == building }.sumOf { it.installPrice }

/** Owned gear at its present condition. Gear in a closed building cannot be used. */
internal val Save.conditionedAssets: CraftAssets get() {
    if (care.wear.isEmpty()) return craftAssets
    val performance = EmpireCampusBuilding.entries.flatMap { building -> building.crafts.map { it to care.performance(building) } }.toMap()
    return craftAssets.copy(levels = craftAssets.levels.filterKeys { performance.getValue(it) > 0 }, performance = performance.filterValues { it < 100 })
}

/** Owned gear the studio can use for its own films today. */
internal val Save.workingAssets: CraftAssets get() = conditionedAssets.available(gameDay)

/** One day of wear. Unpaid bills mean nobody looks after the buildings. */
internal fun Save.wearBuildings(): Save {
    if (!marketEconomy) return this
    val yearly = if (accounts.arrears > 0) CarePlan.NONE.yearlyWear else care.plan.yearlyWear
    val daily = yearly * 1000 / 365
    val worn = EmpireCampusBuilding.entries.filter { buildingValue(it) > 0 }
        .associateWith { ((care.wear[it] ?: 0) + daily).coerceAtMost(WORN_OUT) }
    return if (worn == care.wear) this else copy(care = care.copy(wear = worn))
}

/** New gear makes the building it goes into younger on average. */
internal fun Save.blendWear(building: EmpireCampusBuilding, before: Int): Save {
    val wear = care.wear[building] ?: return this
    val after = buildingValue(building)
    if (after <= 0) return copy(care = care.copy(wear = care.wear - building))
    return if (after <= before) this else copy(care = care.copy(wear = care.wear + (building to (wear.toLong() * before / after).toInt())))
}

internal fun Save.repairCost(building: EmpireCampusBuilding): Int {
    val missing = 100 - care.condition(building)
    if (missing <= 0 || buildingValue(building) <= 0) return 0
    return marketCost((buildingValue(building).toLong() * missing * FULL_REPAIR_PERCENT / 10_000.0).roundToInt(), gameDay).coerceAtLeast(1)
}

internal fun Save.repair(buildings: Collection<EmpireCampusBuilding>): Save? {
    val worn = buildings.filter { repairCost(it) > 0 }
    val cost = worn.sumOf { repairCost(it).toLong() }
    if (worn.isEmpty() || labCash() < cost) return null
    return copy(care = care.copy(wear = care.wear - worn.toSet()), career = career.copy(cash = career.cash - cost.toInt()),
        accounts = accounts.record(-cost))
}

internal fun Save.yearlyUpkeep(plan: CarePlan = care.plan): Int = marketCost(craftAssets.upkeep * plan.upkeepPercent / 100, gameDay)

/** Selling worn gear brings in less. */
internal fun Save.craftResaleValue(role: FilmCraft, kind: CraftAssetKind): Int {
    val full = marketCost(craftAssets.resale(role, kind), gameDay)
    return (full.toLong() * care.condition(role.campusBuilding) / 100).toInt()
}
