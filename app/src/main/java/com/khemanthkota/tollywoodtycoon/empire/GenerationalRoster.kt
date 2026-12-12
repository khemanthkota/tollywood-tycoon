package com.khemanthkota.tollywoodtycoon.empire

internal enum class TalentCareerStage(val label: String) {
    EMERGING("Emerging"),
    ESTABLISHED("Established"),
    MATURE("Mature"),
    SENIOR("Senior"),
    RETIRED("Retired"),
}

internal data class GenerationalRoster(
    val performers: List<Talent>,
    val directors: List<Director>,
    val specialAppearances: List<Talent> = emptyList(),
) {
    val supportingPerformers: List<Talent> get() = performers + specialAppearances

    companion object {
        private val actors = performerMarket(LeadRole.ACTOR, openingSize = 30, minimum = 8)
        private val actresses = performerMarket(LeadRole.ACTRESS, openingSize = 60, minimum = 12)
        private val directors = RecruitmentMarket(
            Director.entries, 25, 6, Director::debutYear, Director::reserveRecruit, { it.requiredFilms == 0 },
            Director::ageInCareerYear, ::retirementAge,
        )

        private fun performerMarket(role: LeadRole, openingSize: Int, minimum: Int) = RecruitmentMarket(
            Talent.entries.filter { it.role == role }, openingSize, minimum, Talent::debutYear, Talent::reserveRecruit,
            { it.requiredFilms == 0 && !it.requiresScouting }, Talent::ageInCareerYear, ::retirementAge,
        )

        fun onDay(day: Int, seed: Int): GenerationalRoster {
            val year = careerYear(day)
            val dayOfYear = empireCalendarDayOfYear(day)
            val (working, retired) = (actors.admitted(year, seed) + actresses.admitted(year, seed))
                .partition { !retiredAt(it.ageInCareerYear(year), retirementAge(it, seed), dayOfYear, it.name, seed) }
            val canAppear = retired.filter {
                val age = it.ageInCareerYear(year)
                val retirement = retirementAge(it, seed)
                age - retirement <= 8 && Math.floorMod(it.name.hashCode() xor seed xor (day / 91), 4) == 0
            }
            val activeDirectors = directors.admitted(year, seed).filter {
                !retiredAt(it.ageInCareerYear(year), retirementAge(it, seed), dayOfYear, it.name, seed)
            }
            return GenerationalRoster(working, activeDirectors, canAppear)
        }
    }
}

private class RecruitmentMarket<T : Enum<T>>(
    entries: List<T>,
    openingSize: Int,
    private val minimum: Int,
    private val eligibleYear: (T) -> Int,
    isReserve: (T) -> Boolean,
    private val immediatelyHireable: (T) -> Boolean,
    private val age: (T, Int) -> Int,
    private val retirement: (T, Int) -> Int,
) {
    private val scheduled = entries.filter { eligibleYear(it) == 0 }.take(openingSize) +
        entries.filter { eligibleYear(it) > 0 && !isReserve(it) }
    private val reserves = entries.filter(isReserve)
    private val lastSupplyYear = entries.maxOf(eligibleYear) + 100
    private class Admissions<T> {
        var through = 0
        val recruits = mutableMapOf<T, Int>()
    }

    // Rebuild deterministically from the stable career seed. A saved film only needs the enum ID.
    private val bySeed = object : LinkedHashMap<Int, Admissions<T>>(8, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Admissions<T>>) = size > 8
    }

    @Synchronized
    fun admitted(year: Int, seed: Int): List<T> {
        val record = bySeed.getOrPut(seed) { Admissions() }
        for (current in record.through + 1..year.coerceAtMost(lastSupplyYear)) {
            fun hireable(person: T) = immediatelyHireable(person) && age(person, current) < retirement(person, seed)
            val active = scheduled.count { eligibleYear(it) <= current && hireable(it) } +
                record.recruits.keys.count(::hireable)
            reserves.asSequence()
                .filter { eligibleYear(it) <= current && it !in record.recruits && hireable(it) }
                .take((minimum - active).coerceAtLeast(0))
                .forEach { record.recruits[it] = current }
            record.through = current
        }
        return scheduled.filter { eligibleYear(it) <= year } + record.recruits.filterValues { it <= year }.keys
    }
}

