package com.khemanthkota.tollywoodtycoon.empire

internal enum class TheaterAcquisition(val upfront: Int, val monthly: Int, val buildDays: Int) {
    PURCHASE(250, 8, 0), LEASE(40, 18, 0), BUILD(180, 8, 120)
}
internal data class StudioTheater(val id: String, val acquisition: TheaterAcquisition, val openingDay: Int) {
    fun operating(day: Int) = day >= openingDay
    // Exhibitor share only; producer receipts are accounted for separately.
    fun dailyMargin(day: Int, occupancy: Int, ownFilm: Boolean): Int {
        require(occupancy in 0..100)
        if (!operating(day)) return 0
        val gross = occupancy * 12 / 100
        return gross * 55 / 100 + occupancy * 2 / 100 - 2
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

