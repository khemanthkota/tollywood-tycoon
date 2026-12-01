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
        private val performers = LeadRole.entries.flatMap { role ->
            val category = Talent.entries.filter { it.role == role }
            category.filter { it.debutYear == 0 }.take(if (role == LeadRole.ACTOR) 30 else 60) +
                category.filter { it.debutYear > 0 }
        }
        private val directors = Director.entries.filter { it.debutYear == 0 }.take(25) +
            Director.entries.filter { it.debutYear > 0 }

        fun onDay(day: Int, seed: Int): GenerationalRoster {
            val year = careerYear(day)
            val dayOfYear = empireCalendarDayOfYear(day)
            val (working, retired) = performers.filter { it.debutYear <= year }
                .partition { !retiredAt(it.ageInCareerYear(year), retirementAge(it, seed), dayOfYear, it.name, seed) }
            val canAppear = retired.filter {
                val age = it.ageInCareerYear(year)
                val retirement = retirementAge(it, seed)
                age - retirement <= 8 && Math.floorMod(it.name.hashCode() xor seed xor (day / 91), 4) == 0
            }
            val activeDirectors = directors.filter { it.debutYear <= year &&
                !retiredAt(it.ageInCareerYear(year), retirementAge(it, seed), dayOfYear, it.name, seed) }
            return GenerationalRoster(working, activeDirectors, canAppear)
        }
    }
}

internal fun Save.generationalRoster(): GenerationalRoster = GenerationalRoster.onDay(gameDay, rosterSeed)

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
