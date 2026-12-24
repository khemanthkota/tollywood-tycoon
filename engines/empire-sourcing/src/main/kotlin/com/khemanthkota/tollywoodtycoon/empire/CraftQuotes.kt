package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random

data class CraftQuote(val fee: Int, val supplier: String?)

data class CraftQuoteMarket(
    val day: Int,
    val scale: ProductionScale,
    val plannedDays: Int = 80,
    val storyComplexity: Int = 0,
    val parkedBookings: List<FilmCraft> = emptyList(),
    val specialists: Map<FilmCraft, CraftSpecialist> = emptyMap(),
    val stageStarts: Map<CraftStage, Int> = emptyMap(),
    val directorSkill: Int = 0,
    val genreNeeds: Set<FilmCraft> = emptySet(),
    val requiresOwnedCrew: Boolean = false,
    val craftAssets: CraftAssets = CraftAssets(),
    val exemptions: Set<FilmCraft> = emptySet(),
    val itemized: Boolean = false,
    val supplierRelationships: StudioRelationships = StudioRelationships(),
    val allowPartialSavings: Boolean = false,
    val compactBudget: Int? = null,
    val packages: StoryPackages? = null,
) {
    fun fee(role: FilmCraft, source: CraftInvestment): Int {
        if (source != CraftInvestment.FREELANCE && source != CraftInvestment.OUTSOURCED) return source.cost
        packages?.lookup(role,source)?.let { return it.fee }
        val weeklyPressure = Random((day / 7) xor (role.ordinal * 0x3511)).nextInt(-2, 3)
        val scalePremium = scale.ordinal * if (source == CraftInvestment.OUTSOURCED) 3 else 1
        val durationPremium = ((plannedDays.toLong() - 80) / 10).coerceIn(-2L, 8L).toInt()
        val complexityPremium = storyComplexity.coerceIn(0, 4) *
            if (source == CraftInvestment.OUTSOURCED) 2 else 1
        if (itemized && compactBudget != null && compactBudget < 200) {
            // Compact shared crews: each craft retains an allocated fee for transparent invoices.
            val base = if (compactBudget < 75) 1 else 2
            return base + (if (source == CraftInvestment.OUTSOURCED) 2 else 0) +
                (if (role in genreNeeds) 1 else 0) + storyComplexity.coerceIn(0, 2)
        }
        if (itemized) {
            val experiencedCrew = quoteQuality(role, source) >= 80
            val equipment = if (role in genreNeeds) 2 else 0
            val rate = if (source == CraftInvestment.FREELANCE) 4 else 11
            return (rate + (role.weight - 4) / 2 + weeklyPressure + scalePremium + durationPremium +
                complexityPremium + equipment + if (experiencedCrew) 1 else 0).coerceAtLeast(2)
        }
        return (source.cost + (role.weight - 4) / 2 + weeklyPressure + scalePremium + durationPremium +
            complexityPremium).coerceAtLeast(2)
    }

    /** Owned equipment and rooms are unavailable while rented out or in use on another film. */
    fun ownershipSaving(role: FilmCraft): Int = if (role in parkedBookings) 0 else craftAssets.crewSaving(role)

    fun quote(role: FilmCraft, source: CraftInvestment): CraftQuote? {
        val listed = listedQuote(role, source) ?: return null
        val percent = ownershipSaving(role)
        if (percent == 0 || (source != CraftInvestment.FREELANCE && source != CraftInvestment.OUTSOURCED)) return listed
        // Many fees are only 1K or 2K CC. The part that does not divide evenly falls on a few jobs each week.
        val share = Random((day / 7) xor (role.ordinal * 0x1F35)).nextInt(100)
        return listed.copy(fee = listed.fee - ((listed.fee.toLong() * percent + share) / 100).toInt().coerceAtMost(listed.fee))
    }

    private fun listedQuote(role: FilmCraft, source: CraftInvestment): CraftQuote? {
        if (source == CraftInvestment.IN_HOUSE) {
            return if (role in parkedBookings || (requiresOwnedCrew && role !in specialists)) null else CraftQuote(0, "Studio crew")
        }
        if (source != CraftInvestment.FREELANCE && source != CraftInvestment.OUTSOURCED) return CraftQuote(source.cost, null)
        if (packages != null) return packages.lookup(role,source)
        val options = suppliers.getValue(EmpireManagers.department(role))
        val rng = Random((day / 7) xor (role.ordinal * 0x26CB) xor (source.ordinal * 0x2D47))
        if (rng.nextInt(9) == 0 && (!requiresOwnedCrew || source == CraftInvestment.FREELANCE)) return null
        val names = if (source == CraftInvestment.OUTSOURCED) options.second else options.first
        val name = if (itemized && compactBudget != null && compactBudget < 200) names.first() else names[rng.nextInt(names.size)]
        val standard = fee(role, source)
        val loyalty = if (itemized) (supplierRelationships.score(name) - 50).coerceIn(0, 50) / 3 else 0
        return CraftQuote((standard.toLong() * (100 - loyalty) / 100).toInt().coerceAtLeast(if (itemized && compactBudget != null && compactBudget < 200) 1 else 2), name)
    }

    fun qualitySignal(role: FilmCraft, source: CraftInvestment): Int =
        quoteQuality(role, source) + when (source) {
            CraftInvestment.IN_HOUSE -> (specialists[role]?.qualityBonus ?: 0) + craftAssets.bonus(role)
            CraftInvestment.FREELANCE, CraftInvestment.OUTSOURCED -> if (role in parkedBookings) 0 else craftAssets.bonus(role) / 2
            else -> 0
        }

    fun quoteQuality(role: FilmCraft, source: CraftInvestment): Int {
        if (!itemized || source !in listOf(CraftInvestment.FREELANCE, CraftInvestment.OUTSOURCED)) return source.quality
        vendors[packages?.lookup(role,source)?.supplier]?.let { return it.skill }
        val startingQuality = if (source == CraftInvestment.FREELANCE) 74 else 80
        val specialty = Random(role.ordinal * 127 + source.ordinal * 71).nextInt(-8, 9)
        return startingQuality + specialty + if (role in genreNeeds) 2 else 0
    }

    fun qualityTarget(role: FilmCraft): Int =
        74 + (if (role in genreNeeds) 6 + storyComplexity.coerceAtMost(4) else 0) +
            if (directorSkill >= 78 && role.weight >= 7) 3 else 0

    fun canReserve(role: FilmCraft, assignments: Map<FilmCraft, CraftInvestment>): Boolean =
        !conflictsWithBookings(role, assignments) && (!requiresOwnedCrew || role in specialists)

    fun conflictsWithBookings(role: FilmCraft, assignments: Map<FilmCraft, CraftInvestment>): Boolean {
        if (role in parkedBookings) return true
        if (requiresOwnedCrew) return false
        val department = EmpireManagers.department(role)
        fun sameCrew(craft: FilmCraft) = craft.stage == role.stage && EmpireManagers.department(craft) == department
        val used = parkedBookings.count(::sameCrew) +
            assignments.count { (craft, source) -> source == CraftInvestment.IN_HOUSE && sameCrew(craft) }
        return used > EmpireProductionCrafts.IN_HOUSE_DEPARTMENT_CAPACITY
    }

    companion object {
        private val suppliers = mapOf(
            Department.CREATIVE to (listOf("Mitra Story Collective", "Nilaa Creative Desk") to listOf("Monsoon Script House", "Kitewing Creative")),
            Department.PRODUCTION to (listOf("Blue Banyan Crew", "Copper Crane Unit") to listOf("Palmline Production Services", "Gulmohar Stageworks")),
            Department.TECHNICAL to (listOf("Saffron Edit Bench", "Indigo Signal Crew") to listOf("Lantern Postworks", "Riverglass Technical")),
            Department.MARKETING to (listOf("Marigold Publicity Desk", "Pepper Kite Media") to listOf("Violet Reel Publicity", "Teal Gate Distribution")),
            Department.TALENT to (listOf("Jasmine Casting Desk", "Crescent Auditions") to listOf("Aster Casting House", "First Light Casting")),
            Department.FINANCE to (listOf("Indigo Ledger Desk", "Tamarind Accounts") to listOf("Copper Key Advisory", "Silver Peepal Finance")),
        )
    }
}

