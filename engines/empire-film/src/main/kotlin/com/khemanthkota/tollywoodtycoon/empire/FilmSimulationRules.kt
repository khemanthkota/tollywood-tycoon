package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random
import kotlin.math.roundToInt

data class FilmReleaseCalculation(val gross: Int, val rights: Int, val revenue: Int,
                                  val demand: Double, val surprise: AudienceSurprise)

object FilmSimulationRules {
    fun underlyingQuality(leadSkill: Double, directorSkill: Int, craft: Int, qualityRoll: Int,
                          responseQuality: Int, craftQuality: Int, capabilityQuality: Int?): Int {
        val baseQuality = (leadSkill * .25 + directorSkill * .45 + craft + qualityRoll + responseQuality).roundToInt().coerceIn(0, 100)
        val adjustedQuality = (baseQuality + (craftQuality - 70) * .5).roundToInt().coerceIn(0,100)
        val underlyingQuality = capabilityQuality?.let {
            (adjustedQuality * .65 + it * .35).roundToInt().coerceIn(0,100)
        } ?: adjustedQuality
        return underlyingQuality
    }

    fun finalQuality(underlyingQuality: Int, vararg adjustments: Int): Int =
        (underlyingQuality + adjustments.sum()).coerceIn(0, 100)

    fun release(career: Career, genre: Genre, castAppeal: Int, quality: Int, productionSeed: Int,
                rng: Random, market: MarketRound, blendDemand: Double, rightsBook: RightsBook?,
                forecast: ReleaseForecast?): FilmReleaseCalculation {
        val genreDemand = when (genre) {
            Genre.ACTION -> 1.15
            Genre.COMEDY -> 1.05
            Genre.ROMANCE -> 1.0
            Genre.THRILLER -> 0.95
            Genre.DRAMA -> 0.85
        }
        val demand = rng.nextInt(65, 136) / 100.0 * genreDemand * market.multiplier(genre) * EmpireMastery.multiplier(career.genreHits[genre] ?: 0)
        val opening = (30 + castAppeal * 2 + career.audience) * demand * blendDemand
        val surprise = ReleaseSurprises.outcome(productionSeed xor 0x5A17, quality)
        val releaseFactor = forecast?.let {
            val publicScreens = (it.availableScreens - it.studioScreens).coerceIn(0, 100)
            val screenCapacity = (publicScreens.toLong() + it.studioScreens) / 100.0
            it.occupancy / (.15 + castAppeal * .006) * screenCapacity
        } ?: 1.0
        val gross = if (rightsBook?.directStreaming == true) 0 else (opening * (0.8 + 5 * (quality / 100.0) * (quality / 100.0)) * surprise.multiplier * releaseFactor).roundToInt()
        val rights = rightsBook?.totalRevenue(gross)?.let { Math.toIntExact(it) } ?: (castAppeal * 1.2 + quality * .8).roundToInt()
        val revenue = (gross * (career.difficulty.boxOfficeSharePercent / 100.0)).roundToInt() + rights
        return FilmReleaseCalculation(gross, rights, revenue, demand, surprise)
    }

    fun settleCareer(career: Career, genre: Genre, quality: Int, cost: Int, profit: Int,
                     nextSeed: Int, market: MarketRound): Career {
        val next = career.copy(cash = career.cash + profit, completed = career.completed + 1,
            credibility = (career.credibility + if (profit >= 0) 4 else -5).coerceIn(0, 100),
            audience = (career.audience + (quality - 60) / 5).coerceIn(0, 100), seed = nextSeed, rivals = EmpireMarket.settle(career.rivals, market), genreHits = if (EmpireMastery.isHit(quality, cost, profit)) career.genreHits + (genre to ((career.genreHits[genre] ?: 0) + 1)) else career.genreHits)
        return next
    }

    fun premiereCash(cash: Int, receipts: Long, cost: Int): Int =
        Math.toIntExact(cash.toLong() + receipts - cost)
}
