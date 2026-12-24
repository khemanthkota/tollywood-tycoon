package com.khemanthkota.tollywoodtycoon.empire

/** Circuit attributes at most one local venue per day across all player releases.
 * A studio's own film can lift that venue above its ordinary takings, up to a full house. Other theaters keep
 * their existing programs, and monthly bills are charged separately.
 */
internal fun Save.theaterMargin(films: List<FilmResult>, day: Int, occupancy: Int): Int {
    val open = theaters.filter { it.operating(day) }.sortedByDescending { it.fullHouseTakings(day) }
    if (open.isEmpty()) return 0
    val ownFilms = films.mapNotNull { film ->
        val ledger = film.exhibition?.ledger ?: return@mapNotNull null
        val i = day - film.actualReleaseDay - 1
        if (i in ledger.hire.indices && ledger.hire[i] > 0) ledger.hire[i] / 100 else null
    }.sortedDescending()
    val takings = open.withIndex().sumOf { (index, theater) ->
        val ordinary = theater.dailyTakings(day, occupancy).toLong()
        ownFilms.getOrNull(index)?.coerceIn(ordinary, maxOf(ordinary, theater.fullHouseTakings(day).toLong())) ?: ordinary
    }
    val indexed = marketCost(takings.coerceIn(Int.MIN_VALUE / 100L, Int.MAX_VALUE / 100L).toInt(), day)
    return wholeUnits(indexed, day)
}

/** Small daily amounts are paid in whole units without losing the remainder over a year. */
internal fun wholeUnits(thousandths: Int, day: Int): Int = Math.floorDiv(thousandths + day * 618 % 1000, 1000)

internal fun Save.theaterCount(city: TheaterCity): Int = theaters.count { it.city == city }

/** Null when the city is full, a film is in production, or the studio cannot spare the price. */
internal fun Save.openTheater(id: String, city: TheaterCity, mode: TheaterAcquisition, spendableCash: Long): Save? {
    val price = marketCost(city.upfront(mode), gameDay)
    if (pending != null || slots.movies.isNotEmpty() || theaterCount(city) >= city.limit || spendableCash < price) return null
    return copy(theaters = theaters + StudioTheater(id, mode, gameDay + mode.buildDays, city), career = career.copy(cash = career.cash - price))
}
