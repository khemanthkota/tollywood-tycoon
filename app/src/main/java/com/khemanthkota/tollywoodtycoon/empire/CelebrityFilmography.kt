package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

internal data class CelebrityFilmCredit(
    val title: String,
    val studio: String,
    val day: Int?,
    val genre: Genre?,
    val role: String,
    val budget: Int?,
    val gross: Int?,
    val verdict: FilmCommercialOutcome?,
    val reception: String,
    val recognition: String? = null,
)

internal data class RivalSupportingCredit(
    val talent: Talent,
    val role: SupportingRole,
    val specialAppearance: Boolean = false,
) {
    fun encode() = JSONObject().put("talent", talent.name).put("role", role.name)
        .put("appearance", specialAppearance)

    companion object {
        fun decode(saved: JSONArray?): List<RivalSupportingCredit> =
            (0 until (saved?.length() ?: 0)).mapNotNull { index ->
                val row = saved?.optJSONObject(index) ?: return@mapNotNull null
                val talent = Talent.entries.firstOrNull { it.name == row.optString("talent") } ?: return@mapNotNull null
                val role = SupportingRole.entries.firstOrNull { it.name == row.optString("role") } ?: return@mapNotNull null
                val cameo = row.optBoolean("appearance")
                if (cameo && role != SupportingRole.SUPPORTING) return@mapNotNull null
                RivalSupportingCredit(talent, role, cameo)
            }
    }
}

internal data class RivalFilmCredit(
    val day: Int, val studio: String, val title: String, val genre: Genre,
    val budget: Int, val gross: Int, val profit: Int, val reception: Int, val credits: FilmCredits,
    val supportingCast: List<RivalSupportingCredit> = emptyList(),
) {
    fun encode() = JSONObject().put("day", day).put("studio", studio).put("title", title)
        .put("genre", genre.name).put("budget", budget).put("gross", gross).put("profit", profit)
        .put("reception", reception).put("credits", FilmCreditsPersistence.encode(credits))
        .put("supportingCast", JSONArray().apply { supportingCast.forEach { put(it.encode()) } })

    companion object {
        fun decode(saved: JSONArray?): List<RivalFilmCredit> = (0 until (saved?.length() ?: 0)).mapNotNull { index ->
            val item = saved?.optJSONObject(index) ?: return@mapNotNull null
            val credits = FilmCreditsPersistence.decode(item.optJSONObject("credits")) ?: return@mapNotNull null
            val genre = Genre.entries.firstOrNull { it.name == item.optString("genre") } ?: return@mapNotNull null
            RivalFilmCredit(item.optInt("day"), item.optString("studio"), item.optString("title"),
                genre, item.optInt("budget"), item.optInt("gross"), item.optInt("profit"), item.optInt("reception"), credits,
                RivalSupportingCredit.decode(item.optJSONArray("supportingCast")))
        }
    }
}

private val rivalTitles = mapOf(
    Genre.ACTION to listOf("The Viaduct", "Broken Signal", "Night Patrol", "The Rescue Line", "The Iron Crossing", "Backwater Chase"),
    Genre.COMEDY to listOf("The Wrong Guest", "No Chairs Left", "Committee of Two", "Mango Season", "Room for Three", "The Spare Key"),
    Genre.ROMANCE to listOf("Meet Me at Dawn", "A Letter Each Winter", "Our Sunday Train", "Two Streetlights", "The Courtyard", "After the Rains"),
    Genre.THRILLER to listOf("An Empty Platform", "Nine Missed Calls", "The Glass Witness", "The Night Ledger", "A Quiet Address", "The Unclaimed Bag"),
    Genre.DRAMA to listOf("Three Rooms", "Borrowed Rain", "The Seed Keeper", "Home by Morning", "The Last Handloom", "A Place for Amma"),
)

