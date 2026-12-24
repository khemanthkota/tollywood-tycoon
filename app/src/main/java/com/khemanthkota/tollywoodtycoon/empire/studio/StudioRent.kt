package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** Yearly rent from an owned craft or advanced equipment, as a percent of what it cost. */
internal const val RENT_PERCENT = 15
/** Uncollected rent stops growing after this many game days, so coming back to collect matters. */
internal const val RENT_DAYS_HELD = 90
/** Rent also grows while the game is closed: this many game days for each real hour away. */
internal const val RENT_DAYS_PER_HOUR_AWAY = 4
private const val HOUR_MILLIS = 3_600_000L

/**
 * Rent waiting to be collected. [buildings] is in thousandths of 1K CC. [bookings] is money already paid by studios
 * that rented cameras and other technology. [seenAt] is the real time up to which time away has been counted.
 */
internal data class StudioRent(val buildings: Map<EmpireCampusBuilding, Long> = emptyMap(), val bookings: Int = 0, val seenAt: Long = 0) {
    fun ready(building: EmpireCampusBuilding): Int = ((buildings[building] ?: 0L) / 1000).toInt()
    val total: Long get() = EmpireCampusBuilding.entries.sumOf { ready(it).toLong() } + bookings

    fun encode(): JSONObject = JSONObject().put("bookings", bookings).put("seenAt", seenAt)
        .put("buildings", JSONObject().apply { buildings.forEach { (building, amount) -> put(building.name, amount) } })

    companion object {
        fun decode(json: JSONObject?): StudioRent {
            if (json == null) return StudioRent()
            val amounts = json.optJSONObject("buildings")
            return StudioRent(EmpireCampusBuilding.entries.filter { amounts?.has(it.name) == true }
                .associateWith { amounts!!.getLong(it.name).coerceAtLeast(0) },
                json.optInt("bookings").coerceAtLeast(0), json.optLong("seenAt").coerceAtLeast(0))
        }
    }
}

/** One day's rent for a building in thousandths of 1K CC. Crafts booked by another studio already earned their fee. */
internal fun Save.dailyRent(building: EmpireCampusBuilding): Long {
    val usable = craftAssets.available(gameDay)
    val value = building.crafts.sumOf { usable.value(it) } + lab.installed.filter { it.building == building }.sumOf { it.installPrice }
    return marketCost(value, gameDay).toLong() * RENT_PERCENT * 10 / 365
}

internal fun Save.rentLimit(building: EmpireCampusBuilding): Long = dailyRent(building) * RENT_DAYS_HELD

internal fun Save.accrueRent(days: Int): Save {
    if (days <= 0) return this
    val grown = EmpireCampusBuilding.entries.mapNotNull { building ->
        val waiting = rent.buildings[building] ?: 0L
        val daily = dailyRent(building)
        // Selling a room lowers the limit, but never takes back rent that is already waiting.
        val next = maxOf(waiting, minOf(daily * RENT_DAYS_HELD, waiting + daily * days))
        if (next == 0L) null else building to next
    }.toMap()
    return if (grown == rent.buildings) this else copy(rent = rent.copy(buildings = grown))
}

/** Counts whole hours since the game was last open. A clock set backwards earns nothing. */
internal fun Save.rentWhileAway(now: Long): Save {
    val seen = rent.seenAt
    if (EmpireCampusBuilding.entries.all { dailyRent(it) == 0L }) return this
    if (seen <= 0 || now < seen) return copy(rent = rent.copy(seenAt = now))
    val hours = ((now - seen) / HOUR_MILLIS).coerceAtMost(RENT_DAYS_HELD.toLong()).toInt()
    if (hours == 0) return this
    return accrueRent(hours * RENT_DAYS_PER_HOUR_AWAY).let { it.copy(rent = it.rent.copy(seenAt = now)) }
}

/** Time spent playing is not time away. */
internal fun Save.rentSeen(now: Long): Save =
    if (rent.seenAt == 0L && rent.buildings.isEmpty()) this else copy(rent = rent.copy(seenAt = now))

/** Takes the rent from every building at once. Null when there is nothing to collect. */
internal fun Save.collectRent(): Save? {
    val amount = rent.total
    if (amount <= 0 || career.cash.toLong() + amount > Int.MAX_VALUE) return null
    return copy(
        rent = rent.copy(buildings = rent.buildings.mapValues { it.value % 1000 }.filterValues { it > 0 }, bookings = 0),
        career = career.copy(cash = career.cash + amount.toInt()),
        accounts = accounts.record(amount),
    )
}