data class CraftSourcingPlan(
    val assignments: Map<FilmCraft, CraftInvestment>,
    val fees: Map<FilmCraft, Int> = emptyMap(),
    val suppliers: Map<FilmCraft, String> = emptyMap(),
) {
    val cost: Int get() = EmpireProductionCrafts.assess(assignments, fees).extraCost

    fun quote(role: FilmCraft, source: CraftInvestment, market: CraftQuoteMarket): CraftQuote? =
        if (assignments[role] == source) CraftQuote(source.payableFee(fees[role]), suppliers[role]?.takeIf { source.cost > 0 }) else market.quote(role, source)

    fun assign(
        stage: CraftStage,
        roles: List<FilmCraft>,
        source: CraftInvestment?,
        budget: Long,
        market: CraftQuoteMarket,
    ): CraftSourcingPlan? {
        if (market.requiresOwnedCrew && source == CraftInvestment.BASE_CREW) return null
        if (roles.any { market.itemized && it in contractedTalentCrafts && source != CraftInvestment.CONTRACTED_TALENT }) return null
        if (source == CraftInvestment.CONTRACTED_TALENT && (!market.itemized || roles.any { it !in contractedTalentCrafts })) return null
        if (source == CraftInvestment.EXEMPT && (!market.requiresOwnedCrew || roles.any { it !in market.exemptions })) return null
        val updated = EmpireProductionCrafts.source(assignments, stage, roles, source, Long.MAX_VALUE, !market.requiresOwnedCrew) ?: return null
        if (source == null) return copy(
            assignments = updated,
            fees = fees - roles.toSet(),
            suppliers = suppliers - roles.toSet(),
        )
        if (source == CraftInvestment.IN_HOUSE &&
            roles.any { assignments[it] != source && !market.canReserve(it, updated) }) return null
        val quoted = roles.associateWith { quote(it, source, market) ?: return null }
        val assignedSuppliers = quoted.mapNotNull { (role, price) -> price.supplier?.let { role to it } }.toMap()
        return CraftSourcingPlan(
            updated,
            fees + quoted.mapValues { it.value.fee },
            (suppliers - roles.toSet()) + assignedSuppliers,
        ).takeIf { revised -> revised.cost <= budget || (market.allowPartialSavings && revised.cost < cost) }
    }

    fun completeWithin(budget: Long): Boolean =
        cost <= budget && FilmCraft.entries.all { assignments[it] in CraftInvestment.sourceOptions || assignments[it] == CraftInvestment.EXEMPT || assignments[it] == CraftInvestment.CONTRACTED_TALENT }

    fun reserveInHouse(stage: CraftStage, budget: Long, market: CraftQuoteMarket): CraftSourcingPlan {
        var updated = this
        FilmCraft.entries.filter { it.stage == stage && it !in assignments }
            .sortedByDescending { it.weight }.forEach { role ->
                updated = updated.assign(stage, listOf(role), CraftInvestment.IN_HOUSE, budget, market) ?: updated
            }
        return updated
    }

    fun recommend(stage: CraftStage, role: FilmCraft, budget: Long, market: CraftQuoteMarket): CraftInvestment? {
        val options = CraftInvestment.sourceOptions.filter { assign(stage, listOf(role), it, budget, market) != null }
        val suitable = options.filter { market.qualitySignal(role, it) >= market.qualityTarget(role) }
        return suitable.minByOrNull { quote(role, it, market)?.fee ?: Int.MAX_VALUE }
            ?: options.maxByOrNull { market.qualitySignal(role, it) }
    }

    // Build a preview only. The caller must explicitly accept replacements and their exact quotes.
    fun optimize(stage: CraftStage, budget: Long, filmBudget: Int, market: CraftQuoteMarket): CraftSourcingPlan {
        val cap = if (market.requiresOwnedCrew) budget else minOf(budget, maxOf(cost.toLong(), filmBudget.toLong() / 6))
        val remaining = FilmCraft.entries.filter { it.stage.ordinal >= stage.ordinal }.sortedByDescending { it.weight }
        var plan = this
        for (role in remaining.filter { it in assignments }) {
            val cheapest = plan.optimizationOptions(stage, role, Long.MAX_VALUE, market).firstOrNull() ?: continue
            if (cheapest.cost < plan.cost) plan = cheapest
        }
        for (role in remaining) {
            val current = plan.assignments[role]
            if (current == null || (current == CraftInvestment.IN_HOUSE && !market.canReserve(role, plan.assignments))) {
                plan = plan.optimizationOptions(stage, role, cap, market).firstOrNull() ?: plan
            }
        }
        return plan
    }

    private fun optimizationOptions(
        stage: CraftStage,
        role: FilmCraft,
        budget: Long,
        market: CraftQuoteMarket,
    ): List<CraftSourcingPlan> {
        val sources = when {
            market.itemized && role in contractedTalentCrafts -> listOf(CraftInvestment.CONTRACTED_TALENT)
            market.requiresOwnedCrew && role in market.exemptions -> listOf(CraftInvestment.EXEMPT)
            else -> CraftInvestment.sourceOptions
        }
        return sources.mapNotNull { source ->
            val revised = assign(stage, listOf(role), source, budget, market) ?: return@mapNotNull null
            revised.takeIf { source != CraftInvestment.IN_HOUSE || market.canReserve(role, revised.assignments) }
        }.sortedWith(compareBy<CraftSourcingPlan> { it.cost }
            .thenBy { it.assignments[role] != assignments[role] }
            .thenByDescending { market.qualitySignal(role, it.assignments.getValue(role)) })
    }

    fun autoPlan(stage: CraftStage, budget: Long, filmBudget: Int, market: CraftQuoteMarket): CraftSourcingPlan {
        val cap = if (market.requiresOwnedCrew) budget else minOf(budget, maxOf(cost.toLong(), filmBudget.toLong() / 6))
        if (cost > cap) return this
        val roles = FilmCraft.entries.filter { it.stage.ordinal >= stage.ordinal && it !in assignments }
            .sortedByDescending { it.weight }
        var plan = this
        for (role in roles) {
            if (market.itemized && role in contractedTalentCrafts) {
                plan = plan.assign(stage, listOf(role), CraftInvestment.CONTRACTED_TALENT, cap, market) ?: plan
                continue
            }
            if (market.requiresOwnedCrew && role in market.exemptions) {
                plan = plan.assign(stage, listOf(role), CraftInvestment.EXEMPT, cap, market) ?: plan
                continue
            }
            plan = plan.assign(stage, listOf(role), CraftInvestment.IN_HOUSE, cap, market) ?: plan
        }
        for (role in roles.filter { it !in plan.assignments }) {
            if (market.requiresOwnedCrew) {
                // For a complete plan, secure the cheapest available source first.
                val cheapest = CraftInvestment.sourceOptions.sortedBy { plan.quote(role, it, market)?.fee ?: Int.MAX_VALUE }
                plan = cheapest.firstNotNullOfOrNull {
                    plan.assign(stage, listOf(role), it, cap, market)
                } ?: plan
                continue
            }
            val vendor = if (role.weight >= 7) plan.assign(stage, listOf(role), CraftInvestment.OUTSOURCED, cap, market) else null
            plan = vendor ?: plan.assign(stage, listOf(role), CraftInvestment.FREELANCE, cap, market) ?: plan
        }
        return plan
    }
}
