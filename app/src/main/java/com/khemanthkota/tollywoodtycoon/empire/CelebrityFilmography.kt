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

internal data class RivalFilmCredit(
    val day: Int, val studio: String, val title: String, val genre: Genre,
    val budget: Int, val gross: Int, val profit: Int, val reception: Int, val credits: FilmCredits,
) {
    fun encode() = JSONObject().put("day", day).put("studio", studio).put("title", title)
        .put("genre", genre.name).put("budget", budget).put("gross", gross).put("profit", profit)
        .put("reception", reception).put("credits", FilmCreditsPersistence.encode(credits))

    companion object {
        fun decode(saved: JSONArray?): List<RivalFilmCredit> = (0 until (saved?.length() ?: 0)).mapNotNull { index ->
            val item = saved?.optJSONObject(index) ?: return@mapNotNull null
            val credits = FilmCreditsPersistence.decode(item.optJSONObject("credits")) ?: return@mapNotNull null
            val genre = Genre.entries.firstOrNull { it.name == item.optString("genre") } ?: return@mapNotNull null
            RivalFilmCredit(item.optInt("day"), item.optString("studio"), item.optString("title"),
                genre, item.optInt("budget"), item.optInt("gross"), item.optInt("profit"), item.optInt("reception"), credits)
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

internal fun rivalFilmCredit(rival: RivalStudio, day: Int, seed: Int, budget: Int, revenue: Int): RivalFilmCredit {
    val random = Random(seed xor day xor rival.name.hashCode())
    val genre = rival.preferredGenre
    val titles = rivalTitles.getValue(genre)
    val title = titles[Math.floorMod(day / 28 + rival.name.hashCode(), titles.size)]
    val market = if (day < 0) {
        // The seeded pre-career archive keeps the original credit assignments.
        GenerationalRoster(Talent.entries.take(100), Director.entries.take(50))
    } else {
        GenerationalRoster.onDay(day, seed)
    }
    fun lead(role: LeadRole): Talent = market.performers.filter {
        it.role == role && !it.requiresScouting && it != Talent.NEWCOMER && it.fee <= budget &&
            genre in it.performanceSpecialties()
    }.ifEmpty { market.performers.filter { it.role == role && !it.requiresScouting && it != Talent.NEWCOMER } }.random(random)
    val directors = market.directors.filter { it != Director.DEBUT && (it.specialty == genre || it.secondarySpecialty == genre) }
    return RivalFilmCredit(day, rival.name, title, genre, budget, revenue * 2, revenue - budget,
        random.nextInt(45, 96), FilmCredits(lead(LeadRole.ACTOR), lead(LeadRole.ACTRESS), directors.ifEmpty { market.directors }.random(random)))
}

private val historicalRivalFilms by lazy {
    (-1090..-18 step 31).flatMap { day ->
        EmpireMarket.initialRivals.map { rival ->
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
        val role = creditRole(film.credits) ?: return@mapNotNull null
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
