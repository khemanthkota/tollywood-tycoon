package com.khemanthkota.tollywoodtycoon.empire

enum class TheaterAcquisition(val upfront: Int, val monthly: Int, val buildDays: Int) {
    PURCHASE(250, 8, 0), LEASE(40, 18, 0), BUILD(180, 8, 120)
}
data class StudioTheater(val id: String, val acquisition: TheaterAcquisition, val openingDay: Int) {
    fun operating(day: Int) = day >= openingDay
    // Exhibitor share only; producer receipts are accounted for separately.
    fun dailyMargin(day: Int, occupancy: Int, ownFilm: Boolean): Int {
        require(occupancy in 0..100)
        if (!operating(day)) return 0
        val gross = occupancy * 12 / 100
        return gross * 55 / 100 + occupancy * 2 / 100 - 2
    }
}