internal fun rivalFilmCredit(
    rival: RivalStudio,
    day: Int,
    seed: Int,
    budget: Int,
    revenue: Int,
    rosterSeed: Int = seed,
    market: GenerationalRoster? = null,
    form: (Talent) -> Int = { 0 },
    lastLeadFee: (Talent) -> Int? = { null },
): RivalFilmCredit? {
    val random = Random(seed xor day xor rival.name.hashCode())
    val genre = rival.preferredGenre
    val titles = rivalTitles.getValue(genre)
    val title = titles[Math.floorMod(day / 28 + rival.name.hashCode(), titles.size)]
    val reception = random.nextInt(45, 96)
    if (day < 0) {
        // Do not recast the shared pre-career archive when live retirement rules evolve.
        val legacy = GenerationalRoster(Talent.entries.take(100), Director.entries.take(50))
        fun lead(role: LeadRole): Talent = legacy.performers.filter {
            it.role == role && !it.requiresScouting && it != Talent.NEWCOMER && it.fee <= budget &&
                genre in it.performanceSpecialties()
        }.ifEmpty { legacy.performers.filter { it.role == role && !it.requiresScouting && it != Talent.NEWCOMER } }.random(random)
        val directors = legacy.directors.filter { it != Director.DEBUT && it.favors(genre) }
        return RivalFilmCredit(day, rival.name, title, genre, budget, revenue * 2, revenue - budget, reception,
            FilmCredits(lead(LeadRole.ACTOR), lead(LeadRole.ACTRESS), directors.ifEmpty { legacy.directors }.random(random)))
    }

    val roster = market ?: GenerationalRoster.onDay(day, rosterSeed)
    val formByTalent = mutableMapOf<Talent, Int>()
    fun recentForm(talent: Talent) = formByTalent.getOrPut(talent) { form(talent) }
    val stageByTalent = mutableMapOf<Talent, TalentCareerStage>()
    fun stage(talent: Talent) = stageByTalent.getOrPut(talent) { careerStage(talent, day, rosterSeed, recentForm(talent)) }
    val quotes = mutableMapOf<Talent, TalentRemuneration>()
    fun quote(talent: Talent) = quotes.getOrPut(talent) {
        talentRemuneration(talent, stage(talent), recentForm(talent), rivalBid = 0)
    }
    fun supportFee(role: SupportingRole, talent: Talent) =
        supportingRemuneration(role, talent, quote(talent), recentForm(talent), lastLeadFee(talent)).feeLakh
    val principals = roster.performers.filter { !it.requiresScouting && stage(it) != TalentCareerStage.RETIRED }
    val actorFloor = principals.filter { it.role == LeadRole.ACTOR }.minOfOrNull { quote(it).total }
    val actressFloor = principals.filter { it.role == LeadRole.ACTRESS }.minOfOrNull { quote(it).total }
    val minimumLeadFees = (actorFloor ?: 0) + (actressFloor ?: 0)
    val affordableDirectors = roster.directors.filter { it.fee <= budget }
    val directors = affordableDirectors.filter { it.fee + minimumLeadFees <= budget }.ifEmpty { affordableDirectors }
    val director = directors.filter { it.favors(genre) }.ifEmpty { directors }.randomOrNull(random) ?: return null
    var remaining = budget - director.fee
    val assigned = mutableSetOf<Talent>()

    fun lead(role: LeadRole, reserve: Int = 0): Talent? {
        val affordable = principals.filter { it.role == role && quote(it).total <= remaining }
        val candidates = affordable.filter { quote(it).total + reserve <= remaining }.ifEmpty { affordable }
        val chosen = candidates.rivalPick(random) { talent ->
            val leadWeight = when (stage(talent)) {
                TalentCareerStage.ESTABLISHED -> 8
                TalentCareerStage.MATURE -> 5
                TalentCareerStage.EMERGING -> 3
                TalentCareerStage.SENIOR -> 2
                TalentCareerStage.RETIRED -> 0
            }
            // A strong recent run can help a senior performer earn another lead.
            leadWeight + recentForm(talent).coerceIn(0, 3) + if (genre in talent.performanceSpecialties()) 3 else 0
        } ?: return null
        assigned.add(chosen)
        remaining -= quote(chosen).total
        return chosen
    }

    val actor = lead(LeadRole.ACTOR, actressFloor ?: 0)
    val actress = lead(LeadRole.ACTRESS)
    val roles = if (genre == Genre.ACTION || genre == Genre.THRILLER || genre == Genre.DRAMA) {
        listOf(SupportingRole.SUPPORTING, SupportingRole.ANTAGONIST)
    } else {
        listOf(SupportingRole.SUPPORTING, SupportingRole.CO_LEAD)
    }
    val supporting = roles.mapNotNull { role ->
        val candidates = roster.supportingPerformers.filter { talent ->
            talent !in assigned && !talent.requiresScouting && supportFee(role, talent) <= remaining &&
                roster.canCastSupporting(role, talent) &&
                (stage(talent) != TalentCareerStage.RETIRED || role == SupportingRole.SUPPORTING)
        }
        val performer = candidates.rivalPick(random) { talent ->
            val base = when (stage(talent)) {
                TalentCareerStage.MATURE, TalentCareerStage.SENIOR -> 5
                TalentCareerStage.RETIRED -> 2
                else -> 3
            }
            base + if (genre in talent.performanceSpecialties()) 2 else 0
        } ?: return@mapNotNull null
        assigned.add(performer)
        remaining -= supportFee(role, performer)
        RivalSupportingCredit(performer, role, stage(performer) == TalentCareerStage.RETIRED)
    }
    return RivalFilmCredit(day, rival.name, title, genre, budget, revenue * 2, revenue - budget, reception,
        FilmCredits(actor, actress, director, actor?.let { quote(it).total }, actress?.let { quote(it).total }), supporting)
}

