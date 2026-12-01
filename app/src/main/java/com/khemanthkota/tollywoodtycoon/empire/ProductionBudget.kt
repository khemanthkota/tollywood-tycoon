package com.khemanthkota.tollywoodtycoon.empire

internal val contractedTalentCrafts = setOf(FilmCraft.ACTING, FilmCraft.DIRECTION)

internal fun releaseCrewCost(crafts: Map<FilmCraft, CraftInvestment>, fees: Map<FilmCraft, Int>): Int =
    crafts.entries.sumOf { (role, source) ->
        if (role.stage == CraftStage.RELEASE) fees[role] ?: source.cost else 0
    }

internal fun Production.craftQuality(crafts: Map<FilmCraft, CraftInvestment>, assessment: CraftAssessment): Int {
    if (!plan.itemizedBudget) return assessment.quality
    val market = CraftQuoteMarket.forProduction(0, this)
    val needs = productionCraftNeeds(this)
    val signals = market.copy(genreNeeds = needs)
    val roles = FilmCraft.entries.filter {
        crafts[it] != CraftInvestment.EXEMPT && (!it.requiresAssignment || it in crafts)
    }
    return roles.sumOf { role -> role.weight * signals.quoteQuality(role, crafts[role] ?: CraftInvestment.STANDARD) } /
        roles.sumOf { it.weight }.coerceAtLeast(1)
}