internal fun Save.generationalRoster(): GenerationalRoster = GenerationalRoster.onDay(gameDay, rosterSeed).let { native ->
    if (!marketEconomy) return@let native
    val year = careerYear(gameDay)
    val day = empireCalendarDayOfYear(gameDay)
    val cast = Talent.entries.filter { it.name.startsWith("CE_NT_") &&
        !retiredAt(it.ageInCareerYear(year), retirementAge(it, rosterSeed), day, it.name, rosterSeed) }
    val directors = Director.entries.filter { it.name.startsWith("CE_NT_") &&
        !retiredAt(it.ageInCareerYear(year), retirementAge(it, rosterSeed), day, it.name, rosterSeed) }
    native.copy(performers = (native.performers + cast).distinct(), directors = (native.directors + directors).distinct())
}

internal fun careerYear(day: Int): Int = (empireCalendarYear(day) - 2026).coerceAtLeast(0)
private fun retiredAt(age: Int, retirementAge: Int, dayOfYear: Int, name: String, seed: Int): Boolean =
    age > retirementAge || (age == retirementAge && dayOfYear >= 1 + Math.floorMod(name.hashCode() + seed, 365))

private fun retirementAge(talent: Talent, seed: Int): Int =
    65 + Math.floorMod(talent.name.hashCode() xor seed, 19) + (talent.skill - 70).coerceAtLeast(0) / 8

private fun retirementAge(director: Director, seed: Int): Int =
    70 + Math.floorMod(director.name.hashCode() xor seed, 22) + (director.skill - 70).coerceAtLeast(0) / 6

internal fun careerStage(talent: Talent, day: Int, seed: Int, form: Int): TalentCareerStage {
    val age = talent.ageAt(day)
    if (retiredAt(age, retirementAge(talent, seed), empireCalendarDayOfYear(day), talent.name, seed)) return TalentCareerStage.RETIRED
    val leadMomentum = form.coerceIn(-3, 3) + (talent.appeal - 50) / 15
    return when {
        age >= 60 + leadMomentum -> TalentCareerStage.SENIOR
        age >= 45 + leadMomentum -> TalentCareerStage.MATURE
        age >= 30 - leadMomentum -> TalentCareerStage.ESTABLISHED
        else -> TalentCareerStage.EMERGING
    }
}

internal fun Save.careerStatus(talent: Talent): TalentCareerStage =
    careerStage(talent, gameDay, rosterSeed, talentCareerForm(talent))

internal fun Save.careerStatus(director: Director): TalentCareerStage {
    val age = director.ageAt(gameDay)
    return when {
        retiredAt(age, retirementAge(director, rosterSeed), empireCalendarDayOfYear(gameDay), director.name, rosterSeed) -> TalentCareerStage.RETIRED
        age >= 65 -> TalentCareerStage.SENIOR
        age >= 50 -> TalentCareerStage.MATURE
        age >= 35 || history.count { it.credits?.director == director } >= 3 -> TalentCareerStage.ESTABLISHED
        else -> TalentCareerStage.EMERGING
    }
}

internal fun Save.talentCareerForm(talent: Talent): Int {
    val earliest = gameDay - 365 * 5
    val playerFilms = history.asSequence().filter { it.actualReleaseDay in earliest..gameDay && it.actualReleaseDay >= 0 }
        .filter { it.credits?.leadActor == talent || it.credits?.leadActress == talent ||
            it.supportingCast.any { cast -> cast.talent == talent } }
        .mapNotNull { film -> film.commercialOutcome?.let { film.actualReleaseDay to it } }
    val rivalFilms = rivalFilmCredits.asSequence().filter { it.day in earliest..gameDay }
        .filter { it.credits.leadActor == talent || it.credits.leadActress == talent ||
            it.supportingCast.any { cast -> cast.talent == talent } }
        .mapNotNull { film ->
            FilmCommercialOutcome.classify(film.profit.toLong(), film.budget.toLong())?.let { film.day to it }
        }
    return (playerFilms + rivalFilms).sortedByDescending { it.first }.take(5).map { (_, outcome) ->
        when {
            outcome.isHit -> 1
            outcome == FilmCommercialOutcome.FLOP || outcome == FilmCommercialOutcome.DISASTER -> -1
            else -> 0
        }
    }.sum().coerceIn(-3, 3)
}
