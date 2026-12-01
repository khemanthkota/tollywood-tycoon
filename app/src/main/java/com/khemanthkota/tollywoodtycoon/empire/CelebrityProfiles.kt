package com.khemanthkota.tollywoodtycoon.empire

internal data class CelebrityProfile(
    val name: String,
    val role: String,
    val fee: Int,
    val skill: Int,
    val biography: String,
    val appeal: Int? = null,
    val talent: Talent? = null,
    val specialties: List<Genre> = emptyList(),
    val ratings: List<CelebritySkill> = emptyList(),
    val director: Director? = null
)

internal fun CelebrityProfile.ageAt(gameDay: Int): Int {
    val startingAge = when (talent) {
        Talent.NAVEEN_CHERUVU -> 27
        Talent.AMAR_KORLAKUNTA -> 29
        Talent.TARUN_VUDATA -> 28
        Talent.NISHANTH_NEREDU -> 26
        Talent.RAVI_ANGARAJU -> 29
        Talent.DHEERAJ_VENIGALLA -> 27
        Talent.ISHAAN_BODAPATI -> 26
        Talent.AVANI_MANEPALLI -> 24
        Talent.SIRI_KOTAGIRI -> 26
        Talent.IRA_PASUMARTI -> 29
        else -> when (director) {
            Director.GIRI_RAMANENI -> 33
            Director.SUJATA_MUTYALA -> 35
            else -> (if (director != null) 30 else 22) + Math.floorMod(name.hashCode(), 13)
        }
    }
    val debut = talent?.debutYear ?: director?.debutYear ?: 0
    val yearsSinceDebut = (empireCalendarYear(gameDay) - empireCalendarYear(0) - debut).coerceAtLeast(0)
    return startingAge + yearsSinceDebut
}

internal fun Talent.profile(): CelebrityProfile {
    val biography = when (this) {
        Talent.NEWCOMER -> "Aadi moved from repertory theater to film after playing a wide-eyed rookie in a regional short."
        Talent.ESTABLISHED -> "Sahiti built a loyal audience playing sharp, quick-witted leads in family comedies and romantic dramas."
        Talent.STAR -> "Rayan broke through as a stunt performer and now headlines large-scale action films."
        Talent.ANIKA_VELURI -> "Anika trained in dance and stage movement before earning praise for an understated festival debut."
        Talent.DEV_MARLAPUDI -> "Dev made a name in touring comedy before taking his first screen role in a college ensemble."
        Talent.MEERA_VANAM -> "Meera's supporting work in intimate dramas caught the attention of independent casting directors."
        Talent.KIRAN_TELAGAM -> "Kiran crossed over from a successful thriller series and is looking for a theatrical lead role."
        else -> "${displayName.substringBefore(' ')} performs best ${specialty.characterWork()}."
    }
    return CelebrityProfile(
        name = displayName,
        role = role.label,
        fee = fee,
        skill = skill,
        biography = biography,
        appeal = appeal,
        talent = this,
        specialties = performanceSpecialties(),
        ratings = performanceRatings()
    )
}

internal fun Director.profile(): CelebrityProfile {
    val biography = when (this) {
        Director.DEBUT -> "Leela directed award-winning short films before moving into features. Her work favors natural performances and practical locations."
        Director.EXPERIENCED -> "Rohan came up through editing and is known for brisk ensemble stories and carefully planned shoots."
        Director.PREMIUM -> "Veda built her reputation on ambitious theatrical releases, bringing complex action and character drama into the same film."
        else -> "${displayName.substringBefore(' ')} is best known for ${specialty.directingWork()}."
    }
    return CelebrityProfile(displayName, "Director", fee, skill, biography,
        specialties = listOf(specialty, secondarySpecialty), ratings = directionRatings(), director = this)
}

private fun Genre?.characterWork(): String = when (this) {
    Genre.ACTION -> "in physically demanding roles"
    Genre.COMEDY -> "with fast dialogue and ensemble timing"
    Genre.ROMANCE -> "in character-led romances"
    Genre.THRILLER -> "in roles that depend on suspense and restraint"
    Genre.DRAMA -> "in intimate, performance-led dramas"
    null -> "in character-focused stories"
}

private fun Genre.directingWork(): String = when (this) {
    Genre.ACTION -> "practical set pieces and tightly blocked action"
    Genre.COMEDY -> "ensemble comedy and precise timing"
    Genre.ROMANCE -> "romantic stories with an emphasis on performances"
    Genre.THRILLER -> "slow-building suspense and economical staging"
    Genre.DRAMA -> "naturalistic performances and close character work"
}

internal fun CelebrityProfile.studioFilmography(history: List<FilmResult>): List<FilmResult> =
    history.asReversed().filter { film ->
        val performer = talent
        val filmmaker = director
        when {
            performer != null -> film.credits?.leadActor == performer ||
                film.credits?.leadActress == performer || film.supportingCast.any { it.talent == performer }
            filmmaker != null -> film.credits?.director == filmmaker
            else -> false
        }
    }
