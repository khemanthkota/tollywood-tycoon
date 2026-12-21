package com.khemanthkota.tollywoodtycoon.empire

enum class SupportingRole(val label: String, private val feePercent: Int, private val appealDivisor: Int) {
    CO_LEAD("Second lead", 55, 10),
    SUPPORTING("Supporting role", 35, 14),
    ANTAGONIST("Antagonist", 45, 12);

    fun feeFor(fullFee: Int): Int = (fullFee * feePercent + 99) / 100

    fun audienceAppeal(talent: Talent): Int = talent.appeal / appealDivisor
}

data class SupportingCastMember(val role: SupportingRole, val talent: Talent, val feeLakh: Int, val priceBasis: Int = 0) {
    init { require(priceBasis >= 0 && feeLakh in 0..Prices.cash(talent.fee * 2,priceBasis)) }
}

internal data class SupportingCharacter(val description: String, val specialty: Genre) {
    fun suitability(talent: Talent): CharacterSuitability = when {
        talent.specialty == specialty -> CharacterSuitability.STRONG
        talent.specialty == null || talent.secondarySpecialty == specialty -> CharacterSuitability.WORKABLE
        else -> CharacterSuitability.AGAINST_TYPE
    }

    fun qualityAdjustment(talent: Talent): Int = when (suitability(talent)) {
        CharacterSuitability.STRONG -> 3
        CharacterSuitability.WORKABLE -> 1
        CharacterSuitability.AGAINST_TYPE -> -2
    }
}

internal fun supportingCharacter(role: SupportingRole, genre: Genre, script: StoryScript?, original: OriginalStoryBrief? = null): SupportingCharacter? =
    (script?.detail ?: original)?.let { story ->
        val index = role.storyIndex
        SupportingCharacter(story.roles[index], genre)
    } ?: when (script) {
        StoryScript.LAST_CONVOY -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("A field medic trying to keep the convoy together", Genre.DRAMA)
            SupportingRole.SUPPORTING -> SupportingCharacter("A scout who knows the flooded roads", Genre.ACTION)
            SupportingRole.ANTAGONIST -> SupportingCharacter("A road contractor hiding the cause of the flooding", Genre.THRILLER)
        }
        StoryScript.THIRD_FLOOR -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("A committee treasurer who suspects a petty theft", Genre.COMEDY)
            SupportingRole.SUPPORTING -> SupportingCharacter("A caretaker protecting a neighbor's secret", Genre.THRILLER)
            SupportingRole.ANTAGONIST -> SupportingCharacter("A rival candidate who wants to control the building", Genre.COMEDY)
        }
        StoryScript.RETURN_TICKET -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("The former bandmate who never left home", Genre.ROMANCE)
            SupportingRole.SUPPORTING -> SupportingCharacter("A station vendor who knew both musicians before touring", Genre.COMEDY)
            SupportingRole.ANTAGONIST -> null
        }
        StoryScript.SIGNAL_ROOM -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("An engineer who may have heard the same warning", Genre.THRILLER)
            SupportingRole.SUPPORTING -> SupportingCharacter("A line supervisor racing to shut down the station", Genre.ACTION)
            SupportingRole.ANTAGONIST -> SupportingCharacter("A station executive trying to suppress the warning", Genre.THRILLER)
        }
        StoryScript.RIVER_HOUSE -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("A sibling who wants to sell the remaining land", Genre.DRAMA)
            SupportingRole.SUPPORTING -> SupportingCharacter("A surveyor carrying a promise from the family", Genre.ROMANCE)
            SupportingRole.ANTAGONIST -> SupportingCharacter("A land buyer pressing the siblings to sell", Genre.DRAMA)
        }
        else -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter(script?.coLead ?: "A second viewpoint on the lead's story", genre)
            SupportingRole.SUPPORTING -> SupportingCharacter("A character who complicates the lead's immediate goal", genre)
            SupportingRole.ANTAGONIST -> when (genre) {
                Genre.ACTION, Genre.THRILLER, Genre.DRAMA -> SupportingCharacter("An opponent whose goal conflicts with the lead's", genre)
                Genre.COMEDY, Genre.ROMANCE -> null
            }
        }
    }

internal fun quoteSupportingCast(role: SupportingRole, talent: Talent, career: Career, day: Int): SupportingCastMember {
    val competingOffer = StudioEvents.rivalBid(career.rivals, talent, day, career.seed)
    return SupportingCastMember(role, talent, role.feeFor(maxOf(talent.fee, competingOffer)))
}

