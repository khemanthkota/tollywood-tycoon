package com.khemanthkota.tollywoodtycoon.empire

internal data class ProductionReserves(
    val payroll: Int,
    val loans: Long,
    val parkedFilms: Long,
    val cash: Int,
    val operating: Long,
) {
    val requiredAfterSettlement: Long get() = payroll.toLong() + loans + parkedFilms + operating
}

internal fun Save.activeCommitment(): Long =
    pending?.commitment("active", crafts, response)?.total ?: 0L

internal fun Save.parkedCommitments(): Long = slots.movies.sumOf { it.commitment().total }

internal fun Save.productionFundingGap(): Long =
    premiereFundingGap(career.cash, activeCommitment(), parkedCommitments())

internal fun Save.bridgeLoan(id: String, additionalCost: Long = 0): FinanceLedger? {
    val commitments = activeCommitment() + parkedCommitments()
    val receivables = streamingPayments.sumOf { it.amount.toLong() } +
        (ottDeal?.guaranteedLakh ?: 0) + slots.movies.sumOf { it.ottDeal?.guaranteedLakh?.toLong() ?: 0L }
    return FinanceLedger(career.cash, loans, overdue).productionBridge(
        id, premiereFundingGap(career.cash, commitments + additionalCost, 0), commitments,
        receivables, accounts.arrears, career.credibility, career.difficulty
    )
}

internal fun Save.projectedCashAtPremiere(day: Int, filmCommitment: Long): Long {
    var cash = career.cash.toLong() - filmCommitment - parkedCommitments()
    cash += streamingPayments.filter { it.dueDay <= day }.sumOf { it.amount.toLong() }
    var debt = FinanceLedger(Int.MAX_VALUE, loans, overdue)
    var business = accounts
    val salaries = managers.sumOf { it.salary } + craftStaff.salaries
    for (date in gameDay + 1..day) {
        if (!BusinessCalendar.monthBoundary(date)) continue
        val close = BusinessCalendar.closeDay(date, Int.MAX_VALUE, business, salaries,
            operatingExpense = monthlyOperatingCosts(date).total + monthlyTheaterBills(date))
        val payment = debt.copy(cash = Int.MAX_VALUE).month()
        cash -= (Int.MAX_VALUE.toLong() - close.cash) + (Int.MAX_VALUE.toLong() - payment.cash)
        business = close.accounts
        debt = payment
    }
    return cash
}

internal fun Save.productionReserves(): ProductionReserves {
    val payroll = BusinessCalendar.employeeCost(managers.sumOf { it.salary } + craftStaff.salaries, false)
    val loan = (career.cash.toLong() - FinanceLedger(career.cash, loans, overdue).month().cash).coerceAtLeast(0)
    val parked = parkedCommitments()
    val nextMonth = (gameDay + 1..gameDay + 32).first(BusinessCalendar::monthBoundary)
    val operating = monthlyOperatingCosts(nextMonth).total + monthlyTheaterBills(nextMonth)
    return ProductionReserves(payroll, loan, parked,
        (career.cash.toLong() - loan - parked - operating).coerceIn(0, Int.MAX_VALUE.toLong()).toInt(), operating)
}

internal fun Save.greenlight(plan: FilmPlan, script: StoryScript?, premise: String?, endDay: Int, sourcing: CraftSourcingPlan? = null): Save? {
    if (pending != null || plan.title.isBlank() || plan.leadActor == null || plan.leadActress == null) return null
    if (script != null) {
        if (script !in storyLibrary.owned || script.genre != plan.genre || premise != null ||
            activeAdaptation(script) != null) return null
    } else if (premise.isNullOrBlank() || premise.length > 240) return null
    val generation = generationalRoster()
    if (plan.leads.any { it !in generation.performers } ||
        plan.supportingCast.any { !generation.canCastSupporting(it.role, it.talent) } ||
        plan.castMembers.any { !talentRoster.isAvailable(it, career.completed) || slots.bookedProduction(it) != null } ||
        plan.director !in generation.directors || plan.director.requiredFilms > career.completed ||
        slots.bookedProduction(plan.director) != null) return null
    val reserves = productionReserves()
    val crisis = Response.entries.minOf { it.cost }
    if (plan.budget < plan.minimumCost || productionFundsAvailable(reserves.cash, plan.chargeableBase, reserves.payroll, contingency = crisis) < 0) {
        return null
    }
    val hires = plan.hybrid?.genres?.flatMap { it.needs }?.associateWith { 1 }.orEmpty()
    val movie = EmpireEngine.start(career, plan, AssetEconomy(owned, mapOf("player" to career.cash)),
        startDay = gameDay, endDay = endDay, hiredCapabilities = hires, script = script, originalPremise = premise)
    val approved = if (requiresOwnedCrew) {
        val market = resourceMarket(movie)
        val budget = productionFundsAvailable(reserves.cash, plan.chargeableBase, reserves.payroll, contingency = crisis)
        val choices = sourcing?.assignments ?: return null
        var verified = CraftSourcingPlan(emptyMap())
        for (role in FilmCraft.entries) {
            val source = choices[role]?.takeIf { it in CraftInvestment.sourceOptions || it == CraftInvestment.EXEMPT || it == CraftInvestment.CONTRACTED_TALENT } ?: return null
            verified = verified.assign(CraftStage.PRE_PRODUCTION, listOf(role), source, budget, market) ?: return null
        }
        if (verified != sourcing) return null
        verified
    } else CraftSourcingPlan(emptyMap())
    return copy(pending = movie.copy(craftFees = approved.fees, craftSuppliers = approved.suppliers),
        stage = 0, response = null, crafts = approved.assignments, releaseDay = null,
        stageReadyDay = gameDay + ProductionEventSchedule.plannedStageDuration(0, plan.creativeControl),
        ottDeal = null, ottOffers = emptyList()).reserveStageCrew()
}

internal fun GenerationalRoster.canCastSupporting(role: SupportingRole, talent: Talent): Boolean =
    talent in performers || (role != SupportingRole.CO_LEAD && talent in specialAppearances)
