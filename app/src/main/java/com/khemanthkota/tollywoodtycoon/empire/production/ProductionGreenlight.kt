package com.khemanthkota.tollywoodtycoon.empire

internal data class ProductionReserves(
    val payroll: Int,
    val loans: Long,
    val parkedFilms: Long,
    val cash: Int,
    val operating: Long,
)

internal fun Save.activeCommitment(): Long =
    pending?.commitment("active", crafts, response)?.total ?: 0L

internal fun Save.parkedCommitments(): Long = slots.movies.sumOf { it.commitment().total }

internal fun Save.productionFundingGap(): Long =
    premiereFundingGap(career.cash, activeCommitment(), parkedCommitments())

internal fun Save.bridgeLoan(id: String, additionalCost: Long = 0): FinanceLedger? {
    val commitments = activeCommitment() + parkedCommitments()
    val receivables = streamingPayments.sumOf { it.amount.toLong() } +
        (ottDeal?.guaranteedLakh ?: 0) + slots.movies.sumOf { it.ottDeal?.guaranteedLakh?.toLong() ?: 0L }
    val mortgages = owned.filter { it.owner == "player" }.sumOf { it.debt.toLong() }
    return FinanceLedger(career.cash, loans, overdue).productionBridge(
        id, premiereFundingGap(career.cash, commitments + additionalCost, 0), commitments,
        receivables, accounts.arrears + mortgages, career.credibility, career.difficulty
    )
}

internal fun Save.projectedCashAtPremiere(day: Int, filmCommitment: Long): Long {
    var cash = career.cash.toLong() - filmCommitment - parkedCommitments() - accounts.arrears
    cash += streamingPayments.filter { it.dueDay <= day }.sumOf { it.amount.toLong() }
    var debt = FinanceLedger(Int.MAX_VALUE, loans, overdue)
    var business = accounts.copy(arrears = 0)
    val salaries = managers.sumOf { it.salary } + craftStaff.salaries
    for (date in gameDay + 1..day) {
        if (!BusinessCalendar.monthBoundary(date)) continue
        val charges = BusinessCalendar.charges(date, business, marketCost(salaries,date),
            monthlyOperatingCosts(date).total + monthlyTheaterBills(date))
        cash -= charges.total + debt.nextPaymentDue()
        business = business.copy(taxableProfit = if (date % 365 == 0) 0 else charges.taxableResult)
        debt = debt.copy(cash = Int.MAX_VALUE).month()
    }
    return cash
}

internal fun Save.upcomingBusinessCharges(day: Int): BusinessCharges =
    BusinessCalendar.charges(day, accounts, marketCost(managers.sumOf { it.salary } + craftStaff.salaries,day),
        monthlyOperatingCosts(day).total + monthlyTheaterBills(day))

internal fun Save.productionReserves(): ProductionReserves {
    val loan = FinanceLedger(career.cash, loans, overdue).nextPaymentDue()
    val parked = parkedCommitments()
    val nextMonth = (gameDay + 1..gameDay + 32).first(BusinessCalendar::monthBoundary)
    val charges = upcomingBusinessCharges(nextMonth)
    val operating = charges.total - charges.payroll
    return ProductionReserves(charges.payroll, loan, parked,
        (career.cash.toLong() - loan - parked - operating).coerceIn(0, Int.MAX_VALUE.toLong()).toInt(), operating)
}

internal fun Save.rentalBlockedUntil(): Int? {
    val technology = owned.filter { it.owner == "player" && it.renter != null && it.bookedUntil > gameDay }.map { it.bookedUntil }
    // Itemized crew planning already excludes rented craft roles via resourceMarket.
    val craft = if (requiresOwnedCrew) emptyList() else craftAssets.rentals.values.flatMap { it.values }.filter { it.untilDay > gameDay && !it.spareTime }.map { it.untilDay }
    return (technology + craft).maxOrNull()
}

/** Percent off a new film's core running costs from workspaces that are not rented out. */
internal val Save.studioSaving: Int get() = craftAssets.available(gameDay).operationsSaving