internal data class TalentRemuneration(
    val careerFee: Int,
    val rivalPremium: Int,
    val comeback: Boolean,
) {
    val total: Int get() = careerFee + rivalPremium
}

internal fun talentRemuneration(
    talent: Talent,
    stage: TalentCareerStage,
    form: Int,
    rivalBid: Int,
): TalentRemuneration {
    val careerRate = when (stage) {
        TalentCareerStage.EMERGING, TalentCareerStage.ESTABLISHED -> 100
        TalentCareerStage.MATURE -> 92
        TalentCareerStage.SENIOR -> 78
        TalentCareerStage.RETIRED -> 65
    }
    val adjusted = (talent.fee * (careerRate + form.coerceIn(-3, 3) * 3) + 50) / 100
    val rivalDemand = (rivalBid - talent.fee).coerceIn(0, talent.fee)
    val premium = (adjusted * rivalDemand + talent.fee / 2) / talent.fee
    return TalentRemuneration(
        adjusted,
        premium.coerceAtMost(talent.fee * 2 - adjusted),
        stage == TalentCareerStage.MATURE || stage == TalentCareerStage.SENIOR,
    )
}

internal fun Save.leadRemuneration(talent: Talent, form: Int = talentCareerForm(talent)): TalentRemuneration =
    talentRemuneration(talent, careerStage(talent, gameDay, rosterSeed, form), form,
        StudioEvents.rivalBid(career.rivals, talent, gameDay, career.seed))

internal fun supportingRemuneration(role: SupportingRole, talent: Talent, quote: TalentRemuneration, form: Int, lastLeadFee: Int? = null): SupportingCastMember {
    val rate = when (role) {
        SupportingRole.CO_LEAD -> 55
        SupportingRole.SUPPORTING -> 26
        SupportingRole.ANTAGONIST -> if (form >= 3) 39 else 32
    }
    val benchmark = if (role == SupportingRole.CO_LEAD) quote.total else lastLeadFee ?: quote.total
    val estimated = ((benchmark.toLong() * rate + 99) / 100).toInt()
    val fee = if (rate <= 33) estimated.coerceAtMost(benchmark / 3) else estimated
    return SupportingCastMember(role, talent, fee)
}

internal fun Save.quoteSupportingCast(role: SupportingRole, talent: Talent): SupportingCastMember {
    val form = talentCareerForm(talent)
    val quote = supportingRemuneration(role, talent, leadRemuneration(talent, form), form, leadFeeInBaseYear(talent))
    if (!marketEconomy) return quote
    // The legacy one-third ceiling rounds a positive fee below 3K CC down to zero.
    // Apply the quote-year index once, respecting the saved contract's existing price range.
    val basis = Prices.basis(gameDay)
    return quote.copy(feeLakh=Prices.cash(quote.feeLakh.coerceAtLeast(1),basis),priceBasis=basis)
}

internal const val CHEMISTRY_TEST_COST = 6

internal enum class PairChemistry(val label: String, val quality: Int) {
    STRONG("Strong chemistry", 3),
    STEADY("Steady chemistry", 1),
    STRAINED("Strained chemistry", -1);

    // A planned screen test doubles as a rehearsal for the pairing.
    val rehearsedQuality get() = quality + 1
}

internal fun castChemistry(lead: Talent, coLead: Talent, genre: Genre, script: StoryScript?, original: OriginalStoryBrief? = null): PairChemistry {
    val character = requireNotNull(supportingCharacter(SupportingRole.CO_LEAD, genre, script, original))
    val fit = character.suitability(coLead)
    return when {
        fit == CharacterSuitability.AGAINST_TYPE -> PairChemistry.STRAINED
        fit == CharacterSuitability.STRONG && (lead.skill + coLead.skill >= 145 || lead.specialty == genre) ->
            PairChemistry.STRONG
        else -> PairChemistry.STEADY
    }
}

internal fun directorCastingRecommendation(
    character: SupportingCharacter,
    director: Director,
    candidates: List<SupportingCastMember>,
    feeLimit: Int
): SupportingCastMember? = candidates
    .filter { it.feeLakh <= feeLimit }
    .maxWithOrNull(compareBy<SupportingCastMember> {
        val specialty = it.talent.specialty
        character.qualityAdjustment(it.talent) * 12 + it.talent.skill +
            (if (specialty != null && director.favors(specialty)) 6 else 0) - it.feeLakh / 3
    }.thenBy { -it.feeLakh })
