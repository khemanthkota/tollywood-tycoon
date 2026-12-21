package com.khemanthkota.tollywoodtycoon.empire

internal fun Save.generationalRoster(): GenerationalRoster = generationalRoster(gameDay, rosterSeed, marketEconomy)

internal fun Save.careerStatus(talent: Talent): TalentCareerStage =
    careerStage(talent, gameDay, rosterSeed, talentCareerForm(talent))

internal fun Save.careerStatus(director: Director): TalentCareerStage =
    directorCareerStage(director, gameDay, rosterSeed) { history.count { it.credits?.director == director } }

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
