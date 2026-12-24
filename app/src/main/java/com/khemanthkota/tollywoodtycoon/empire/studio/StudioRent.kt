package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** Yearly bonus from everything owned, as a percent of what it cost. Renting gear out is separate and pays more. */
internal const val RENT_PERCENT = 10

/** Bonus rent waiting to be collected, in thousandths of 1K CC. It grows with the game clock only and has no limit. */
internal data class StudioRent(val buildings: Map<EmpireCampusBuilding, Long> = emptyMap()) {
    fun ready(building: EmpireCampusBuilding): Long = (buildings[building] ?: 0L) / 1000
    val total: Long get() = EmpireCampusBuilding.entries.sumOf(::ready)

    fun encode(): JSONObject = JSONObject()
        .put("buildings", JSONObject().apply { buildings.forEach { (building, amount) -> put(building.name, amount) } })

    companion object {
        fun decode(json: JSONObject?): StudioRent {
            if (json == null) return StudioRent()
            val amounts = json.optJSONObject("buildings")
            val waiting = EmpireCampusBuilding.entries.filter { amounts?.has(it.name) == true }
                .associateWith { amounts!!.getLong(it.name).coerceAtLeast(0) }
            // An earlier test build kept technology rental fees apart. Hand them over with the rest.
            val fees = json.optInt("bookings").coerceAtLeast(0) * 1000L
            val first = EmpireCampusBuilding.entries.first()
            return StudioRent(if (fees == 0L) waiting else waiting + (first to (waiting[first] ?: 0L) + fees))
        }
    }
}

/** One day's bonus for a building in thousandths of 1K CC. Gear keeps earning it while rented out or used on a film. */
internal fun Save.dailyRent(building: EmpireCampusBuilding): Long {
    val value = building.crafts.sumOf { craftAssets.value(it) } + lab.installed.filter { it.building == building }.sumOf { it.installPrice }
    return marketCost(value, gameDay).toLong() * RENT_PERCENT * 10 / 365
}

internal fun Save.accrueRent(days: Int): Save {
    if (days <= 0) return this
    val grown = rent.buildings + EmpireCampusBuilding.entries.map { it to dailyRent(it) * days }.filter { it.second > 0 }
        .associate { (building, amount) -> building to (rent.buildings[building] ?: 0L) + amount }
    return copy(rent = StudioRent(grown))
}

/** Takes the rent from every building at once. Null when there is nothing to collect. */
internal fun Save.collectRent(): Save? {
    val amount = rent.total
    if (amount <= 0 || career.cash.toLong() + amount > Int.MAX_VALUE) return null
    return copy(
        rent = rent.copy(buildings = rent.buildings.mapValues { it.value % 1000 }.filterValues { it > 0 }),
        career = career.copy(cash = career.cash + amount.toInt()),
        accounts = accounts.record(amount),
    )
}
