package com.khemanthkota.tollywoodtycoon.empire

enum class CharacterSuitability(val label: String, internal val qualityDelta: Int) {
    STRONG("Strong fit", 6),
    WORKABLE("Workable fit", 1),
    AGAINST_TYPE("Against type", -4),
}

enum class StoryScript(
    val title: String,
    val genre: Genre,
    val fee: Int,
    val lead: String,
    val premise: String,
    private val strongFits: Set<Talent>,
    private val workableFits: Set<Talent>,
) {
    LAST_CONVOY(
        "The Last Convoy", Genre.ACTION, 32, "A veteran driver hiding an old injury",
        "A stranded relief convoy has one night to reach a flooded town.",
        setOf(Talent.STAR, Talent.KIRAN_TELAGAM), setOf(Talent.NEWCOMER, Talent.ANIKA_VELURI),
    ),
    THIRD_FLOOR(
        "Third Floor Only", Genre.COMEDY, 20, "A fast-talking tenant who wants to quit the residents' committee",
        "A missing lift key sends an apartment committee on a frantic election-day search.",
        setOf(Talent.ESTABLISHED, Talent.DEV_MARLAPUDI), setOf(Talent.NEWCOMER, Talent.MEERA_VANAM),
    ),
    RETURN_TICKET(
        "Return Ticket", Genre.ROMANCE, 22, "A guarded touring musician returning home",
        "Two former bandmates share the last train home before deciding whether to record together again.",
        setOf(Talent.ESTABLISHED, Talent.ANIKA_VELURI), setOf(Talent.MEERA_VANAM, Talent.KIRAN_TELAGAM),
    ),
    SIGNAL_ROOM(
        "The Signal Room", Genre.THRILLER, 26, "A night operator whose account no one believes",
        "An operator hears a warning on a disconnected line and has one shift to trace it.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MEERA_VANAM), setOf(Talent.ANIKA_VELURI, Talent.STAR),
    ),
    RIVER_HOUSE(
        "The River House", Genre.DRAMA, 18, "A reserved heir trying to keep a family together",
        "Three siblings have a weekend to decide what to do with a house lost to the river.",
        setOf(Talent.MEERA_VANAM, Talent.ANIKA_VELURI), setOf(Talent.ESTABLISHED, Talent.NEWCOMER),
    );

    fun suitability(talent: Talent): CharacterSuitability = when {
        talent in strongFits || talent.specialty == genre -> CharacterSuitability.STRONG
        talent in workableFits || talent.secondarySpecialty == genre -> CharacterSuitability.WORKABLE
        else -> CharacterSuitability.AGAINST_TYPE
    }

    internal companion object {
        fun fromSave(id: String): StoryScript? = entries.firstOrNull { it.name == id }
    }
}

internal data class StoryLibrary(val owned: Set<StoryScript> = emptySet()) {
    fun acquire(script: StoryScript, spendableCash: Long): StoryLibrary? =
        if (script in owned || spendableCash < script.fee) null else copy(owned = owned + script)
}

internal fun Save.acquireStory(script: StoryScript, spendableCash: Long): Save? {
    val updatedLibrary = storyLibrary.acquire(script, minOf(spendableCash, career.cash.toLong())) ?: return null
    return copy(
        career = career.copy(cash = career.cash - script.fee),
        accounts = accounts.record(-script.fee.toLong()),
        storyLibrary = updatedLibrary,
    )
}
