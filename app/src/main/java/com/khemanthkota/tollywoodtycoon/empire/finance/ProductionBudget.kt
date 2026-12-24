package com.khemanthkota.tollywoodtycoon.empire

internal fun Production.payableCraftFee(role: FilmCraft, source: CraftInvestment): Int =
    if (plan.itemizedBudget && role in contractedTalentCrafts) 0 else source.payableFee(craftFees[role])

internal fun Production.crewCost(crafts: Map<FilmCraft, CraftInvestment>): Int =
    crafts.entries.sumOf { (role, source) -> payableCraftFee(role, source) }

internal fun Production.sourcingPlan(crafts: Map<FilmCraft, CraftInvestment>): CraftSourcingPlan {
    if (!plan.itemizedBudget) return CraftSourcingPlan(crafts, craftFees, craftSuppliers)
    return CraftSourcingPlan(crafts + contractedTalentCrafts.associateWith { CraftInvestment.CONTRACTED_TALENT },
        craftFees - contractedTalentCrafts, craftSuppliers - contractedTalentCrafts)
}

internal fun releaseCrewCost(crafts: Map<FilmCraft, CraftInvestment>, fees: Map<FilmCraft, Int>): Int =
    crafts.entries.sumOf { (role, source) ->
        if (role.stage == CraftStage.RELEASE) source.payableFee(fees[role]) else 0
    }

internal fun Production.craftQuality(crafts: Map<FilmCraft, CraftInvestment>, assessment: CraftAssessment): Int {
    if (!plan.itemizedBudget) return assessment.quality
    val market = CraftQuoteMarket.forProduction(0, this)
    val needs = productionCraftNeeds(this)
    val signals = market.copy(genreNeeds = needs)
    val roles = FilmCraft.entries.filter {
        crafts[it] != CraftInvestment.EXEMPT && (!it.requiresAssignment || it in crafts)
    }
    return roles.sumOf { role -> role.weight * (supplierSkill(role) ?: signals.quoteQuality(role, crafts[role] ?: CraftInvestment.STANDARD)) } /
        roles.sumOf { it.weight }.coerceAtLeast(1)
}


internal fun Production.costInvoice(crafts: Map<FilmCraft, CraftInvestment>, response: Response?): Map<String, Int> {
    if (!plan.itemizedBudget) return emptyMap()
    return buildMap {
        put("Lead actor · ${plan.cast.displayName}", plan.primaryLeadFee)
        plan.otherLead?.let { put("Lead actress · ${it.displayName}", plan.otherLeadFee) }
        put("Director · ${plan.director.displayName}", plan.directorFee)
        plan.supportingCast.forEach { member ->
            put("${member.role.label} · ${member.talent.displayName}", member.feeLakh)
        }
        plan.ensemble?.let { put("Ensemble and background work", it.fee) }
        put("Screen test", plan.chemistryTestCost)
        put("Core production operations", plan.coreOperationsCost)
        if (plan.rebateAmount > 0) put("Saved by your advanced studio", -plan.rebateAmount)
        crafts.forEach { (role, source) ->
            val fee = payableCraftFee(role, source)
            if (fee > 0) {
                val label = role.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }
                val provider = craftSuppliers[role] ?: source.sourceLabel
                put("Crew · $label · $provider", fee)
            }
        }
        eventLedger.decisions.forEachIndexed { index, decision ->
            if (decision.cost > 0) {
                val event = EmpireEventCatalog.find(decision.eventId)
                val name = event?.title ?: decision.eventId
                put("Decision ${index + 1} · $name", decision.cost)
            }
        }
        if (event) response?.let { put("Emergency response · ${it.name.lowercase()}", plan.lock(it.cost)) }
    }
}