internal fun Save.greenlight(plan: FilmPlan, script: StoryScript?, premise: String?, endDay: Int, sourcing: CraftSourcingPlan? = null, originalBrief: OriginalStoryBrief? = null): Save? {
    if (plan.studioSaving > studioSaving || plan.studioRebate > studioRebate) return null
    if (rentalBlockedUntil() != null || pending != null || plan.title.isBlank() || plan.leadActor == null || plan.leadActress == null) return null
    if (script != null) {
        if (script !in storyLibrary.owned || script.genre != plan.genre || premise != null ||
            activeAdaptation(script) != null) return null
    } else if (premise.isNullOrBlank() || premise.length > 240) return null
    if (originalBrief != null) {
        if (script != null || premise == null || originalBrief != OriginalStoryPlanner.generate(premise, plan.genre, originalBrief.scope, plan.hybrid.originalStoryFeatures())) return null
        val required = plan.copy(operationsQuote = null, ensemble = null).scoped(null, originalBrief)
        if (required.ensemble != plan.ensemble || required.operationsQuote != plan.operationsQuote) return null
    }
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
    // The career seed changes only at a release. Films made side by side need their own, or they share every surprise.
    val movie = generateSequence(career) { it.copy(seed = it.seed + LUCK_STEP) }.map { luck ->
        EmpireEngine.start(luck, plan, AssetEconomy(owned, mapOf("player" to career.cash)),
            startDay = gameDay, endDay = endDay, hiredCapabilities = hires, script = script, originalPremise = premise, originalBrief = originalBrief)
    }.first { film -> slots.movies.none { it.production.seed == film.seed } }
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
        stageReadyDay = gameDay + movie.duration(0),
        ottDeal = null, ottOffers = emptyList()).reserveStageCrew()
}

private const val LUCK_STEP = 0x61C88647

/**
 * True when the studio is idle, no money is on its way, and even the cheapest film cannot be funded.
 * Without debts nothing else changes from here, so the player needs a way to recover or close the studio.
 */
internal fun Save.cannotStartAnyFilm(): Boolean {
    collectRent()?.let { return it.cannotStartAnyFilm() }
    if (pending != null || slots.movies.isNotEmpty() || streamingPayments.isNotEmpty() ||
        history.any { it.exhibition?.complete == false }) return false
    val roster = generationalRoster()
    val cast = roster.performers.filter { talentRoster.isAvailable(it, career.completed) }
    fun cheapest(role: LeadRole) = cast.filter { it.role == role }.map { it to leadRemuneration(it).total }.minByOrNull { it.second }
    val actor = cheapest(LeadRole.ACTOR) ?: return true
    val actress = cheapest(LeadRole.ACTRESS) ?: return true
    val control = DirectorCreativeControl.SHARED
    val director = roster.directors.filter { it.requiredFilms <= career.completed }.minByOrNull(control::directorFee) ?: return true
    val premise = "A small film"
    val brief = OriginalStoryPlanner.generate(premise, Genre.DRAMA, StoryProductionScope.LEAN)
    val plan = FilmPlan(premise, Genre.DRAMA, actor.first, director, 0, creativeControl = control,
        leadPremiumLakh = actor.second - actor.first.fee, otherLead = actress.first, otherLeadPremiumLakh = actress.second - actress.first.fee,
        itemizedBudget = true, indexTerms = marketEconomy, studioSaving = studioSaving, studioRebate = studioRebate, pricing = if (marketEconomy) Prices.basis(gameDay) else 0).scoped(null, brief)
    val reserves = productionReserves()
    val funds = productionFundsAvailable(reserves.cash, plan.chargeableBase, reserves.payroll, contingency = Response.entries.minOf { it.cost })
    if (funds < 0) return true
    if (!requiresOwnedCrew) return false
    val market = resourceMarket(Production(plan, false, career.seed, originalPremise = premise, originalBrief = brief))
    val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION, funds, Int.MAX_VALUE, market)
    return FilmCraft.entries.any { it !in crew.assignments }
}

internal fun GenerationalRoster.canCastSupporting(role: SupportingRole, talent: Talent): Boolean =
    talent in performers || (role != SupportingRole.CO_LEAD && talent in specialAppearances)
