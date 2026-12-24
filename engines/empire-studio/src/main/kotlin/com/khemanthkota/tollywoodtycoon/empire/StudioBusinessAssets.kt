package com.khemanthkota.tollywoodtycoon.empire

enum class TheaterAcquisition(val upfront: Int, val monthly: Int, val buildDays: Int) {
    PURCHASE(250, 8, 0), LEASE(40, 18, 0), BUILD(180, 8, 120)
}
/**
 * [buildPrice] is the opening-year price in K CC of building one theater. Buying skips the wait and costs more.
 * A full house all year earns a quarter of the build price, so no theater can repay itself in under four years.
 */
enum class TheaterCity(val label: String, val buildPrice: Int, val limit: Int) {
    GUNTUR("Guntur", 240, 2),
    WARANGAL("Warangal", 260, 2),
    TIRUPATI("Tirupati", 320, 2),
    VIJAYAWADA("Vijayawada", 420, 3),
    VISAKHAPATNAM("Visakhapatnam", 520, 3),
    CHENNAI("Chennai", 850, 3),
    HYDERABAD("Hyderabad", 900, 4),
    BENGALURU("Bengaluru", 1000, 4),
    MUMBAI("Mumbai", 1200, 4);

    fun upfront(mode: TheaterAcquisition): Int = when (mode) {
        TheaterAcquisition.BUILD -> buildPrice
        TheaterAcquisition.PURCHASE -> buildPrice * 130 / 100
        TheaterAcquisition.LEASE -> buildPrice * 20 / 100
    }
    /** A lease keeps only the return on its deposit. The rest of the profit is part of the rent. */
    fun yearlyPotential(mode: TheaterAcquisition): Int =
        (if (mode == TheaterAcquisition.LEASE) upfront(mode) else buildPrice) / 4
    fun monthly(mode: TheaterAcquisition): Int {
        val running = buildPrice * 32 / 1000
        return if (mode == TheaterAcquisition.LEASE) running + (yearlyPotential(TheaterAcquisition.BUILD) - yearlyPotential(mode)) / 12 else running
    }
}

/** [city] is null for theaters from careers saved before cities existed. They keep their price and bills. */
data class StudioTheater(val id: String, val acquisition: TheaterAcquisition, val openingDay: Int, val city: TheaterCity? = null) {
    val upfront: Int get() = city?.upfront(acquisition) ?: acquisition.upfront
    val monthly: Int get() = city?.monthly(acquisition) ?: acquisition.monthly
    /** Best possible profit in a year after monthly bills, in opening-year prices. */
    val yearlyPotential: Int get() = city?.yearlyPotential(acquisition)
        ?: (if (acquisition == TheaterAcquisition.LEASE) acquisition.upfront else TheaterAcquisition.BUILD.upfront) / 4
    fun operating(day: Int) = day >= openingDay

    /** Takings before the monthly bill, in thousandths of 1K CC. Seven full seats in ten count as a full house. */
    fun dailyTakings(day: Int, occupancy: Int): Int {
        require(occupancy in 0..100)
        if (!operating(day)) return 0
        val filled = ((occupancy - 10) * 1000 / 60).coerceIn(-250, 1000)
        return ((monthly * 12L * 1000 + yearlyPotential.toLong() * filled) / 365).toInt()
    }
    fun fullHouseTakings(day: Int): Int = dailyTakings(day, 100)
}
