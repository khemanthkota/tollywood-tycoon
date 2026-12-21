package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import kotlin.random.Random

// Cash, investment and receipts stay in rupees. Cast fees and budgets are quoted in lakh.
internal const val LAKH = 100_000L

internal data class RivalProduction(
    val genre: Genre, val budget: Int, val actor: Talent, val actress: Talent,
    val director: Director, val daysToOpen: Int, val screenCap: Int, val track: Track
) {
    val picture get() = Picture(
        (actor.appeal + actress.appeal) / 2, director.skill,
        (actor.skill + actress.skill + director.skill) / 3 + if (director.specialty == genre) 5 else 0,
        (budget / 25).coerceAtMost(35), track.runtime
    )

    fun encode() = JSONObject().put("genre", genre.name).put("budget", budget)
        .put("actor", actor.name).put("actress", actress.name).put("director", director.name)
        .put("remaining", daysToOpen).put("cap", screenCap).put("track", track.encode())

    companion object {
        fun decode(j: JSONObject) = RivalProduction(
            Genre.valueOf(j.getString("genre")), j.getInt("budget"),
            Talent.valueOf(j.getString("actor")), Talent.valueOf(j.getString("actress")),
            Director.valueOf(j.getString("director")), j.getInt("remaining"),
            j.getInt("cap"), Track.decode(j.getJSONObject("track"))
        )
    }
}

internal data class SandboxStudio(
    val profile: RivalStudio, val cash: Long = profile.cash * LAKH,
    val completed: Int = 0, val invested: Long = 0, val gross: Long = 0,
    val earnings: Long = 0, val film: RivalProduction? = null
) {
    // Reserve production money before bidding for talent. Never borrow from a career wallet.
    fun plan(day: Int, openings: List<Int>): SandboxStudio {
        if (film != null || cash < 115 * LAKH) return this
        val rng = Random(profile.name.hashCode() xor completed)
        val budget = (cash / LAKH * profile.ambition / 100).coerceIn(115L, 2500L).toInt()
        val genre = if (rng.nextInt(4) == 0) Genre.entries.random(rng) else profile.preferredGenre
        val talent = Talent.entries.filter { it.debutYear <= day / 365 && !it.reserveRecruit }
        val actors = talent.filter { it.role == LeadRole.ACTOR }
        val actresses = talent.filter { it.role == LeadRole.ACTRESS }
        val directors = Director.entries.filter { it.debutYear <= day / 365 && !it.reserveRecruit }
        val limit = budget * 4 / 5
        val minActress = actresses.minOf { it.fee }
        val directorLimit = limit - actors.minOf { it.fee } - minActress
        val director = directors.filter { it.fee <= directorLimit }
            .maxByOrNull { it.skill + (if (genre == it.specialty) 15 else 0) + rng.nextInt(15) } ?: return this
        fun cast(pool: List<Talent>, cap: Int) = pool.filter { it.fee <= cap }.maxBy {
            it.skill + it.appeal + (if (genre == it.specialty) 20 else 0) + rng.nextInt(30)
        }
        val actor = cast(actors, limit - director.fee - minActress)
        val actress = cast(actresses, limit - director.fee - actor.fee)
        val work = 14 + budget / 25 + rng.nextInt(8)
        // Prefer an uncrowded Friday. Ambitious studios can afford a wider opening.
        val delay = (work..work + 14).minBy { offset ->
            val date = day + offset
            openings.count { kotlin.math.abs(it - date) < 7 } * 10 +
                (if ((date + 3) % 7 == 4) 0 else 4) + (offset - work) / 7
        }
        val plan = Rollout(if (actor.appeal + actress.appeal >= 130) Price.Premium else Price.Standard,
            if (budget < 200) Price.Affordable else Price.Standard, 3,
            if (profile.ambition >= 25) Reach.Wide else Reach.Limited)
        val next = RivalProduction(genre, budget, actor, actress, director, delay,
            (5 + budget / 100).coerceAtMost(25), Track(plan, 135))
        return copy(cash = cash - budget * LAKH, invested = invested + budget * LAKH, film = next)
    }

    fun finishDay(book: DayBook?): SandboxStudio {
        val movie = film ?: return this
        if (movie.daysToOpen > 0) return copy(film = movie.copy(daysToOpen = movie.daysToOpen - 1))
        val next = requireNotNull(book).next()
        val finished = next.age == ExhibitionRun.DURATION
        return copy(cash = cash + book.producer, gross = gross + book.gross,
            earnings = earnings + book.producer, completed = completed + if (finished) 1 else 0,
            film = if (finished) null else movie.copy(track = next))
    }

    fun encode() = JSONObject().put("studio", profile.name).put("cash", cash)
        .put("completed", completed).put("invested", invested).put("gross", gross)
        .put("earnings", earnings).put("film", film?.encode())

    companion object {
        fun decode(j: JSONObject) = SandboxStudio(
            EmpireMarket.initialRivals.single { it.name == j.getString("studio") },
            j.getLong("cash"), j.getInt("completed"), j.getLong("invested"),
            j.getLong("gross"), j.getLong("earnings"), j.optJSONObject("film")?.let(RivalProduction::decode)
        )
    }
}

internal fun List<SandboxStudio>.planSlate(day: Int, playerDates: List<Int>): List<SandboxStudio> {
    val dates = playerDates.toMutableList()
    forEach { it.film?.let { f -> dates.add(day + f.daysToOpen - f.track.age) } }
    return map { studio ->
        studio.plan(day, dates).also { if (studio.film == null) it.film?.let { f -> dates.add(day + f.daysToOpen) } }
    }
}
