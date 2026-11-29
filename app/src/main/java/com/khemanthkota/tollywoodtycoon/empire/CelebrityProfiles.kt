package com.khemanthkota.tollywoodtycoon.empire

internal data class CelebrityProfile(
    val name: String,
    val role: String,
    val fee: Int,
    val skill: Int,
    val biography: String,
    val appeal: Int? = null,
    val talent: Talent? = null
)

internal fun Talent.profile(): CelebrityProfile {
    val biography = when (this) {
        Talent.NEWCOMER -> "Aadi moved from repertory theater to film after playing a wide-eyed rookie in a regional short."
        Talent.ESTABLISHED -> "Sahiti built a loyal audience playing sharp, quick-witted leads in family comedies and romantic dramas."
        Talent.STAR -> "Rayan broke through as a stunt performer and now headlines large-scale action films."
        Talent.ANIKA_VELURI -> "Anika trained in dance and stage movement before earning praise for an understated festival debut."
        Talent.DEV_MARLAPUDI -> "Dev made a name in touring comedy before taking his first screen role in a college ensemble."
        Talent.MEERA_VANAM -> "Meera's supporting work in intimate dramas caught the attention of independent casting directors."
        Talent.KIRAN_TELAGAM -> "Kiran crossed over from a successful thriller series and is looking for a theatrical lead role."
    }
    return CelebrityProfile(
        name = displayName,
        role = when (this) {
            Talent.ESTABLISHED, Talent.ANIKA_VELURI, Talent.MEERA_VANAM -> "Lead actress"
            else -> "Lead actor"
        },
        fee = fee,
        skill = skill,
        biography = biography,
        appeal = appeal,
        talent = this
    )
}

internal fun Director.profile(): CelebrityProfile {
    val biography = when (this) {
        Director.DEBUT -> "Leela directed award-winning short films before moving into features. Her work favors natural performances and practical locations."
        Director.EXPERIENCED -> "Rohan came up through editing and is known for brisk ensemble stories and carefully planned shoots."
        Director.PREMIUM -> "Veda built her reputation on ambitious theatrical releases, bringing complex action and character drama into the same film."
    }
    return CelebrityProfile(displayName, "Director", fee, skill, biography)
}
