package com.khemanthkota.tollywoodtycoon.empire

/** Circuit attributes at most one local venue per day across all player releases.
 * Replace just that venue's ordinary margin. Other theaters keep their existing programs.
 */
internal fun Save.theaterMargin(films: List<FilmResult>, day: Int, occupancy: Int, ownFilm: Boolean): Int {
    val open = theaters.filter { it.operating(day) }
    if (open.isEmpty()) return 0
    val booked = films.mapNotNull { film ->
        val ledger = film.exhibition?.ledger ?: return@mapNotNull null
        val i = day - film.actualReleaseDay - 1
        if (i !in ledger.hire.indices || ledger.hire[i] == 0L) return@mapNotNull null
        val previous = ledger.hire.take(i).sum()
        ((previous + ledger.hire[i])/100000 - previous/100000).toInt()
    }
    val slots = booked.take(open.size)
    val normal = open.drop(slots.size).sumOf { it.dailyMargin(day,occupancy,ownFilm) }
    // hire is already net of the other participants' shares. Keep the existing daily running cost.
    return marketCost(normal,day) + slots.sum() - marketCost(2 * slots.size,day)
}
