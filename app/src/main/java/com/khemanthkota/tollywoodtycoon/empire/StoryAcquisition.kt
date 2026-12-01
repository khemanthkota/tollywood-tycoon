package com.khemanthkota.tollywoodtycoon.empire

enum class CharacterSuitability(val label: String, internal val qualityDelta: Int) {
    STRONG("Strong fit", 6),
    WORKABLE("Workable fit", 1),
    AGAINST_TYPE("Against type", -4),
}

enum class StoryProductionScope(val label: String, internal val quoteWeight: Int) {
    LEAN("Lean", 0), STANDARD("Standard", 1), AMBITIOUS("Ambitious", 2)
}

enum class StoryScript(
    val title: String,
    val genre: Genre,
    val fee: Int,
    val lead: String,
    val premise: String,
    private val strongFits: Set<Talent>,
    private val workableFits: Set<Talent>,
    val scope: StoryProductionScope = if (genre == Genre.ACTION || genre == Genre.THRILLER)
        StoryProductionScope.STANDARD else StoryProductionScope.LEAN,
) {
    LAST_CONVOY(
        "The Last Convoy", Genre.ACTION, 32, "A veteran driver hiding an old injury",
        "A stranded relief convoy has one night to reach a flooded town.",
        setOf(Talent.STAR, Talent.KIRAN_TELAGAM), setOf(Talent.NEWCOMER, Talent.ANIKA_VELURI),
        StoryProductionScope.AMBITIOUS,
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
    ),
    NIGHT_FERRY(
        "Night Ferry", Genre.ACTION, 26, "A deckhand rebuilding a reputation after a failed rescue",
        "An overloaded ferry loses power as a squall drives it toward a decommissioned bridge.",
        setOf(Talent.KIRAN_TELAGAM, Talent.VIHAN_RAYAPUDI), setOf(Talent.NEWCOMER, Talent.ANIKA_VELURI), StoryProductionScope.STANDARD,
    ),
    QUARRY_SHIFT(
        "The Quarry Shift", Genre.ACTION, 41, "A mine inspector protecting a crew that blames them",
        "An inspector leads trapped workers across a quarry before a controlled blast deadline.",
        setOf(Talent.STAR, Talent.AMAR_KORLAKUNTA), setOf(Talent.SARATH_VELLANKI, Talent.DEV_MARLAPUDI), StoryProductionScope.AMBITIOUS,
    ),
    FINISH_LINE(
        "Finish Line at Dawn", Genre.ACTION, 19, "A mechanic who agrees to finish a rival's last race",
        "Two rival workshops combine parts overnight to enter a hill climb with a damaged car.",
        setOf(Talent.VIHAN_RAYAPUDI, Talent.SARATH_VELLANKI), setOf(Talent.STAR, Talent.KIRAN_TELAGAM), StoryProductionScope.STANDARD,
    ),
    FLOODED_STATION(
        "Flooded Station", Genre.ACTION, 38, "A junior dispatcher trying to prove the warning is real",
        "A dispatcher and a volunteer crew have one monsoon night to clear a railway station trapped below rising water.",
        setOf(Talent.STAR, Talent.KAVYA_PEDDANA), setOf(Talent.KIRAN_TELAGAM, Talent.NEWCOMER), StoryProductionScope.AMBITIOUS,
    ),
    GATE_OPEN(
        "Keep the Gate Open", Genre.ACTION, 27, "A stadium marshal forced into an unexpected leadership role",
        "A crowd-control marshal turns a derelict training ground into a safe exit when a stadium's main gate jams.",
        setOf(Talent.SARATH_VELLANKI, Talent.VIHAN_RAYAPUDI), setOf(Talent.STAR, Talent.KAVYA_PEDDANA), StoryProductionScope.STANDARD,
    ),
    DOUBLE_BOOKING(
        "Double Booking", Genre.COMEDY, 16, "An event planner hiding a cancellation from two families",
        "A missing deposit forces two wedding rehearsals into the same narrow community hall.",
        setOf(Talent.DEV_MARLAPUDI, Talent.ESTABLISHED), setOf(Talent.NEWCOMER, Talent.NAVEEN_CHERUVU), StoryProductionScope.LEAN,
    ),
    FREE_PARKING(
        "Free Parking", Genre.COMEDY, 13, "A security guard who improvises a second career",
        "A parking attendant becomes the unofficial judge in a market's feud over three contested spaces.",
        setOf(Talent.DEV_MARLAPUDI, Talent.NAVEEN_CHERUVU), setOf(Talent.SARATH_VELLANKI, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
    ),
    LIVE_FROM_PLATFORM(
        "Live From Platform Two", Genre.COMEDY, 23, "A novice broadcaster stranded with a dead microphone",
        "A group of delayed passengers stages a live radio variety show before an inspector arrives.",
        setOf(Talent.ESTABLISHED, Talent.SARATH_VELLANKI), setOf(Talent.NEWCOMER, Talent.DEV_MARLAPUDI), StoryProductionScope.STANDARD,
    ),
    MANGO_COMMITTEE(
        "The Mango Committee", Genre.COMEDY, 18, "A shopkeeper who turns every argument into a vote",
        "A tenants' club tries to auction a disputed mango tree before a visiting cousin claims it.",
        setOf(Talent.NAVEEN_CHERUVU, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.NEWCOMER), StoryProductionScope.LEAN,
    ),
    ONE_LAST_REHEARSAL(
        "One Last Rehearsal", Genre.COMEDY, 25, "An exhausted substitute actor who makes the cast improvise",
        "A city play opens without its opening act, and the cast invents a substitute performance during a power cut.",
        setOf(Talent.DEV_MARLAPUDI, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.MADHAV_KARAMSETTI), StoryProductionScope.STANDARD,
    ),
    HANDWRITTEN_ROUTE(
        "The Handwritten Route", Genre.ROMANCE, 15, "A route designer reluctant to follow their own advice",
        "Two couriers keep receiving each other's handwritten errands after a neighborhood map is printed incorrectly.",
        setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), setOf(Talent.MEERA_VANAM, Talent.SIRI_KOTAGIRI), StoryProductionScope.LEAN,
    ),
    PAPER_LANTERNS(
        "Paper Lanterns", Genre.ROMANCE, 22, "A lighting apprentice weighing a move away from home",
        "An apprentice and a local photographer finish a festival installation before one of them leaves for a new job.",
        setOf(Talent.ANIKA_VELURI, Talent.TARUN_VUDATA), setOf(Talent.KIRAN_TELAGAM, Talent.SIRI_KOTAGIRI), StoryProductionScope.STANDARD,
    ),
    BORROWED_VERSE(
        "A Borrowed Verse", Genre.ROMANCE, 17, "A poetry translator who keeps missing a second chance",
        "Two former classmates unknowingly translate the same childhood poem for rival publishers.",
        setOf(Talent.MEERA_VANAM, Talent.ESTABLISHED), setOf(Talent.NEWCOMER, Talent.NISHANTH_NEREDU), StoryProductionScope.LEAN,
    ),
    LATE_SEASON(
        "Late Season Rain", Genre.ROMANCE, 29, "A weather presenter taking a break from public life",
        "A presenter and an archivist spend the dry season restoring a town's weather records before the first rains change their plans.",
        setOf(Talent.ANIKA_VELURI, Talent.NISHANTH_NEREDU), setOf(Talent.ESTABLISHED, Talent.KAVYA_PEDDANA), StoryProductionScope.STANDARD,
    ),
    ROOM_WITH_PIANO(
        "Room With a Piano", Genre.ROMANCE, 20, "A quiet accompanist afraid to perform alone",
        "An accompanist and a singer rent the same rehearsal room and have a month to decide whether to share a concert.",
        setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), setOf(Talent.TARUN_VUDATA, Talent.NEWCOMER), StoryProductionScope.LEAN,
    ),
    LAST_RECEIPT(
        "The Last Receipt", Genre.THRILLER, 18, "An auditor who notices an impossible timestamp",
        "An accountant traces a receipt printed after a factory closed and realizes it is still generating orders.",
        setOf(Talent.MEERA_VANAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.KIRAN_TELAGAM, Talent.NEWCOMER), StoryProductionScope.LEAN,
    ),
    FIVE_MINUTES_EARLY(
        "Five Minutes Early", Genre.THRILLER, 25, "A shift supervisor whose clock disagrees with every witness",
        "A security log shows the same visitor entering a museum on three dates when the museum was closed.",
        setOf(Talent.KIRAN_TELAGAM, Talent.KAVYA_PEDDANA), setOf(Talent.MEERA_VANAM, Talent.ANIKA_VELURI), StoryProductionScope.STANDARD,
    ),
    THIRTEENTH_CAMERA(
        "The Thirteenth Camera", Genre.THRILLER, 39, "An editor whose source footage keeps changing",
        "A film editor detects a recording from a camera never rented for the shoot and searches for the missing operator.",
        setOf(Talent.MADHAV_KARAMSETTI, Talent.KIRAN_TELAGAM), setOf(Talent.KAVYA_PEDDANA, Talent.STAR), StoryProductionScope.AMBITIOUS,
    ),
    RETURN_TO_SENDER(
        "Return to Sender", Genre.THRILLER, 24, "A sorting clerk who follows a delivery no one should accept",
        "An identical parcel arrives each week with an enclosed photograph predicting a different street closure.",
        setOf(Talent.MEERA_VANAM, Talent.KAVYA_PEDDANA), setOf(Talent.KIRAN_TELAGAM, Talent.DEV_MARLAPUDI), StoryProductionScope.STANDARD,
    ),
    OPEN_CHANNEL(
        "Open Channel", Genre.THRILLER, 31, "A retired technician rebuilding trust in their memory",
        "Two amateur radio operators realize a neighborhood broadcast is repeating private conversations a day in advance.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.MEERA_VANAM, Talent.STAR), StoryProductionScope.STANDARD,
    ),
    SHARED_MEAL(
        "The Shared Meal", Genre.DRAMA, 12, "A cook inheriting a kitchen and an old family dispute",
        "Three siblings try to keep a community kitchen open through their first holiday without their father.",
        setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), setOf(Talent.ESTABLISHED, Talent.ANIKA_VELURI), StoryProductionScope.LEAN,
    ),
    SECOND_LEDGER(
        "A Second Ledger", Genre.DRAMA, 22, "A bus conductor learning why a parent kept secret records",
        "A conductor inherits a notebook of unpaid passenger fares and visits the families whose names fill its pages.",
        setOf(Talent.MEERA_VANAM, Talent.ANIKA_VELURI), setOf(Talent.NEWCOMER, Talent.KAVYA_PEDDANA), StoryProductionScope.LEAN,
    ),
    RIVER_SCHOOL(
        "The River School", Genre.DRAMA, 33, "A teacher deciding whether to close the school that raised them",
        "A village class spends its last term securing a ferry route to a new school while quietly resisting the move.",
        setOf(Talent.NEWCOMER, Talent.ANIKA_VELURI), setOf(Talent.MEERA_VANAM, Talent.SIRI_KOTAGIRI), StoryProductionScope.STANDARD,
    ),
    THREE_MILE_WALK(
        "Three Miles to the Mill", Genre.DRAMA, 26, "A worker helping an injured colleague return to a shrinking industry",
        "Two former mill workers decide whether to join a new cooperative or leave the town entirely.",
        setOf(Talent.MEERA_VANAM, Talent.NAVEEN_CHERUVU), setOf(Talent.NEWCOMER, Talent.ESTABLISHED), StoryProductionScope.STANDARD,
    ),
    MOSTLY_SUNNY(
        "Mostly Sunny", Genre.DRAMA, 18, "A theater owner hearing an old friend's story for the first time",
        "A once-busy single-screen cinema survives its closing week by playing free home movies from neighborhood families.",
        setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), StoryProductionScope.LEAN,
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
    if (!StoryMarketplace.isOffered(script, gameDay)) return null
    val updatedLibrary = storyLibrary.acquire(script, minOf(spendableCash, career.cash.toLong())) ?: return null
    return copy(
        career = career.copy(cash = career.cash - script.fee),
        accounts = accounts.record(-script.fee.toLong()),
        storyLibrary = updatedLibrary,
    )
}
