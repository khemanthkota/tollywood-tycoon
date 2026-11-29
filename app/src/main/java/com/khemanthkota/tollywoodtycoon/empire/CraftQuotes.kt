package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random

internal data class CraftQuoteMarket(val day: Int, val scale: ProductionScale) {
    fun fee(role: FilmCraft, source: CraftInvestment): Int {
        if (source != CraftInvestment.FREELANCE && source != CraftInvestment.OUTSOURCED) return source.cost
        val weeklyPressure = Random((day / 7) xor (role.ordinal * 0x3511)).nextInt(-2, 3)
        val scalePremium = scale.ordinal * if (source == CraftInvestment.OUTSOURCED) 3 else 1
        return (source.cost + (role.weight - 4) / 2 + weeklyPressure + scalePremium).coerceAtLeast(2)
    }
}

internal data class CraftSourcingPlan(
    val assignments: Map<FilmCraft, CraftInvestment>,
    val fees: Map<FilmCraft, Int> = emptyMap(),
) {
    val cost: Int get() = EmpireProductionCrafts.assess(assignments, fees).extraCost

    fun fee(role: FilmCraft, source: CraftInvestment, market: CraftQuoteMarket): Int =
        if (assignments[role] == source) fees[role] ?: source.cost else market.fee(role, source)

    fun assign(
        stage: CraftStage,
        roles: List<FilmCraft>,
        source: CraftInvestment?,
        budget: Long,
        market: CraftQuoteMarket,
    ): CraftSourcingPlan? {
        val updated = EmpireProductionCrafts.source(assignments, stage, roles, source, Long.MAX_VALUE) ?: return null
        if (source == null) return copy(assignments = updated, fees = fees - roles.toSet())
        val revisedFees = fees + roles.associateWith { fee(it, source, market) }
        return CraftSourcingPlan(updated, revisedFees).takeIf { it.cost <= budget }
    }

    fun autoPlan(stage: CraftStage, budget: Long, filmBudget: Int, market: CraftQuoteMarket): CraftSourcingPlan {
        val cap = minOf(budget, maxOf(cost.toLong(), filmBudget.toLong() / 6))
        if (cost > cap) return this
        val roles = FilmCraft.entries.filter { it.stage.ordinal >= stage.ordinal && it !in assignments }
            .sortedByDescending { it.weight }
        var plan = this
        for (role in roles) {
            plan = plan.assign(stage, listOf(role), CraftInvestment.IN_HOUSE, cap, market) ?: plan
        }
        for (role in roles.filter { it !in plan.assignments }) {
            val vendor = if (role.weight >= 7) plan.assign(stage, listOf(role), CraftInvestment.OUTSOURCED, cap, market) else null
            plan = vendor ?: plan.assign(stage, listOf(role), CraftInvestment.FREELANCE, cap, market) ?: plan
        }
        return plan
    }
}
