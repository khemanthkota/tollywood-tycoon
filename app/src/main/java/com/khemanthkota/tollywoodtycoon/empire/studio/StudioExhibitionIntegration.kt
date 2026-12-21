package com.khemanthkota.tollywoodtycoon.empire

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

