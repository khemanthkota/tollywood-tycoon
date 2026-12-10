package com.khemanthkota.tollywoodtycoon.empire

internal enum class TheaterAcquisition(val upfront: Int, val monthly: Int, val buildDays: Int) {
    PURCHASE(900, 2, 0), LEASE(40, 10, 0), BUILD(720, 2, 120)
}
internal enum class TheaterLocation(val label: String, val occupancyShift: Int, val fixedCostShift: Int) {
    METRO("Metro", 6, 4), CITY("City", 0, 0), TOWN("Town", -6, -5);
    companion object {
        fun of(theaterId: String): TheaterLocation = entries[(theaterId.hashCode() and 0x7FFFFFFF) % entries.size]
    }
}
internal data class StudioTheater(val id: String, val acquisition: TheaterAcquisition, val openingDay: Int) {
    fun operating(day: Int) = day >= openingDay
    val location: TheaterLocation get() = TheaterLocation.of(id)
    fun marginHundredths(day: Int, occupancy: Int): Int {
        require(occupancy in 0..100)
        val occupied = (occupancy + location.occupancyShift).coerceIn(0, 100)
        val ticketShare = occupied * 75 / 100
        val concessions = occupied * 40 / 100
        val ageYears = ((day - openingDay).coerceAtLeast(0) / 365).coerceAtMost(10)
        return ticketShare + concessions - (25 + location.fixedCostShift + ageYears)
    }
    fun dailyMargin(day: Int, occupancy: Int, ownFilm: Boolean): Int {
        require(occupancy in 0..100)
        if (!operating(day)) return 0
        val margin = marginHundredths(day, occupancy).toLong()
        return Math.toIntExact(Math.floorDiv(margin * day, 100L) - Math.floorDiv(margin * (day - 1), 100L))
    }
}
internal object StudioExhibition {
    fun availableScreens(day: Int, theaters: List<StudioTheater>, history: List<FilmResult>, directStreaming: Boolean): Int {
        if (directStreaming || theaters.isEmpty()) return 0
        val open = theaters.count { it.operating(day) }
        var booked = 0L
        for (film in history) {
            if (film.actualReleaseDay < 0 || day.toLong() - film.actualReleaseDay !in 0L until LiveDistribution.STUDIO_BOOKING_DAYS.toLong()) continue
            val distribution = film.exhibition?.distribution
            if (distribution == null) {
                // Legacy releases did not record how many studio screens they booked.
                if (film.gross > 0) return 0
            } else {
                booked += distribution.studioScreensOn(film.actualReleaseDay, day)
                if (booked >= open) return 0
            }
        }
        return open - booked.toInt()
    }
}

internal data class StudioRelationships(val scores: Map<String, Int> = emptyMap()) {
    fun score(person: String) = scores[person] ?: 50
    fun change(person: String, delta: Int): StudioRelationships {
        require(person.isNotBlank())
        return copy(scores = scores + (person to (score(person).toLong()+delta).coerceIn(0,100).toInt()))
    }
    fun gift(person: String, cost: Int): StudioRelationships {
        require(cost in 1..100)
        return change(person, (cost / 5 + 1).coerceAtMost(15))
    }
    fun platformPremium(buyer: String): Int = (score(buyer)-50)/5
}