private fun List<Talent>.rivalPick(random: Random, weight: (Talent) -> Int): Talent? {
    if (isEmpty()) return null
    val weights = map(weight)
    var draw = random.nextInt(weights.sum())
    for ((index, talent) in withIndex()) {
        draw -= weights[index]
        if (draw < 0) return talent
    }
    return null
}

private val historicalRivalFilms by lazy {
    (-1090..-18 step 31).flatMap { day ->
        EmpireMarket.initialRivals.mapNotNull { rival ->
            val random = Random(day xor rival.name.hashCode())
            val budget = random.nextInt(120, 460)
            // Earlier films belong to the same public world in every career.
            rivalFilmCredit(rival, day, 821, budget, budget * random.nextInt(55, 245) / 100)
        }
    }
}

private fun CelebrityProfile.creditRole(credits: FilmCredits?): String? = when {
    talent != null && talent == credits?.leadActor -> LeadRole.ACTOR.label
    talent != null && talent == credits?.leadActress -> LeadRole.ACTRESS.label
    director != null && director == credits?.director -> "Director"
    else -> null
}

private fun reception(score: Int): String = when {
    score >= 85 -> "Acclaimed"
    score >= 70 -> "Favorable"
    score >= 55 -> "Mixed"
    else -> "Poor"
}

internal fun CelebrityProfile.careerCredits(history: List<FilmResult>, rivals: List<RivalFilmCredit>): List<CelebrityFilmCredit> {
    val studioCredits = studioFilmography(history).map { film ->
        CelebrityFilmCredit(film.title, film.studioIdentity.name, film.actualReleaseDay.takeIf { it >= 0 }, film.genre,
            creditRole(film.credits) ?: film.supportingCast.first { it.talent == talent }.role.label,
            film.performance?.approvedBudget, film.gross, film.commercialOutcome, "Public reviews unavailable")
    }
    val rivalCredits = (historicalRivalFilms + rivals).mapNotNull { film ->
        val role = creditRole(film.credits) ?: film.supportingCast.firstOrNull { it.talent == talent }?.let {
            if (it.specialAppearance) "Special appearance" else it.role.label
        } ?: return@mapNotNull null
        CelebrityFilmCredit(film.title, film.studio, film.day, film.genre, role, film.budget, film.gross,
            FilmCommercialOutcome.classify(film.profit.toLong(), film.budget.toLong()), reception(film.reception),
            when {
                film.reception >= 93 -> "Regional Film Critics award"
                film.reception >= 89 -> "Regional Film Critics nomination"
                else -> null
            })
    }
    return (studioCredits + rivalCredits).sortedByDescending { it.day ?: 0 }
}

internal val FilmCommercialOutcome.isHit: Boolean
    get() = this in setOf(FilmCommercialOutcome.HIT, FilmCommercialOutcome.SUPER_HIT,
        FilmCommercialOutcome.BLOCKBUSTER, FilmCommercialOutcome.INDUSTRY_HIT)
