package com.khemanthkota.tollywoodtycoon.empire

internal object PostReleaseStreaming {
    const val LAST_SALE_DAY = 90

    fun openRound(film: FilmResult, day: Int): Int? {
        val age = day - film.actualReleaseDay
        if (film.ottSold || film.gross <= 0 || film.actualReleaseDay < 0 || age !in 7..LAST_SALE_DAY) return null
        return (age - 7) / 14
    }

    fun offers(
        film: FilmResult,
        releaseDay: Int,
        currentDay: Int,
        alreadySold: Boolean,
        relationships: StudioRelationships = StudioRelationships(),
        credibility: Int = 50,
    ): List<RightsOffer> {
        require(releaseDay >= 0 && currentDay >= releaseDay)
        if (alreadySold || film.gross <= 0 || currentDay-releaseDay !in 7..LAST_SALE_DAY) return emptyList()
        val age = currentDay-releaseDay
        val round = (age-7)/14
        val rng = kotlin.random.Random(film.title.hashCode() xor releaseDay xor round)
        val viral = if(rng.nextInt(100)<8) 125 else 100
        val base = (PostReleasePricing.price(film, 7+round*14).toLong()*viral*rng.nextInt(85,116)/10000).coerceIn(1,Int.MAX_VALUE.toLong()/2).toInt()
        fun price(buyer: String, factor: Int): Int {
            val platformFit = when {
                buyer == "StreamVista" && film.genre in setOf(Genre.THRILLER, Genre.ACTION) -> 10
                buyer == "CinemaPlus" && film.genre in setOf(Genre.ROMANCE, Genre.COMEDY) -> 10
                else -> 0
            }
            val qualityPremium = (film.quality - 60).coerceIn(-40, 40) / 2
            val reputation = (credibility.coerceIn(0, 100) - 50) / 5
            return (base.toLong() * factor * (100 + qualityPremium + platformFit + reputation + relationships.platformPremium(buyer)) /
                10_000).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        }
        return listOf(
            RightsOffer("StreamVista", RightsCategory.OTT, price("StreamVista", 100), theatricalWindowDays = 56),
            RightsOffer("CinemaPlus", RightsCategory.OTT, price("CinemaPlus", 85), theatricalWindowDays = 28),
        )
    }
    fun counter(deal: RightsNegotiation, film: FilmResult, credibility: Int, competitors: Int, age: Int): RightsNegotiation {
        require(deal.status == DealStatus.OPEN && credibility in 0..100 && competitors >= 0 && age >= 0)
        val recovery = ((film.revenue.toLong()-film.rights)*100/film.cost.coerceAtLeast(1)).coerceIn(0,300).toInt()
        val urgency = (90-age).coerceIn(0,90)/9
        val budget = if(deal.offer.buyer=="StreamVista") 35 else 25
        val premium = (5+credibility/5+recovery/15+competitors.coerceAtMost(3)*4+urgency).coerceAtMost(budget)
        val requested = deal.offer.guaranteedLakh.toLong()*120/100
        val ceiling = deal.offer.guaranteedLakh.toLong()*(100+premium)/100
        val risk = ((20-premium).coerceAtLeast(0)*4 + deal.rounds*15).coerceAtMost(95)
        val roll = kotlin.random.Random(film.title.hashCode() xor deal.offer.buyer.hashCode() xor film.actualReleaseDay xor ((age-7)/14) xor deal.rounds).nextInt(100)
        if(deal.rounds>=2 || roll<risk) return deal.copy(status=DealStatus.WALKED_AWAY)
        return deal.copy(offer=deal.offer.copy(guaranteedLakh=minOf(requested,ceiling,Int.MAX_VALUE.toLong()).toInt()),rounds=deal.rounds+1)
    }
    fun payment(film: FilmResult, offer: RightsOffer, releaseDay: Int, acceptedDay: Int): StreamingPayment {
        require(acceptedDay >= releaseDay && !offer.directStreaming && offer.category == RightsCategory.OTT)
        val scheduled = StreamingPayment.from(film.title,offer,releaseDay,film.gross)
        return scheduled.copy(dueDay=maxOf(acceptedDay,scheduled.dueDay))
    }
}


internal fun Save.acceptPostReleaseOtt(index: Int, expected: FilmResult, offer: RightsOffer): Save? {
    val film = history.getOrNull(index)?.takeIf { it == expected } ?: return null
    if (PostReleaseStreaming.openRound(film, gameDay) == null) return null
    val payment = PostReleaseStreaming.payment(film, offer, film.actualReleaseDay, gameDay)
    val revised = film.copy(
        ottSold = true,
        rights = Math.addExact(film.rights, payment.amount),
        revenue = Math.addExact(film.revenue, payment.amount),
    )
    val paidNow = payment.dueDay <= gameDay
    val genre = film.genre
    val hits = if (genre != null && (film.exhibition?.distribution == null || film.exhibition.complete) &&
        !EmpireMastery.isHit(film) && EmpireMastery.isHit(revised)) {
        career.genreHits + (genre to ((career.genreHits[genre] ?: 0) + 1))
    } else career.genreHits
    return copy(
        history = history.mapIndexed { i, item -> if (i == index) revised else item },
        accounts = accounts.record(payment.amount.toLong()),
        streamingPayments = if (paidNow) streamingPayments else streamingPayments + payment,
        relationships = relationships.change(offer.buyer, 3),
        career = career.copy(
            cash = Math.addExact(career.cash, if (paidNow) payment.amount else 0),
            genreHits = hits,
        ),
    )
}
