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
    internal val coLead: String? = null,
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
    ),
    TIDE_WALL(
        "Tide Wall", Genre.ACTION, 46, "A rescue diver who knows the seawall better than the emergency crew",
        "A repair team must seal a cracked seawall before the second tide reaches a neighborhood hospital.",
        setOf(Talent.STAR, Talent.VIHAN_RAYAPUDI), setOf(Talent.KIRAN_TELAGAM, Talent.ANIKA_VELURI), StoryProductionScope.AMBITIOUS,
        "A hospital engineer rerouting water from the basement",
    ),
    HILL_ROAD(
        "The Hill Road", Genre.ACTION, 28, "A courier protecting the only witness to a collapsed road project",
        "A courier takes a surveyor across a mountain road closed by a series of landslides.",
        setOf(Talent.KIRAN_TELAGAM, Talent.SARATH_VELLANKI), setOf(Talent.STAR, Talent.KAVYA_PEDDANA), StoryProductionScope.STANDARD,
        "A surveyor whose maps could expose the unsafe work",
    ),
    DAYLIGHT_HANDOVER(
        "The Daylight Handover", Genre.ACTION, 36, "A relief pilot who cannot make the same landing twice",
        "A grounded pilot and a nurse improvise a daylight relay when a valley clinic runs out of medicine.",
        setOf(Talent.ANIKA_VELURI, Talent.STAR), setOf(Talent.VIHAN_RAYAPUDI, Talent.NEWCOMER), StoryProductionScope.AMBITIOUS,
        "A clinic nurse tracking limited supplies over radio",
    ),
    TWENTY_LAPS(
        "Twenty Laps", Genre.ACTION, 22, "A former rider training one last community race team",
        "A mechanic and three first-time riders have a single night to rescue a sinking community race track.",
        setOf(Talent.SARATH_VELLANKI, Talent.VIHAN_RAYAPUDI), setOf(Talent.STAR, Talent.DEV_MARLAPUDI), StoryProductionScope.STANDARD,
        "A cautious newcomer racing to prove the club should stay open",
    ),
    PAPER_MAYOR(
        "The Paper Mayor", Genre.COMEDY, 14, "A municipal clerk whose harmless joke becomes a campaign promise",
        "A printer accidentally distributes the city hall mascot's campaign manifesto before a neighborhood election.",
        setOf(Talent.NAVEEN_CHERUVU, Talent.ESTABLISHED), setOf(Talent.DEV_MARLAPUDI, Talent.NEWCOMER), StoryProductionScope.LEAN,
        "A local journalist who wants the fake candidate to answer real questions",
    ),
    DISPLAY_ONLY(
        "For Display Only", Genre.COMEDY, 17, "A window dresser who keeps fixing other people's shop displays",
        "Competing store owners blame each other when all their mannequins appear in the same contest entry.",
        setOf(Talent.DEV_MARLAPUDI, Talent.SIRI_KOTAGIRI), setOf(Talent.NAVEEN_CHERUVU, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A shop owner who secretly wants the accidental entry to win",
    ),
    HALF_TIME_HOST(
        "The Half-Time Host", Genre.COMEDY, 31, "A shy announcer drafted to entertain a restive crowd",
        "A substitute stadium host turns a delayed match into a neighborhood talent show without permission.",
        setOf(Talent.DEV_MARLAPUDI, Talent.SARATH_VELLANKI), setOf(Talent.ESTABLISHED, Talent.SIRI_KOTAGIRI), StoryProductionScope.STANDARD,
        "A teenager trying to get their reluctant band on the field",
    ),
    CIVIC_FOUNTAIN(
        "The Civic Fountain", Genre.COMEDY, 20, "A repair technician whose quick fix splashes a visiting delegation",
        "Three contractors compete to explain why a restored fountain now sprays only when its dedication speech begins.",
        setOf(Talent.ESTABLISHED, Talent.NAVEEN_CHERUVU), setOf(Talent.NEWCOMER, Talent.SIRI_KOTAGIRI), StoryProductionScope.STANDARD,
        "A local guide unexpectedly responsible for keeping the delegation dry",
    ),
    POSTCARD_ARCHIVE(
        "The Postcard Archive", Genre.ROMANCE, 19, "An archivist deciding whether to return a private collection",
        "Unsent postcards help two adult strangers piece together the story of a neighborhood library before it moves.",
        setOf(Talent.MEERA_VANAM, Talent.ANIKA_VELURI), setOf(Talent.ESTABLISHED, Talent.NISHANTH_NEREDU), StoryProductionScope.LEAN,
        "A librarian whose family wrote several of the postcards",
    ),
    ACROSS_THE_TERRACE(
        "Across the Terrace", Genre.ROMANCE, 24, "A tenant arranging a move before saying what they mean",
        "Two neighbors sharing a rooftop garden decide what to save when their buildings are sold.",
        setOf(Talent.ANIKA_VELURI, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.TARUN_VUDATA), StoryProductionScope.LEAN,
        "A gardener who can only keep the plants by moving too",
    ),
    THE_BLUE_TICKET(
        "The Blue Ticket", Genre.ROMANCE, 31, "A museum assistant who keeps giving away the last admission",
        "Two independent artists use an unclaimed museum ticket as a promise to visit the same exhibit each year.",
        setOf(Talent.NISHANTH_NEREDU, Talent.ANIKA_VELURI), setOf(Talent.ESTABLISHED, Talent.KAVYA_PEDDANA), StoryProductionScope.STANDARD,
        "An illustrator afraid to say which of the meetings is the last",
    ),
    SWITCHBOARD_SONG(
        "Switchboard Song", Genre.ROMANCE, 26, "A hotel operator planning a first public performance",
        "An operator and a closing-night guest keep meeting over increasingly elaborate messages for the hotel pianist.",
        setOf(Talent.TARUN_VUDATA, Talent.ANIKA_VELURI), setOf(Talent.MEERA_VANAM, Talent.NEWCOMER), StoryProductionScope.STANDARD,
        "A musician who has one evening to finish a commission",
    ),
    KEEPER_OF_KEYS(
        "Keeper of the Keys", Genre.THRILLER, 29, "A caretaker whose keys open a room missing from the plans",
        "A building caretaker traces a series of unlogged late-night maintenance calls to a room the landlord denies exists.",
        setOf(Talent.MEERA_VANAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.KIRAN_TELAGAM, Talent.KAVYA_PEDDANA), StoryProductionScope.STANDARD,
        "An insurance surveyor withholding a photograph of the missing room",
    ),
    WEIGHT_OF_SILENCE(
        "The Weight of Silence", Genre.THRILLER, 22, "A translator who notices a witness has rehearsed the wrong answer",
        "A court translator compares two official recordings and discovers the testimony has been subtly reordered.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MEERA_VANAM), setOf(Talent.MADHAV_KARAMSETTI, Talent.ANIKA_VELURI), StoryProductionScope.LEAN,
        "A law clerk who was present for the first recording",
    ),
    SPARE_ROOM_THIRTEEN(
        "Spare Room Thirteen", Genre.THRILLER, 39, "A stage manager tracking an impossible rehearsal booking",
        "An empty rehearsal room appears on a theater's footage as a mirror of events happening elsewhere in the building.",
        setOf(Talent.KAVYA_PEDDANA, Talent.MADHAV_KARAMSETTI), setOf(Talent.KIRAN_TELAGAM, Talent.STAR), StoryProductionScope.AMBITIOUS,
        "A projectionist certain the auditorium footage came from next week",
    ),
    QUIET_LIFT(
        "The Quiet Lift", Genre.THRILLER, 27, "A lift engineer whose inspections keep vanishing from the logs",
        "An elevator engineer witnesses a late-night removal and has one shift to recover evidence before new residents move in.",
        setOf(Talent.KIRAN_TELAGAM, Talent.KAVYA_PEDDANA), setOf(Talent.MEERA_VANAM, Talent.VIHAN_RAYAPUDI), StoryProductionScope.STANDARD,
        "A security guard trying to recover a week of deleted calls",
    ),
    CINEMA_SEAT(
        "Seat C12", Genre.DRAMA, 19, "A retired usher rebuilding a friendship one favor at a time",
        "An usher and a cinema owner try to return the letters they find inside the favorite seat of a regular who stopped coming.",
        setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), setOf(Talent.NAVEEN_CHERUVU, Talent.ANIKA_VELURI), StoryProductionScope.LEAN,
        "A cinema owner deciding whether to close an unprofitable weekday show",
    ),
    WEAVERS_LEDGER(
        "The Weaver's Ledger", Genre.DRAMA, 28, "A bookkeeper protecting a cooperative from sale",
        "A weaving cooperative works through a family debt while preparing its first independent exhibition.",
        setOf(Talent.MEERA_VANAM, Talent.ANIKA_VELURI), setOf(Talent.ESTABLISHED, Talent.NEWCOMER), StoryProductionScope.STANDARD,
        "A former apprentice returning with a new business plan",
    ),
    NIGHT_STUDENTS(
        "Night Students", Genre.DRAMA, 16, "A bus driver who joins the class they normally drive home",
        "A group of adult students tries to keep its night classes open when its volunteer teacher moves away.",
        setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), setOf(Talent.NAVEEN_CHERUVU, Talent.ESTABLISHED), StoryProductionScope.LEAN,
        "An adult student keeping the class together during a strike",
    ),
    AFTER_THE_MARKET(
        "After the Market Closes", Genre.DRAMA, 25, "A vegetable seller trying to pass on a trade without imposing it",
        "A seller spends the last week at an open-air market teaching their nephew why the stalls matter to the neighborhood.",
        setOf(Talent.NEWCOMER, Talent.NAVEEN_CHERUVU), setOf(Talent.MEERA_VANAM, Talent.ESTABLISHED), StoryProductionScope.STANDARD,
        "A young apprentice deciding whether the new covered market is worth the move",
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
