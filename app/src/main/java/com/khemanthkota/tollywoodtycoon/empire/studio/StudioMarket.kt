package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** The cheapest building prices get, as a percent of normal. Theater rules are measured against this. */
internal const val SLOWEST_BUILDING_MARKET = 85

/**
 * Building prices as a percent of normal, on top of inflation. They swing between 85 in a slow year and 115 in a boom,
 * over a cycle of four to six years that differs per career. A new career starts at normal.
 */
internal fun Save.buildingMarket(day: Int = gameDay): Int {
    if (!marketEconomy) return 100
    val random = kotlin.random.Random(career.seed xor 0x5EED)
    val cycle = random.nextInt(4 * 365, 6 * 365)
    val direction = if (random.nextBoolean()) 1 else -1
    return 100 + (direction * 15 * sin(2 * PI * day / cycle)).roundToInt()
}

/** What a room or piece of equipment listed at [amount] costs to buy today. */
internal fun Save.buildingPrice(amount: Int): Int = marketCost((amount.toLong() * buildingMarket() / 100.0).roundToInt(), gameDay)

/** Listed theater prices are for a slow year, so even then a theater costs at least four times its yearly earnings. */
internal fun Save.theaterPrice(city: TheaterCity, mode: TheaterAcquisition): Int {
    val listed = city.upfront(mode)
    return if (!marketEconomy) listed else marketCost((listed.toLong() * buildingMarket() / SLOWEST_BUILDING_MARKET.toDouble()).roundToInt(), gameDay)
}

internal fun Save.buildingMarketNews(): String {
    val now = buildingMarket()
    val later = buildingMarket(gameDay + 90)
    val level = when {
        now <= 93 -> "Slow year: building prices are ${100 - now}% below normal"
        now >= 107 -> "Boom year: building prices are ${now - 100}% above normal"
        else -> "Building prices are near normal"
    }
    return level + when { later > now -> " and rising."; later < now -> " and falling."; else -> "." }
}

/** Crafts whose rooms and equipment a film of this genre needs most. */
private val Genre.rentalCrafts: Set<FilmCraft> get() = when (this) {
    Genre.ACTION -> setOf(FilmCraft.STUNTS, FilmCraft.CAMERA_OPERATIONS, FilmCraft.PRACTICAL_EFFECTS, FilmCraft.VISUAL_EFFECTS,
        FilmCraft.TRANSPORTATION, FilmCraft.SET_CONSTRUCTION)
    Genre.COMEDY -> setOf(FilmCraft.ACTING, FilmCraft.PROPS, FilmCraft.COSTUME, FilmCraft.DUBBING, FilmCraft.PUBLICITY)
    Genre.ROMANCE -> setOf(FilmCraft.MUSIC, FilmCraft.SINGING, FilmCraft.CHOREOGRAPHY, FilmCraft.COSTUME, FilmCraft.MAKEUP, FilmCraft.HAIR_STYLING)
    Genre.THRILLER -> setOf(FilmCraft.LIGHTING, FilmCraft.SOUND_DESIGN, FilmCraft.EDITING, FilmCraft.COLOR_GRADING, FilmCraft.PRODUCTION_SOUND)
    Genre.DRAMA -> setOf(FilmCraft.WRITING, FilmCraft.DIRECTION, FilmCraft.CINEMATOGRAPHY, FilmCraft.ART_DIRECTION, FilmCraft.CASTING, FilmCraft.LOCATION)
}

/** Films opening two to ten weeks from now are being made today. Kept for the current week, because screens ask often. */
private object SeasonDemand {
    private const val USUAL = 24 * 56 / 365.0
    @Volatile private var last: Pair<Int, Int> = -1 to 0
    fun percent(day: Int): Int {
        val week = day.coerceAtLeast(0) / 7
        last.let { if (it.first == week) return it.second }
        val start = week * 7
        val films = listOf(start / 365, (start + 70) / 365).distinct()
            .sumOf { year -> ReleaseSeasonPlanner.year(year, "Telugu", 0).releases.count { it.day - start in 14 until 70 } }
        return ((films - USUAL) * 6).roundToInt().coerceIn(-20, 20).also { last = week to it }
    }
}

internal fun Save.rivalsNeeding(role: FilmCraft): Int = career.rivals.count { role in it.preferredGenre.rentalCrafts }

/** Rental demand for a craft as a percent of normal: the season, what rivals are filming, and a little weekly luck. */
internal fun Save.rentalDemand(role: FilmCraft): Int {
    val luck = kotlin.random.Random(career.seed xor (gameDay / 7) xor role.ordinal * 31).nextInt(-10, 11)
    if (!marketEconomy) return 100 + luck
    val genres = Genre.entries.count { role in it.rentalCrafts }
    val usual = genres.toDouble() / Genre.entries.size
    val share = if (career.rivals.isEmpty()) usual else rivalsNeeding(role).toDouble() / career.rivals.size
    return (100 + SeasonDemand.percent(gameDay) + ((share - usual) * 50).roundToInt() + luck).coerceIn(60, 140)
}

internal fun Save.rentalDemandNews(role: FilmCraft): String {
    val demand = rentalDemand(role)
    val level = when { demand >= 112 -> "High"; demand <= 88 -> "Low"; else -> "Normal" }
    val rivals = rivalsNeeding(role)
    return "Rental demand: $level" + if (marketEconomy && rivals > 0) " · $rivals ${if (rivals == 1) "rival makes" else "rivals make"} films that need this" else ""
}
