package com.khemanthkota.tollywoodtycoon.empire

internal data class ProductionReserves(val payroll: Int, val loans: Long, val parkedFilms: Long, val cash: Int)

internal fun Save.productionReserves(): ProductionReserves {
    val payroll = BusinessCalendar.employeeCost(managers.sumOf { it.salary } + craftStaff.salaries, false)
    val loan = (career.cash.toLong() - FinanceLedger(career.cash, loans, overdue).month().cash).coerceAtLeast(0)
    val parked = slots.movies.sumOf { it.commitment().total + payroll.toLong() + loan }
    return ProductionReserves(payroll, loan, parked, (career.cash.toLong() - loan - parked - nextStudioOperatingCosts().total).coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
}

internal fun Save.greenlight(plan: FilmPlan, script: StoryScript?, premise: String?, endDay: Int): Save? {
    if (pending != null || plan.title.isBlank() || plan.leadActor == null || plan.leadActress == null) return null
    if (script != null) {
        if (script !in storyLibrary.owned || script.genre != plan.genre || premise != null) return null
    } else if (premise.isNullOrBlank() || premise.length > 240) return null
    if (plan.castMembers.any { !talentRoster.isAvailable(it, career.completed) || slots.bookedProduction(it) != null } ||
        plan.director !in Director.available(career.completed) || slots.bookedProduction(plan.director) != null) return null
    val reserves = productionReserves()
    val crisis = Response.entries.minOf { it.cost }
    if (plan.budget < plan.minimumCost || productionFundsAvailable(reserves.cash, plan.budget, reserves.payroll, contingency = crisis) < 0) {
        return null
    }
    val hires = plan.hybrid?.genres?.flatMap { it.needs }?.associateWith { 1 }.orEmpty()
    val movie = EmpireEngine.start(career, plan, AssetEconomy(owned, mapOf("player" to career.cash)),
        startDay = gameDay, endDay = endDay, hiredCapabilities = hires, script = script, originalPremise = premise)
    return copy(pending = movie, stage = 0, response = null, crafts = emptyMap(), releaseDay = null,
        stageReadyDay = gameDay + ProductionEventSchedule.plannedStageDuration(0, plan.creativeControl),
        ottDeal = null, ottOffers = emptyList()).reserveStageCrew()
}
