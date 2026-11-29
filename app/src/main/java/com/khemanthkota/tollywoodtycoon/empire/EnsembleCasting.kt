package com.khemanthkota.tollywoodtycoon.empire

enum class SupportingRole(val label: String, private val feePercent: Int, private val appealDivisor: Int) {
    CO_LEAD("Second lead", 55, 10),
    SUPPORTING("Supporting role", 35, 14);

    fun feeFor(fullFee: Int): Int = (fullFee * feePercent + 99) / 100

    fun audienceAppeal(talent: Talent): Int = talent.appeal / appealDivisor
}

data class SupportingCastMember(val role: SupportingRole, val talent: Talent, val feeLakh: Int) {
    init { require(feeLakh in role.feeFor(talent.fee)..role.feeFor(talent.fee * 2)) }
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

internal fun supportingCharacter(role: SupportingRole, genre: Genre, script: StoryScript?): SupportingCharacter =
    when (script) {
        StoryScript.LAST_CONVOY -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("A field medic trying to keep the convoy together", Genre.DRAMA)
            SupportingRole.SUPPORTING -> SupportingCharacter("A scout who knows the flooded roads", Genre.ACTION)
        }
        StoryScript.THIRD_FLOOR -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("A committee treasurer who suspects a petty theft", Genre.COMEDY)
            SupportingRole.SUPPORTING -> SupportingCharacter("A caretaker protecting a neighbor's secret", Genre.THRILLER)
        }
        StoryScript.RETURN_TICKET -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("The former bandmate who never left home", Genre.ROMANCE)
            SupportingRole.SUPPORTING -> SupportingCharacter("A station vendor who knew both musicians before touring", Genre.COMEDY)
        }
        StoryScript.SIGNAL_ROOM -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("An engineer who may have heard the same warning", Genre.THRILLER)
            SupportingRole.SUPPORTING -> SupportingCharacter("A line supervisor racing to shut down the station", Genre.ACTION)
        }
        StoryScript.RIVER_HOUSE -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("A sibling who wants to sell the remaining land", Genre.DRAMA)
            SupportingRole.SUPPORTING -> SupportingCharacter("A surveyor carrying a promise from the family", Genre.ROMANCE)
        }
        null -> when (role) {
            SupportingRole.CO_LEAD -> SupportingCharacter("A second viewpoint on the lead's story", genre)
            SupportingRole.SUPPORTING -> SupportingCharacter("A character who complicates the lead's immediate goal", genre)
        }
    }

internal fun quoteSupportingCast(role: SupportingRole, talent: Talent, career: Career, day: Int): SupportingCastMember {
    val competingOffer = StudioEvents.rivalBid(career.rivals, talent, day, career.seed)
    return SupportingCastMember(role, talent, role.feeFor(maxOf(talent.fee, competingOffer)))
}
