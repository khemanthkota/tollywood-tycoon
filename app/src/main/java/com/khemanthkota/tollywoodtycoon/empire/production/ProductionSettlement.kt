package com.khemanthkota.tollywoodtycoon.empire

internal data class PremiereSettlement(
    val save: Save,
    val film: FilmResult,
    val payment: StreamingPayment?,
    val cashMovements: List<Pair<String, Long>>,
)

internal fun Save.productionStageReady(movie: Production): Boolean = gameDay >= stageReadyDay &&
    ProductionEventSchedule.complete(stage, movie) && movie.eventLedger.pendingId == null && blockedCrewRoles().isEmpty()

internal fun Save.completeProductionStage(movie: Production, response: Response? = this.response): Save? {
    if (pending != movie || !productionStageReady(movie) || stage >= 3) return null
    if (stage == 1 && movie.event && response == null) return null
    val next = stage + 1
    val ready = gameDay + movie.duration(next)
    return OttValuation.reprice(copy(stage = next, response = response, stageReadyDay = ready).reserveStageCrew())
}

internal fun Save.settlePremiere(p: Production, response: Response? = this.response): PremiereSettlement? = premiereAt(p,response,null)
internal fun Save.premiereAt(p:Production,response:Response?,strategy:Rollout?):PremiereSettlement? {
    if (pending != p || stage != 3 || !productionStageReady(p) || releaseDay?.let { it <= gameDay } != true) return null
    val parkedReserve = parkedCommitments()
    val gap = premiereFundingGap(career.cash, p.commitment("active", crafts, response).total, parkedReserve)
    require(gap == 0L) { "Premiere needs ${CineCredits.lakh(gap)} more to settle the film and protect other productions." }
    val screens = StudioExhibition.availableScreens(gameDay, theaters, history, ottDeal?.directStreaming == true)
    val forecast = ReleaseSeasonPlanner.around(gameDay, "Telugu", 0)
        .forecast(gameDay, "Telugu", p.releaseAppeal(), 100, screens, p.plan.genre)
    val conditionalBonus = TheatricalOttBonus.from(ottDeal, gameDay)
    val currentRights = ottDeal?.let { if (conditionalBonus == null) it else it.copy(bonusLakh = 0) }
    val rights = currentRights?.let { RightsBook().accept(it) } ?: RightsBook()
    val (rawNext, rawFilm) = EmpireEngine.finishWithRights(career, p, response, crafts, rights, forecast, staff = craftStaff, craftAssets = craftAssets.available(gameDay))
    val agreements = p.plan.leads.mapNotNull { talent ->
        contracts.firstOrNull {
            it.talent == talent.name && it.remainingFilms > 0 && it.expiresDay > gameDay
        }?.let { talent to it }
    }
    val leadDiscounts = agreements.associate { (talent, agreement) ->
        val booked = if (!p.plan.itemizedBudget) talent.fee
            else if (talent == p.plan.cast) p.plan.primaryLeadFee else p.plan.otherLeadFee
        talent to (booked - agreement.fee).coerceAtLeast(0)
    }
    // The advanced studio saving already took its share of these fees.
    val discount = leadDiscounts.values.sum() * (100 - p.plan.studioRebate) / 100
    val prepaidRights = unattributedStoryRights(p.script)
    val projectedFilm = rawFilm.copy(
        cost = rawFilm.cost - discount,
        credits = rawFilm.credits?.let { credits ->
            credits.copy(
                actorFeeLakh = credits.actorFeeLakh?.minus(leadDiscounts[credits.leadActor] ?: 0),
                actressFeeLakh = credits.actressFeeLakh?.minus(leadDiscounts[credits.leadActress] ?: 0),
            )
        },
        performance = rawFilm.performance?.let { details ->
            val costs = if (discount == 0 || details.costItems.isEmpty()) details.costItems
                else details.costItems + ("Talent agreement discounts" to -discount)
            details.copy(costItems = costs, prepaidStoryRights = prepaidRights)
        },
        actualReleaseDay = gameDay,
        ottSold = ottDeal != null,
        studioIdentity = studioIdentity
    )
    val opening = startShow(projectedFilm, forecast, conditionalBonus,strategy).recognizeTheatricalOttBonus()
    val film = opening.film
    val guaranteePayment = currentRights?.let {
        StreamingPayment.from(p.plan.title, it, gameDay, film.gross)
    }?.takeIf { it.dueDay > gameDay }
    val openingBonus = opening.payment?.takeIf { it.dueDay > gameDay }
    val payment = when {
        guaranteePayment == null -> openingBonus
        openingBonus == null -> guaranteePayment
        else -> guaranteePayment.copy(amount = Math.addExact(guaranteePayment.amount, openingBonus.amount))
    }
    val receipts = film.revenue.toLong() - (payment?.amount ?: 0)
    val newCash = FilmSimulationRules.premiereCash(career.cash, receipts, film.cost)
    val immediateHit = film.exhibition?.distribution == null && EmpireMastery.isHit(film)
    val next = rawNext.copy(
        cash = newCash,
        credibility = if (film.exhibition != null) career.credibility else rawNext.credibility,
        genreHits = if (immediateHit) career.genreHits + (p.plan.genre to ((career.genreHits[p.plan.genre] ?: 0) + 1))
            else career.genreHits,
    )
    val agreementIds = agreements.map { it.second.id }.toSet()
    val updatedContracts = contracts.map {
        if (it.id in agreementIds) it.copy(remainingFilms = it.remainingFilms - 1) else it
    }
    require(next.cash.toLong() >= parkedReserve) { "Settlement would consume funds reserved for other productions." }
    val vendorRelationships = p.craftSuppliers.filterKeys { role ->
        val source = crafts[role] ?: return@filterKeys false
        source in setOf(CraftInvestment.FREELANCE, CraftInvestment.OUTSOURCED) && p.payableCraftFee(role, source) > 0
    }.values.toSet().fold(relationships) { relationships, supplier -> relationships.change(supplier, 3) }
    val updated = copy(
        relationships = ottDeal?.let { vendorRelationships.change(it.buyer, 3) } ?: vendorRelationships,
        accounts = accounts.record(film.profit.toLong()), career = next, history = history + film,
        craftStaff = craftStaff.completeFilm(crafts), streamingPayments = streamingPayments + listOfNotNull(payment),
        contracts = updatedContracts, pending = null, stage = 0, response = null, crafts = emptyMap(),
        releaseDay = null, ottDeal = null, ottOffers = emptyList(),
        storyLibrary = p.script?.let { storyLibrary.copy(unallocatedRights = storyLibrary.unallocatedRights - it) } ?: storyLibrary,
    )
    return PremiereSettlement(updated, film, payment, listOf(
        "Producer receipts · ${film.title}" to receipts,
        "Production expenses · ${film.title}" to -film.cost.toLong(),
    ))
}
