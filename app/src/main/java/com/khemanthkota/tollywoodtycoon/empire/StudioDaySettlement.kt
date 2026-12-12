package com.khemanthkota.tollywoodtycoon.empire

internal data class StudioDaySettlement(val save: Save, val cashMovements: List<Pair<String, Long>>)

internal fun Save.settleStudioDay(day: Int): StudioDaySettlement? {
    if (day.toLong() != gameDay.toLong() + 1 || hasBlockingProductionEvent()) return null
    val settlement = settleStreaming(streamingPayments, day)
    var filmReceipts = 0
    val earnedBonuses = mutableListOf<StreamingPayment>()
    var credibility = career.credibility
    var genreHits = career.genreHits
    val forecast = ReleaseSeasonPlanner.year(day / 365, "Telugu", 0).forecast(day, "Telugu", 60, 100)
    val screenAllocations = LiveDistribution.screensFor(history, day, forecast.availableScreens,
        theaters.count { it.operating(day) })
    val served=if(history.any{it.exhibition?.track!=null && it.exhibition?.complete==false})dailyShows(day,forecast)else emptyMap()
    val films = history.mapIndexed { index, previous ->
        val run = previous.exhibition
        if (run == null || run.complete) previous
        else {
            val theatrical = served[index]?.let{previous.post(run.track!!,it)}?:run.collect(previous, day, screenAllocations[index])
            filmReceipts = Math.addExact(filmReceipts, theatrical.revenue - previous.revenue)
            val recognition = theatrical.recognizeTheatricalOttBonus()
            recognition.payment?.let(earnedBonuses::add)
            val collected = recognition.film
            val genre = collected.genre
            val earnedHit = if (run.distribution != null) collected.exhibition?.complete == true
                else !EmpireMastery.isHit(previous)
            if (genre != null && earnedHit && EmpireMastery.isHit(collected)) {
                genreHits = genreHits + (genre to ((genreHits[genre] ?: 0) + 1))
            }
            if (collected.exhibition?.complete == true) {
                credibility = (credibility + if (collected.profit >= 0) 4 else -5).coerceIn(0, 100)
            }
            collected
        }
    }
    val reserved = parkedCommitments() + activeCommitment()
    val ownFilm = history.any { it.actualReleaseDay >= 0 && day - it.actualReleaseDay in 1..28 && it.gross > 0 }
    val occupancy = StudioEvents.occupancy(forecast.occupancy, ownFilm, forecast.rivals.size)
    var relations = relationships
    var gifts = 0
    if (managers.isNotEmpty()) {
        val birthdays = StudioEvents.birthdays(day).filter { talent ->
            talentRoster.isAvailable(talent, career.completed) &&
                (talent.specialty == null || talent.name in relationships.scores)
        }
        for (talent in birthdays) {
            if (StudioEvents.managerGift(career.cash - gifts, reserved, relations.score(talent.name))) {
                gifts += 5
                relations = relations.gift(talent.name, 5)
            }
        }
    }
    val theaterNet = if(films.none{it.exhibition?.track!=null && day-it.actualReleaseDay in 1..28}) theaters.sumOf { it.dailyMargin(day, occupancy, ownFilm) } else if(theaters.none{it.operating(day)})0 else films.sumOf{f->
 val l=f.exhibition?.ledger
 val k=day-f.actualReleaseDay-1
 if(l==null||k !in 0..27)0 else {
 val rate=if(f.exhibition?.track!=null)100 else (100-(f.performance?.studioSharePercent?:50)-10).coerceAtLeast(0)
 fun earned(n:Int)=(l.hire.take(n).sum()*rate/10000000L).toInt()
 earned(k+1)-earned(k)
 }
}
    val theaterReceipts = theaterNet.coerceAtLeast(0)
    val theaterBills = monthlyTheaterBills(day) + (-theaterNet.toLong()).coerceAtLeast(0)
    val releasedAssets = closeStudioFacilities(owned, day).assets
    val rentalBase = AssetEconomy(releasedAssets, career.rivals.associate { it.name to it.cash } + ("player" to career.cash))
    // Conservative policy: only book when no active or parked production exists.
    // Check weekly, with deterministic demand so reloading cannot reroll offers.
    val rentalResult = if (pending == null && slots.movies.isEmpty() && day % 7 == 0) {
        val offers = releasedAssets.filter { it.owner == "player" && it.debt == 0 && it.renter == null }
            .filter { kotlin.random.Random(career.seed xor day xor it.id.hashCode()).nextInt(100) < 40 }
            .mapNotNull { asset ->
                rentalBase.rentalQuote(asset, day, 10)?.let {
                    AutomaticRentalOffer(asset.id, it.renter, it.days, it.fee)
                }
            }
        rentalBase.autoRentIdle("player", day, offers,
            releasedAssets.associate { it.id to (day + 10) })
    } else rentalBase
    val assets = rentalResult.assets
    val technologyCash = rentalResult.balances.getValue("player")
    val craftRentalState = copy(gameDay = day, career = career.copy(cash = technologyCash,
        rivals = career.rivals.map { it.copy(cash = rentalResult.balances[it.name] ?: it.cash) }))
        .autoRentCraftAssets()
    val rentalReceipts = craftRentalState.career.cash.toLong() - career.cash
    val fundedRivals = craftRentalState.career.rivals
    val operatingCosts = monthlyOperatingCosts(day)
    val bonusCash = Math.toIntExact(earnedBonuses.filter { it.dueDay <= day }.sumOf { it.amount.toLong() })
    val queuedBonuses = earnedBonuses.filter { it.dueDay > day }
    val streamingCash = Math.addExact(settlement.received, bonusCash)
    val business = BusinessCalendar.closeDay(
        day = day,
        cash = Math.toIntExact(career.cash.toLong() + streamingCash + filmReceipts + theaterReceipts + rentalReceipts - gifts),
        accounts = accounts.record(theaterReceipts.toLong() + rentalReceipts + filmReceipts + earnedBonuses.sumOf { it.amount.toLong() }),
        salaries = marketCost(managers.sumOf { it.salary } + craftStaff.salaries,day),
        reserved = reserved,
        operatingExpense = operatingCosts.total + theaterBills,
    )
    val closingMonth = BusinessCalendar.monthBoundary(day)
    val finance = FinanceLedger(business.cash, loans, overdue)
    val monthly = if (closingMonth) {
        val available = (business.cash.toLong() - reserved).coerceAtLeast(0).toInt()
        val paid = FinanceLedger(available, loans, overdue).month()
        FinanceLedger(Math.addExact(business.cash - available, paid.cash), paid.loans, paid.overdue)
    } else finance
    val (rivals, rivalReleases) = if (closingMonth) {
        StudioEvents.settleRivalMonth(fundedRivals, day, career.seed, rosterSeed,
            form = this::talentCareerForm, lastLeadFee = this::lastPaidLeadFee)
    } else {
        fundedRivals to emptyList()
    }
    val updated = copy(
        history = films, relationships = relations, owned = assets, gameDay = day,
        craftAssets = craftRentalState.craftAssets,
        streamingPayments = settlement.remaining + queuedBonuses, accounts = business.accounts,
        loans = monthly.loans, overdue = monthly.overdue, rivalFilmCredits = rivalFilmCredits + rivalReleases,
        career = career.copy(cash = monthly.cash, credibility = credibility, genreHits = genreHits, rivals = rivals),
    )
    val cashMovements = listOf(
        "Streaming payments collected" to streamingCash.toLong(),
        "Theatrical receipts" to filmReceipts.toLong(),
        "Theater operations" to theaterReceipts.toLong(),
        "Automatic asset rentals" to rentalReceipts,
        "Talent gifts" to -gifts.toLong(),
        "Salaries and benefits paid" to -business.payrollPaid,
        "Annual tax paid" to -business.taxPaid,
        "Studio operations paid" to -business.facilityPaid,
        "Previous bills paid" to -business.arrearsPaid,
        "Loan repayment" to (monthly.cash.toLong() - business.cash),
    )
    return StudioDaySettlement(OttValuation.reprice(updated), cashMovements)
}
