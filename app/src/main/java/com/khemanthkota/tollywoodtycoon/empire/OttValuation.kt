package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.roundToInt

internal data class OttQuoteBasis(val guarantee: Int, val valuation: Int, val currentValuation: Int = valuation) {
    init { require(guarantee >= 0 && valuation > 0 && currentValuation > 0) }
}

internal object OttValuation {
    fun openOffers(save: Save): List<RightsNegotiation> {
        val movie = save.pending ?: return emptyList()
        val seed = movie.seed xor (save.gameDay / 14)
        return StreamingMarket.offers(movie.plan, save.career.credibility, seed).map { offer ->
            val valuation = value(save, movie, offer.buyer)
            val guarantee = (offer.guaranteedLakh.toLong() * valuation / 150).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
            RightsNegotiation(
                offer.copy(guaranteedLakh = save.marketCost(guarantee, save.gameDay),
                    bonusLakh = save.marketCost(offer.bonusLakh, save.gameDay)),
                expiresDay = Math.addExact(save.gameDay, 14),
                basis = OttQuoteBasis(save.marketCost(guarantee, save.gameDay), valuation),
            )
        }
    }

    fun reprice(save: Save): Save {
        val movie = save.pending ?: return save
        if (save.ottDeal != null) return save
        return save.copy(ottOffers = save.ottOffers.map { deal ->
            val basis = deal.basis
            if (basis == null || !deal.isOpenOn(save.gameDay)) deal
            else {
                val valuation = value(save, movie, deal.offer.buyer)
                val guarantee = (basis.guarantee.toLong() * valuation / basis.valuation).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
                deal.copy(
                    offer = deal.offer.copy(guaranteedLakh = guarantee),
                    basis = basis.copy(currentValuation = valuation),
                )
            }
        })
    }

    private fun value(save: Save, movie: Production, buyer: String): Int {
        val plan = movie.plan
        val crafts = EmpireProductionCrafts.assess(save.crafts, movie.craftFees)
        val storyLead = movie.script?.suitability(plan.cast)?.qualityDelta ?: 0
        val qualitySignal = ((plan.cast.skill + plan.director.skill) / 2 + (crafts.quality - 70) / 2 +
            movie.eventLedger.balancedQualityDelta + storyLead + (save.response?.quality ?: 0)).coerceIn(0, 100)
        val stageMaturity = listOf(-10, -3, 5, 12)[save.stage.coerceIn(0, 3)]
        val forecastDay = maxOf(save.gameDay, save.releaseDay ?: save.stageReadyDay)
        val demand = ((AudienceTrends.multiplier(plan.genre, forecastDay) - 1.0) * 100).roundToInt()
        val platformDemand = when (buyer) {
            "CinemaPlus" -> if (plan.genre == Genre.COMEDY || plan.genre == Genre.ROMANCE) 12 else 0
            "PremierePlay" -> if (plan.genre == Genre.THRILLER || plan.genre == Genre.DRAMA) 12 else 0
            else -> if (plan.genre == Genre.ACTION || plan.genre == Genre.THRILLER) 12 else 0
        }
        val prestige = save.career.credibility / 4 + save.career.audience / 5
        val trackRecord = (save.career.genreHits[plan.genre] ?: 0).coerceIn(0, 10)
        return (40 + qualitySignal + stageMaturity + plan.castAppeal / 5 + prestige + trackRecord + demand +
            platformDemand + save.relationships.platformPremium(buyer)).coerceIn(55, 225)
    }
}
