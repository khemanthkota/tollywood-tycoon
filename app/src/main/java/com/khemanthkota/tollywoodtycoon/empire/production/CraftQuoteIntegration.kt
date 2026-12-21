package com.khemanthkota.tollywoodtycoon.empire

internal fun CraftQuoteMarket.Companion.forProduction(day: Int, production: Production): CraftQuoteMarket {
    val plan = production.plan
    val plannedDays = CraftStage.entries.sumOf {
        production.duration(it.ordinal)
    } + production.eventLedger.delayDays
    val blendedGenres = (plan.hybrid?.genres?.size ?: 1) - 1
    val storyScope = (production.originalBrief?.scope ?: production.script?.scope)?.quoteWeight
        ?: if (plan.genre == Genre.ACTION || plan.genre == Genre.THRILLER) 1 else 0
    return CraftQuoteMarket(day, plan.hybrid?.scale ?: ProductionScale.INDEPENDENT, plannedDays, blendedGenres + storyScope,
        itemized = plan.itemizedBudget, compactBudget = plan.originalBudget.takeIf { plan.itemizedBudget })
}
