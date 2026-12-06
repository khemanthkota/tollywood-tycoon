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

internal fun CelebrityProfile.ageAt(gameDay: Int): Int =
    talent?.ageAt(gameDay) ?: director?.ageAt(gameDay) ?: 22 + careerYear(gameDay)

internal fun Talent.ageAt(gameDay: Int): Int = ageInCareerYear(careerYear(gameDay))

internal fun Talent.ageInCareerYear(year: Int): Int {
    val startingAge = when (this) {
        Talent.NAVEEN_CHERUVU -> 27
        Talent.AMAR_KORLAKUNTA -> 29
        Talent.TARUN_VUDATA -> 28
        Talent.NISHANTH_NEREDU -> 26
        Talent.GAUTAM_SIRIGIRI -> 32
        Talent.NIKHIL_JALLURI -> 33
        Talent.PARTHIV_ALAPATI -> 28
        Talent.HARSHA_JADAPALLI -> 32
        Talent.KARTHIK_YARABATI -> 30
        Talent.ANIRUDH_TALASILA -> 27
        Talent.KEERTHI_POLAKI -> 26
        Talent.TARA_KAKINADA -> 30
        Talent.MANASA_TALAPULA -> 32
        Talent.NILA_PERAVALI -> 37
        Talent.LASYA_PONNURU -> 33
        Talent.EESHA_DATTALA -> 28
        Talent.RAVI_ANGARAJU -> 29
        Talent.DHEERAJ_VENIGALLA -> 27
        Talent.ISHAAN_BODAPATI -> 26
        Talent.AVANI_MANEPALLI -> 24
        Talent.SIRI_KOTAGIRI -> 26
        Talent.IRA_PASUMARTI -> 29
        Talent.DIVYA_RAVURI -> 30
        Talent.MALINI_DANTULURI -> 29
        Talent.MAYA_CHAGANTI -> 33
        Talent.AAROHI_DODDA -> 27
        Talent.ISHITA_YANAMANDRA -> 32
        Talent.SANJANA_KOLAKALURI -> 35
        Talent.STAR -> 49
        else -> when {
            debutYear == 0 && requiredFilms > 0 && Math.floorMod(displayName.hashCode(), 7) == 0 ->
                60 + Math.floorMod(displayName.hashCode(), 5)
            debutYear > 0 && Math.floorMod(displayName.hashCode(), 5) == 0 ->
                39 + Math.floorMod(displayName.hashCode(), 8)
            else -> 22 + Math.floorMod(displayName.hashCode(), 13)
        }
    }
    return startingAge + (year - debutYear).coerceAtLeast(0)
}

internal fun Director.ageAt(gameDay: Int): Int = ageInCareerYear(careerYear(gameDay))

internal fun Director.ageInCareerYear(year: Int): Int = when (this) {
    Director.KIRAN_SUDDALA -> 34
    Director.NAVYA_GAJULA -> 35
    Director.KALYAN_APPIKONDA -> 40
    Director.POOJA_BARRAM -> 36
    Director.SURESH_KURAPATI -> 39
    Director.DEVI_KATAKAM -> 32
    Director.GIRI_RAMANENI -> 33
    Director.SUJATA_MUTYALA -> 35
    else -> 30 + Math.floorMod(displayName.hashCode(), 13)
} + (year - debutYear).coerceAtLeast(0)

internal fun Talent.profile(): CelebrityProfile {
    val biography = when (this) {
        Talent.NEWCOMER -> "Aadi moved from repertory theater to film after playing a wide-eyed rookie in a regional short."
        Talent.ESTABLISHED -> "Sahiti built a loyal audience playing sharp, quick-witted leads in family comedies and romantic dramas."
        Talent.STAR -> "Rayan broke through as a stunt performer and now headlines large-scale action films."
        Talent.ANIKA_VELURI -> "Anika trained in dance and stage movement before earning praise for an understated festival debut."
        Talent.DEV_MARLAPUDI -> "Dev made a name in touring comedy before taking his first screen role in a college ensemble."
        Talent.MEERA_VANAM -> "Meera's supporting work in intimate dramas caught the attention of independent casting directors."
        Talent.KIRAN_TELAGAM -> "Kiran crossed over from a successful thriller series and is looking for a theatrical lead role."
        Talent.KEERTHI_POLAKI -> "Keerthi wrote a comedy for a college troupe and was cast when the lead dropped out."
        Talent.TARA_KAKINADA -> "Tara learned action choreography as a stunt assistant before taking a romantic supporting role."
        Talent.MANASA_TALAPULA -> "Manasa spent three seasons touring with a regional theatre company and likes working from table reads."
        Talent.NILA_PERAVALI -> "Nila worked as a dance captain and specializes in physical scenes that have to match across several takes."
        Talent.LASYA_PONNURU -> "Lasya played a family mediator in an independent drama before taking roles on larger productions."
        Talent.EESHA_DATTALA -> "Eesha did field reporting before turning to cinema. She likes thrillers built around small clues and practical locations."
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


internal fun Save.celebrityAvailability(profile: CelebrityProfile, market: GenerationalRoster): String {
    val talent = profile.talent
    val director = profile.director
    val active = pending?.takeIf { production ->
        stage < 3 && ((talent != null && talent in production.plan.castMembers) ||
            (director != null && director == production.plan.director))
    }?.plan?.title
    val parked = talent?.let(slots::bookedProduction) ?: director?.let(slots::bookedProduction)
    val booking = active ?: parked?.production?.plan?.title
    if (booking != null) return "Booked for $booking"

    val requiredFilms = talent?.requiredFilms ?: director?.requiredFilms ?: 0
    val debutYear = talent?.debutYear ?: director?.debutYear ?: 0
    if (debutYear > careerYear(gameDay)) return "Debuts in ${2026 + debutYear}"
    val specialAppearance = talent?.let { it in market.specialAppearances } == true
    val activeTalent = talent?.let { it in market.performers } == true
    val activeDirector = director?.let { it in market.directors } == true
    if (!activeTalent && !activeDirector && !specialAppearance) return "Outside the active casting market"
    if (requiredFilms > career.completed) return "Available after $requiredFilms released films"
    if (talent != null && !talentRoster.canBrowse(talent)) return "Discover through Market scouting"
    return if (specialAppearance) "Available for special appearances" else "Available to book"
}

internal fun careerReputation(credits: List<CelebrityFilmCredit>): String {
    val recent = credits.take(5)
    return when {
        recent.count { it.verdict?.isHit == true } >= 3 -> "Recent box-office draw"
        recent.count { it.reception == "Acclaimed" } >= 2 -> "Recent critics’ favorite"
        recent.none { it.verdict != null } -> "No rated feature releases yet"
        recent.count { it.verdict != null } < 3 -> "Early public track record"
        else -> "Mixed recent results"
    }
}

internal fun firstPublicCreditYear(credits: List<CelebrityFilmCredit>): Int? =
    credits.mapNotNull { it.day }.minOrNull()?.let(::empireCalendarYear)
