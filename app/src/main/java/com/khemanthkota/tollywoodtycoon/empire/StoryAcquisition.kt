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
    val writer: String = "Mitra Story Collective",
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
    ),
    ROPE_BRIDGE(
        "Rope Bridge", Genre.ACTION, 31, "A bridge rigger afraid to trust a rookie",
        "Repair workers race to rig a footbridge before a mountain settlement is cut off by a second slide.",
        setOf(Talent.STAR, Talent.VIHAN_RAYAPUDI), setOf(Talent.NEWCOMER, Talent.KIRAN_TELAGAM), StoryProductionScope.STANDARD,
        "An apprentice climber carrying the only anchor kit", "Vikram Enuganti",
    ),
    LAST_FLOODLIGHT(
        "The Last Floodlight", Genre.ACTION, 42, "A stadium electrician who stayed after evacuation",
        "An electrical crew converts a dark stadium into an emergency landing site during a power failure.",
        setOf(Talent.KIRAN_TELAGAM, Talent.SARATH_VELLANKI), setOf(Talent.ANIKA_VELURI, Talent.STAR), StoryProductionScope.AMBITIOUS,
        "A pilot calling out the landing path from a low cloud bank", "Nila Sudhakar",
    ),
    TRACK_SWITCH(
        "Track Switch", Genre.ACTION, 37, "A retired points operator brought back for one shift",
        "A runaway maintenance train forces a retired operator to navigate a rail yard whose signaling has failed.",
        setOf(Talent.STAR, Talent.VIHAN_RAYAPUDI), setOf(Talent.NEWCOMER, Talent.KIRAN_TELAGAM), StoryProductionScope.AMBITIOUS,
        "A new dispatcher who can see the yard only through security cameras", "Chandra Gade",
    ),
    RED_DUST_RELAY(
        "The Red Dust Relay", Genre.ACTION, 29, "A field driver who has never crossed the salt flats",
        "A racing crew gives up its final stage to relay emergency radios to a settlement lost in a dust storm.",
        setOf(Talent.KIRAN_TELAGAM, Talent.SARATH_VELLANKI), setOf(Talent.ANIKA_VELURI, Talent.STAR), StoryProductionScope.STANDARD,
        "A navigator trying to keep the relay ahead of a road closure", "Vikram Enuganti",
    ),
    LOCK_SEVEN(
        "Lock Seven", Genre.ACTION, 32, "A canal operator underestimated by the rescue crew",
        "Floodwater traps a cargo crew behind a failing canal lock, where only a manual inspection can reveal an escape route.",
        setOf(Talent.STAR, Talent.VIHAN_RAYAPUDI), setOf(Talent.NEWCOMER, Talent.KIRAN_TELAGAM), StoryProductionScope.STANDARD,
        "An engineer who designed the lock and knows why it failed", "Nila Sudhakar",
    ),
    FREEWAY_HOUR(
        "An Hour on the Freeway", Genre.ACTION, 41, "A traffic coordinator trying to reunite with their team",
        "A coordinator turns a shutdown expressway into a moving corridor to get a mobile clinic through gridlock.",
        setOf(Talent.KIRAN_TELAGAM, Talent.SARATH_VELLANKI), setOf(Talent.ANIKA_VELURI, Talent.STAR), StoryProductionScope.AMBITIOUS,
        "A delivery rider scouting closed ramps from street level", "Chandra Gade",
    ),
    WINTER_DAM(
        "The Winter Dam", Genre.ACTION, 49, "A dam surveyor returning to the site of a family accident",
        "A surveyor and a repair team cross iced floodgates to reopen a spillway before overnight runoff reaches a village.",
        setOf(Talent.STAR, Talent.VIHAN_RAYAPUDI), setOf(Talent.NEWCOMER, Talent.KIRAN_TELAGAM), StoryProductionScope.AMBITIOUS,
        "The town engineer pushing to evacuate before anyone risks the gates", "Vikram Enuganti",
    ),
    BLUE_TOWLINE(
        "The Blue Towline", Genre.ACTION, 28, "A tug skipper trying to save a crew without losing their berth",
        "Two tugboats work through a harbor entrance to turn an empty freighter that has lost its steering.",
        setOf(Talent.KIRAN_TELAGAM, Talent.SARATH_VELLANKI), setOf(Talent.ANIKA_VELURI, Talent.STAR), StoryProductionScope.STANDARD,
        "A dock foreman protecting the workers clearing the landing", "Nila Sudhakar",
    ),
    WINDWARD_ONE(
        "Windward One", Genre.ACTION, 45, "A maintenance climber who left offshore work after an injury",
        "A turbine crew must move exposed workers across two offshore platforms before the forecast turns.",
        setOf(Talent.STAR, Talent.VIHAN_RAYAPUDI), setOf(Talent.NEWCOMER, Talent.KIRAN_TELAGAM), StoryProductionScope.AMBITIOUS,
        "A rescue diver who can reach the platform only at slack water", "Chandra Gade",
    ),
    LAST_MILE_MARKER(
        "Last Mile Marker", Genre.ACTION, 21, "A delivery cyclist with one radio and no working map",
        "A courier guides a night search along closed bike paths to bring a lost hikers' team back before dawn.",
        setOf(Talent.KIRAN_TELAGAM, Talent.SARATH_VELLANKI), setOf(Talent.ANIKA_VELURI, Talent.STAR), StoryProductionScope.LEAN,
        "A mountain volunteer tracking the missing hikers' improvised markers", "Vikram Enuganti",
    ),
    CHAIRS_FOR_EVERYONE(
        "Chairs for Everyone", Genre.COMEDY, 13, "A hall clerk who promised every club the front row",
        "Three community groups arrive at a meeting with the same seat reservation and incompatible plans for the stage.",
        setOf(Talent.ESTABLISHED, Talent.DEV_MARLAPUDI), setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A youth coach attempting to turn the seating row into a fundraiser", "Pranavi Kota",
    ),
    WRONG_PARADE(
        "The Wrong Parade", Genre.COMEDY, 27, "A bandleader who reads a route in the wrong direction",
        "A hospital brass band plays its full rehearsal through a street market when two parade maps are swapped.",
        setOf(Talent.NAVEEN_CHERUVU, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.MADHAV_KARAMSETTI), StoryProductionScope.STANDARD,
        "A fruit seller whose stall becomes the band's accidental stage", "Sathya Korrapati",
    ),
    THE_PICTURE_DAY(
        "Picture Day Again", Genre.COMEDY, 16, "A photographer who forgot one class before retiring",
        "A retired photographer helps former schoolmates gather for a belated class portrait before their old building closes.",
        setOf(Talent.ESTABLISHED, Talent.DEV_MARLAPUDI), setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A reunion organizer trying to persuade the former class rivals to stand together", "Neel Ponnuru",
    ),
    MUNICIPAL_GOAT(
        "The Municipal Goat", Genre.COMEDY, 15, "A caretaker who signs for the wrong delivery crate",
        "A city clerk must find a missing goat hired to clear a civic flower bed before the mayor names it in a speech.",
        setOf(Talent.NAVEEN_CHERUVU, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.MADHAV_KARAMSETTI), StoryProductionScope.LEAN,
        "A young farmer who knows the goat much better than the contractor", "Pranavi Kota",
    ),
    THE_FONT_VOTE(
        "The Font Vote", Genre.COMEDY, 17, "A designer fed up with choosing committee letterheads",
        "A neighborhood's request to replace one street sign becomes a campaign about the entire district's typeface.",
        setOf(Talent.ESTABLISHED, Talent.DEV_MARLAPUDI), setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A sign painter whose delivery deadline suddenly depends on a public ballot", "Sathya Korrapati",
    ),
    SILENT_KARAOKE(
        "Silent Karaoke", Genre.COMEDY, 24, "A nightclub host disguising a broken sound system",
        "A karaoke tournament continues without amplified voices when a neighboring theater files a noise complaint.",
        setOf(Talent.NAVEEN_CHERUVU, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.MADHAV_KARAMSETTI), StoryProductionScope.STANDARD,
        "A karaoke regular who treats the first silent round as a genuine competition", "Neel Ponnuru",
    ),
    RETURNED_CAKE(
        "Returned to the Baker", Genre.COMEDY, 18, "A baker who swaps two elaborate custom orders",
        "A cake designer chases identical boxes across three parties without letting the customers see what each ordered.",
        setOf(Talent.ESTABLISHED, Talent.DEV_MARLAPUDI), setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A bike courier who will deliver exactly what appears on the label", "Pranavi Kota",
    ),
    TENANT_OF_THE_MONTH(
        "Tenant of the Month", Genre.COMEDY, 16, "A building manager testing a dubious incentive",
        "Tenants campaign to win a courtesy parking space by recording increasingly unreliable evidence of their good deeds.",
        setOf(Talent.NAVEEN_CHERUVU, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.MADHAV_KARAMSETTI), StoryProductionScope.LEAN,
        "A resident trying to make sure the space goes to their elderly neighbor", "Sathya Korrapati",
    ),
    TWELVE_OPENINGS(
        "Twelve Opening Nights", Genre.COMEDY, 30, "A theater producer trying to honor every invitation",
        "A calendar error sells the same gala seats to twelve clubs and the producer plans a marathon of tiny openings.",
        setOf(Talent.ESTABLISHED, Talent.DEV_MARLAPUDI), setOf(Talent.NEWCOMER, Talent.MEERA_VANAM), StoryProductionScope.STANDARD,
        "A theater usher who improvises a welcome for each club", "Neel Ponnuru",
    ),
    FRIDGE_NOTICE(
        "The Fridge Notice", Genre.COMEDY, 14, "An office administrator who made too literal a rule",
        "A busy office gives every lost lunch an official ticket until the ticket system starts issuing contradictory verdicts.",
        setOf(Talent.NAVEEN_CHERUVU, Talent.SIRI_KOTAGIRI), setOf(Talent.ESTABLISHED, Talent.MADHAV_KARAMSETTI), StoryProductionScope.LEAN,
        "A receptionist who is keeping a second record of the real lunch swaps", "Pranavi Kota",
    ),
    BRIGHT_WINDOW(
        "The Bright Window", Genre.ROMANCE, 16, "A lamp restorer hiding a workshop move",
        "Two shopkeepers trade lights across a dark arcade while preparing for the first businesses to leave it.",
        setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), setOf(Talent.MEERA_VANAM, Talent.KIRAN_TELAGAM), StoryProductionScope.LEAN,
        "A florist trying to keep the last evening market open", "Isha Peddireddi",
    ),
    TWO_WATERCOLORS(
        "Two Watercolors", Genre.ROMANCE, 17, "An illustrator accustomed to working alone",
        "Two watercolorists sign up to paint different parts of a triptych and argue over the missing middle panel.",
        setOf(Talent.NISHANTH_NEREDU, Talent.TARUN_VUDATA), setOf(Talent.ESTABLISHED, Talent.SIRI_KOTAGIRI), StoryProductionScope.LEAN,
        "An illustrator who needs the finished triptych to fund a teaching placement", "Maya Nallapudi",
    ),
    WALKS_BEFORE_WORK(
        "Walks Before Work", Genre.ROMANCE, 18, "A breakfast cook going back to an early shift",
        "A cook and a nurse meet during dawn walks and decide whether a new work rota means their routine should change.",
        setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), setOf(Talent.MEERA_VANAM, Talent.KIRAN_TELAGAM), StoryProductionScope.LEAN,
        "A nurse arranging a schedule that leaves room for something outside work", "Aarav Kesiraju",
    ),
    SEAWARD_POST(
        "Seaward Post", Genre.ROMANCE, 25, "A letter carrier about to request a transfer",
        "A post worker and a boat host collect unsent letters from former ferry passengers before their route closes.",
        setOf(Talent.NISHANTH_NEREDU, Talent.TARUN_VUDATA), setOf(Talent.ESTABLISHED, Talent.SIRI_KOTAGIRI), StoryProductionScope.STANDARD,
        "A ferry host trying to preserve a family route in a new archive", "Isha Peddireddi",
    ),
    THE_EMPTY_PHOTOGRAPH(
        "The Empty Photograph", Genre.ROMANCE, 26, "An assistant rebuilding a set remembered from an old picture",
        "A photographer and a scenic carpenter recreate rooms from film stills to give an aging studio an exhibition.",
        setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), setOf(Talent.MEERA_VANAM, Talent.KIRAN_TELAGAM), StoryProductionScope.STANDARD,
        "A carpenter who knows who built the original sets", "Maya Nallapudi",
    ),
    WAITING_FOR_PAPERS(
        "Waiting for Papers", Genre.ROMANCE, 15, "A restaurant co-owner who always orders the same paper stock",
        "Two tenants trade tables and printers while a shared workspace slowly empties for renovation.",
        setOf(Talent.NISHANTH_NEREDU, Talent.TARUN_VUDATA), setOf(Talent.ESTABLISHED, Talent.SIRI_KOTAGIRI), StoryProductionScope.LEAN,
        "A translator trying to finish their first book before the building closes", "Aarav Kesiraju",
    ),
    ORANGE_SILK(
        "Orange Silk", Genre.ROMANCE, 29, "A costume dyer who refused to attend their own exhibition",
        "A tailor helps a costume dyer recreate an old wedding outfit and reopens a conversation they abandoned years earlier.",
        setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), setOf(Talent.MEERA_VANAM, Talent.KIRAN_TELAGAM), StoryProductionScope.STANDARD,
        "A tailor who saved several samples from the first version", "Isha Peddireddi",
    ),
    EIGHT_MEASURE_BREAK(
        "An Eight-Measure Break", Genre.ROMANCE, 23, "A rehearsal pianist who leaves before every finale",
        "Two musicians are assigned to play separate halves of a charity set and end up writing one piece together.",
        setOf(Talent.NISHANTH_NEREDU, Talent.TARUN_VUDATA), setOf(Talent.ESTABLISHED, Talent.SIRI_KOTAGIRI), StoryProductionScope.STANDARD,
        "A percussionist learning how to ask for more than a collaboration", "Maya Nallapudi",
    ),
    FOLDING_BICYCLES(
        "Folding Bicycles", Genre.ROMANCE, 18, "A bicycle mechanic expecting to close a repair stall",
        "Two neighbors share a folding bicycle through ferry repairs and realize they use it to make time for each other.",
        setOf(Talent.ANIKA_VELURI, Talent.ESTABLISHED), setOf(Talent.MEERA_VANAM, Talent.KIRAN_TELAGAM), StoryProductionScope.LEAN,
        "A junior designer who is trying to stay in the neighborhood after a move", "Aarav Kesiraju",
    ),
    CINEMA_FORECOURT(
        "The Cinema Forecourt", Genre.ROMANCE, 25, "An architect asked to redraw a familiar old cinema",
        "A projectionist joins an architect to plan a small outdoor screen before the last indoor theater in town is converted.",
        setOf(Talent.NISHANTH_NEREDU, Talent.TARUN_VUDATA), setOf(Talent.ESTABLISHED, Talent.SIRI_KOTAGIRI), StoryProductionScope.STANDARD,
        "A projectionist who knows why the forecourt means so much to its regulars", "Isha Peddireddi",
    ),
    FROZEN_METER(
        "The Frozen Meter", Genre.THRILLER, 19, "A utility inspector facing an impossible reading",
        "A meter reader finds the same reading repeated in houses emptied on different dates and traces the pattern to an off-book supply.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.STAR, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A tenant trying to report how their home was entered without forced access", "Indu Karumanchi",
    ),
    MASKING_TAPE(
        "Masking Tape", Genre.THRILLER, 24, "An art technician who finds a note under fresh paint",
        "A museum technician studies identical repairs on unrelated frames and uncovers a hidden record of loans no one signed for.",
        setOf(Talent.KAVYA_PEDDANA, Talent.MEERA_VANAM), setOf(Talent.ANIKA_VELURI, Talent.DEV_MARLAPUDI), StoryProductionScope.STANDARD,
        "A conservator deciding whether a colleague's error was intentional", "Leela Manchala",
    ),
    QUIET_SIREN(
        "The Quiet Siren", Genre.THRILLER, 28, "A harbor operator hearing a warning no one else logs",
        "A warning siren sounds exactly once each night, just before movement is reported inside a dock sealed for repairs.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.STAR, Talent.MEERA_VANAM), StoryProductionScope.STANDARD,
        "A maintenance worker who can access the signal controller without triggering it", "Ketan Veluri",
    ),
    FALSE_BOTTOM(
        "False Bottom", Genre.THRILLER, 26, "A carpenter who catches a client changing old measurements",
        "A carpenter discovers that storage drawers made for unrelated clients have identical unexplained cavities.",
        setOf(Talent.KAVYA_PEDDANA, Talent.MEERA_VANAM), setOf(Talent.ANIKA_VELURI, Talent.DEV_MARLAPUDI), StoryProductionScope.STANDARD,
        "A client who wants to recover a single receipt before an audit", "Indu Karumanchi",
    ),
    BLANK_SLIDE(
        "The Blank Slide", Genre.THRILLER, 18, "A conference technician checking an unmarked recording",
        "An audiovisual technician follows a blank slide that briefly appears in the recordings of several unrelated presentations.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.STAR, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A speaker whose supposedly deleted rehearsal reveals where the slide came from", "Leela Manchala",
    ),
    NORTH_STAIR(
        "The North Stair", Genre.THRILLER, 36, "A fire inspector who cannot reconcile an exit count",
        "A tower's floor plans disagree with its stairwell recordings after an evacuation drill and a witness goes missing.",
        setOf(Talent.KAVYA_PEDDANA, Talent.MEERA_VANAM), setOf(Talent.ANIKA_VELURI, Talent.DEV_MARLAPUDI), StoryProductionScope.AMBITIOUS,
        "A security archivist whose backup would incriminate the building owner", "Ketan Veluri",
    ),
    CHAIN_OF_CUSTODY(
        "Chain of Custody", Genre.THRILLER, 21, "A lab courier who never breaks a seal",
        "A courier's delivery sheet shows a sample returned before it was collected, drawing attention to an identical old case.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.STAR, Talent.MEERA_VANAM), StoryProductionScope.LEAN,
        "A lab analyst who recorded an original test before the duplicate was substituted", "Indu Karumanchi",
    ),
    LAST_TOLL(
        "The Last Toll", Genre.THRILLER, 30, "A tollkeeper asked to explain a transaction after closure",
        "A toll station closed for repairs logs the same vehicle on several roads at the same minute.",
        setOf(Talent.KAVYA_PEDDANA, Talent.MEERA_VANAM), setOf(Talent.ANIKA_VELURI, Talent.DEV_MARLAPUDI), StoryProductionScope.STANDARD,
        "A road engineer trying to recover camera evidence before the inspection ends", "Leela Manchala",
    ),
    COLD_RECORDING(
        "The Cold Recording", Genre.THRILLER, 39, "A documentary sound recordist tracking a changed background noise",
        "A sound recordist recognizes a street market on two tapes supposedly made decades apart and investigates who redubbed the archive.",
        setOf(Talent.KIRAN_TELAGAM, Talent.MADHAV_KARAMSETTI), setOf(Talent.STAR, Talent.MEERA_VANAM), StoryProductionScope.AMBITIOUS,
        "A local historian with access to the original unedited tapes", "Ketan Veluri",
    ),
    SHIFT_WITH_NO_NAME(
        "The Nameless Shift", Genre.THRILLER, 27, "A hospital scheduler asked to cover an unlisted roster",
        "A hospital scheduler notices the same unnamed appointment filling shifts after the staff involved have left.",
        setOf(Talent.KAVYA_PEDDANA, Talent.MEERA_VANAM), setOf(Talent.ANIKA_VELURI, Talent.DEV_MARLAPUDI), StoryProductionScope.STANDARD,
        "A porter who remembers moving equipment linked to each appointment", "Indu Karumanchi",
    ),
    LEDGER_OF_JARS(
        "A Ledger of Jars", Genre.DRAMA, 13, "A shopkeeper collecting old deposits one by one",
        "A shopkeeper returns jars left in safety before a family business closed and discovers why some customers never came back.",
        setOf(Talent.MEERA_VANAM, Talent.NEWCOMER), setOf(Talent.KIRAN_TELAGAM, Talent.ESTABLISHED), StoryProductionScope.LEAN,
        "A former assistant who remembers the names omitted from the shop ledger", "Reva Vakkalanka",
    ),
    WATERCLOCK_CLASS(
        "The Waterclock Class", Genre.DRAMA, 23, "A teacher following an unexpected adult student's ideas",
        "An evening class repairs a community clock to win permission to meet in the town hall during winter.",
        setOf(Talent.ANIKA_VELURI, Talent.NAVEEN_CHERUVU), setOf(Talent.NEWCOMER, Talent.ESTABLISHED), StoryProductionScope.STANDARD,
        "A bus mechanic helping the class rebuild the missing parts after work", "Samar Atluri",
    ),
    BLUE_WORK_SHIRT(
        "The Blue Work Shirt", Genre.DRAMA, 18, "A factory worker choosing how to mark their retirement",
        "A veteran worker negotiates the fate of a workshop uniform collection while training their replacement.",
        setOf(Talent.MEERA_VANAM, Talent.NEWCOMER), setOf(Talent.KIRAN_TELAGAM, Talent.ESTABLISHED), StoryProductionScope.LEAN,
        "A replacement worker who wants to hear the parts of the history left out of the ceremony", "Padma Adusumilli",
    ),
    RIVER_GAUGE(
        "The River Gauge", Genre.DRAMA, 28, "A volunteer forecaster deciding whether to hand over the role",
        "A village keeps a long-running handwritten flood record going after its volunteer forecaster loses their sight.",
        setOf(Talent.ANIKA_VELURI, Talent.NAVEEN_CHERUVU), setOf(Talent.NEWCOMER, Talent.ESTABLISHED), StoryProductionScope.STANDARD,
        "A boat apprentice learning why the daily gauge reading matters", "Reva Vakkalanka",
    ),
    FOURTEENTH_RECIPE(
        "The Fourteenth Recipe", Genre.DRAMA, 17, "A cook unwilling to change a recipe left by a parent",
        "A cook and a sibling attempt to reopen a food stall by misunderstanding the last instruction in their mother's recipe book.",
        setOf(Talent.MEERA_VANAM, Talent.NEWCOMER), setOf(Talent.KIRAN_TELAGAM, Talent.ESTABLISHED), StoryProductionScope.LEAN,
        "A sibling who believes the instruction was meant for both of them", "Samar Atluri",
    ),
    NEIGHBORHOOD_SEATS(
        "Neighborhood Seats", Genre.DRAMA, 25, "A carpenter invited back to inspect a familiar auditorium",
        "An old school's auditorium is salvaged seat by seat as former pupils decide which community groups receive the donations.",
        setOf(Talent.ANIKA_VELURI, Talent.NAVEEN_CHERUVU), setOf(Talent.NEWCOMER, Talent.ESTABLISHED), StoryProductionScope.STANDARD,
        "A former pupil who wants every group to have a place in the new performance space", "Padma Adusumilli",
    ),
    APPRENTICES_LAST_DAY(
        "The Apprentice's Last Day", Genre.DRAMA, 19, "A repair technician choosing whether to leave the family shop",
        "A repair apprentice works one final shift with a grandparent to fulfill a pile of promises made to customers over the years.",
        setOf(Talent.MEERA_VANAM, Talent.NEWCOMER), setOf(Talent.KIRAN_TELAGAM, Talent.ESTABLISHED), StoryProductionScope.LEAN,
        "A grandparent who suspects the apprentice might want to take over after all", "Reva Vakkalanka",
    ),
    WINTER_MILES(
        "Winter Miles", Genre.DRAMA, 26, "A delivery driver who uses a route to make amends",
        "A driver volunteers for a winter route to replace a friend and learns the meaning of the stops they once considered delays.",
        setOf(Talent.ANIKA_VELURI, Talent.NAVEEN_CHERUVU), setOf(Talent.NEWCOMER, Talent.ESTABLISHED), StoryProductionScope.STANDARD,
        "A volunteer coordinating the stops from a community center", "Samar Atluri",
    ),
    THE_EMPTY_LOCKER(
        "The Empty Locker", Genre.DRAMA, 16, "An athletics coach deciding where a donated kit should go",
        "A coach and a pupil organize a swap for sports equipment stored for years in a closed public gym.",
        setOf(Talent.MEERA_VANAM, Talent.NEWCOMER), setOf(Talent.KIRAN_TELAGAM, Talent.ESTABLISHED), StoryProductionScope.LEAN,
        "A former team captain who hid where their own equipment came from", "Padma Adusumilli",
    ),
    SMALL_MUSEUM(
        "The Small Museum", Genre.DRAMA, 27, "A public conservator whose local collection has no building left",
        "A museum worker and a caretaker set up short exhibitions in private homes while the town debates whether to rebuild.",
        setOf(Talent.ANIKA_VELURI, Talent.NAVEEN_CHERUVU), setOf(Talent.NEWCOMER, Talent.ESTABLISHED), StoryProductionScope.STANDARD,
        "A caretaker collecting what each household remembers about the demolished museum", "Reva Vakkalanka",
    ),
    ACTION_COLD_RUNWAY(
        "Cold Runway", Genre.ACTION, 13, "A snowplow operator",
        "A plow crew races a squall to reopen a mountain landing strip before a medical flight arrives.",
        "A grounded flight engineer", StoryProductionScope.LEAN, "Nila Sudhakar",
    ),
    ACTION_LIFT_FORTY(
        "Lift Forty", Genre.ACTION, 32, "A crane inspector",
        "A failed crane brake strands a bridge section above a river traffic lane.",
        "A barge pilot who cannot clear the tide window", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    ACTION_OPEN_THE_CUT(
        "Open the Cut", Genre.ACTION, 24, "A road geologist",
        "A survey describes a possible route through a new landslide, but the road team must reach the far side before rain returns.",
        "A road crew foreman with three working trucks", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_LAST_FOG_HORN(
        "Last Fog Horn", Genre.ACTION, 41, "A fog-signal repairer",
        "A harbor entry goes quiet just as a crew loses its bearings and radio reception.",
        "A local pilot steering by sound", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_BLUE_ROOF_RESCUE(
        "Blue Roof Rescue", Genre.ACTION, 21, "A school custodian",
        "A custodian leads a rooftop evacuation while the only safe staircase is flooded.",
        "A music teacher counting missing students", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    ACTION_HIGH_SEAT_DRIVER(
        "High Seat Driver", Genre.ACTION, 35, "A relief driver",
        "A fleet driver boards a brake-damaged coach to bring it safely to an empty mountain siding.",
        "A driving instructor clearing the route from ahead", StoryProductionScope.AMBITIOUS, "Tarun Narla",
    ),
    ACTION_THE_ANCHOR_LOCKER(
        "The Anchor Locker", Genre.ACTION, 46, "A harbor diver",
        "A sweep crew must detach a lost anchor before a ferry runs its next scheduled passage.",
        "A ferry dispatcher stretching the last safe departure window", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_ROPEWAY_DOWN(
        "Ropeway Down", Genre.ACTION, 37, "A lift mechanic",
        "A disused mining cable becomes the only way to retrieve a stranded aerial tram.",
        "A tram conductor keeping passengers ready to jump a short gap", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_SECOND_GATE_ALARM(
        "Second Gate Alarm", Genre.ACTION, 28, "A canal electrician",
        "A shorted alarm leaves two floodgates responding out of order during an upstream surge.",
        "An irrigation operator who remembers an old bypass", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_THE_NIGHT_TRACTOR(
        "The Night Tractor", Genre.ACTION, 26, "A volunteer farmer",
        "One working tractor must pull an ambulance and a generator through alternating stretches of mud.",
        "An emergency nurse directing handoffs along the road", StoryProductionScope.STANDARD, "Nila Sudhakar",
    ),
    ACTION_NO_FLAG_AT_TURN_FOUR(
        "No Flag at Turn Four", Genre.ACTION, 42, "A racing marshal",
        "A lost barrier signal threatens to send an entire race field toward workers clearing the track.",
        "A safety driver whose car can become a moving roadblock", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_CLEAR_THE_WHARF(
        "Clear the Wharf", Genre.ACTION, 30, "A dock superintendent",
        "A departing ferry's loading ramp sticks while another vessel drifts toward its berth.",
        "A ferry mechanic trapped on the landside ramp", StoryProductionScope.STANDARD, "Tarun Narla",
    ),
    ACTION_BIRD_STRIKE_RELAY(
        "Bird Strike Relay", Genre.ACTION, 26, "A ground engineer",
        "A minor emergency scatters the airport rescue fleet across two active runways.",
        "A fire dispatcher joining the separate response crews", StoryProductionScope.LEAN, "Nila Sudhakar",
    ),
    ACTION_THE_LAST_CRANK(
        "The Last Crank", Genre.ACTION, 22, "A village lock keeper",
        "An antiquated rope winch must haul a clinic boat against a rising current before sunset.",
        "A boat mechanic fixing the winch under load", StoryProductionScope.STANDARD, "Tarun Narla",
    ),
    ACTION_WHITE_MILE(
        "White Mile", Genre.ACTION, 27, "A freight driver",
        "When a whiteout closes the pass, isolated truck drivers use their rigs to form a route for rescue sleds.",
        "A highway worker reading damaged marker posts", StoryProductionScope.STANDARD, "Nila Sudhakar",
    ),
    ACTION_UNMARKED_CROSSING(
        "Unmarked Crossing", Genre.ACTION, 37, "A rail electrician",
        "An improvised detour sends a construction convoy through a level crossing whose sensors are disabled.",
        "A freight dispatcher able to hold the next train only briefly", StoryProductionScope.AMBITIOUS, "Tarun Narla",
    ),
    ACTION_FOUR_WHEELS_DRY(
        "Four Wheels Dry", Genre.ACTION, 37, "A mountain patrol driver",
        "An uphill rescue truck must cross three fords before its replacement parts arrive by road.",
        "A river guide estimating which ford will rise first", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_KILN_BREAKDOWN(
        "Kiln Breakdown", Genre.ACTION, 27, "A glassworks operator",
        "A power failure threatens to trap a night crew behind the cooling kiln before backup ventilation starts.",
        "A maintenance apprentice tracing the second electrical feed", StoryProductionScope.LEAN, "Vikram Enuganti",
    ),
    ACTION_TWO_BOATS_WIDE(
        "Two Boats Wide", Genre.ACTION, 32, "A ferry navigator",
        "A narrow canal is blocked by a stalled lockboat until two operators coordinate an exact passing maneuver.",
        "A lock crew lead calling clearances by radio", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_THE_BEACON_POLE(
        "The Beacon Pole", Genre.ACTION, 24, "A lighthouse apprentice",
        "A loose support tower must be laid safely down before a storm reaches the lighthouse yard.",
        "A retired keeper who knows the original rigging plan", StoryProductionScope.STANDARD, "Nila Sudhakar",
    ),
    ACTION_BAYSIDE_TURN(
        "Bayside Turn", Genre.ACTION, 45, "A patrol launch driver",
        "A drilling crew stranded on a sandbank needs a rescue timed to the only turn possible inside the channel.",
        "A scientist mapping the changing shoal", StoryProductionScope.AMBITIOUS, "Tarun Narla",
    ),
    ACTION_THE_LAST_TOWPATH(
        "The Last Towpath", Genre.ACTION, 45, "A bicycle marshal",
        "A broken ambulance ramp forces local cyclists to relay a stretcher along a winding towpath.",
        "A medic coordinating rest stations on the water", StoryProductionScope.AMBITIOUS, "Tarun Narla",
    ),
    ACTION_LOST_LIFT_LINE(
        "Lost Lift Line", Genre.ACTION, 31, "A mountain rigging tech",
        "Repairers rebuild a rope bridge after discovering a rescue line has crossed its main cable.",
        "A radio operator who keeps the rescue partners in contact", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_DEPOT_13(
        "Depot 13", Genre.ACTION, 26, "A night depot manager",
        "A garage crew reroutes fuel tankers after a pipe rupture cuts off the depot exit.",
        "A driver volunteering to back the heaviest tanker out", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    ACTION_FAR_SIDE_ENGINE(
        "Far-Side Engine", Genre.ACTION, 22, "A rural firefighter",
        "The fire engine's only route home disappears while crews are still guarding an industrial site.",
        "A volunteer driver who knows a second quarry track", StoryProductionScope.LEAN, "Vikram Enuganti",
    ),
    ACTION_PINNED_BARGE(
        "Pinned Barge", Genre.ACTION, 33, "A dockyard rigger",
        "A sudden tide pins a barge against its unloading gear and traps two crew members below deck.",
        "A crane driver balancing salvage with a rising waterline", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_BROKEN_MILEPOST(
        "Broken Milepost", Genre.ACTION, 41, "A rooftop courier",
        "A courier crosses a string of damaged rooftops to reconnect communications in a flooded shopping district.",
        "A rooftop gardener opening safe passages between buildings", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_SNOWCAT_TRIAL(
        "Snowcat Trial", Genre.ACTION, 37, "A mountain equipment tester",
        "A prototype tracked vehicle becomes the only way to supply a ski lodge cut off during a storm.",
        "A lodge manager rationing a failing generator", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    ACTION_CRANE_AT_DAWN(
        "Crane at Dawn", Genre.ACTION, 23, "A cargo crew supervisor",
        "A delayed equipment handoff gives a cargo terminal forty minutes to move three critical loads.",
        "A crane operator who has never worked at that angle", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_HATCHWAY_ESCAPE(
        "Hatchway Escape", Genre.ACTION, 35, "A fishing vessel mechanic",
        "A crew must reopen a jammed hatch before a disabled freezer vessel rolls toward the breakwater.",
        "A net mender who can climb through the vent shaft", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_SIGNAL_FLAG_WEST(
        "Signal Flag West", Genre.ACTION, 17, "A regatta safety lead",
        "The wind changes halfway through a rescue drill and sends the training boats toward an active ferry route.",
        "A junior official backing an unpopular course reversal", StoryProductionScope.LEAN, "Tarun Narla",
    ),
    ACTION_TUNNEL_CABLE(
        "Tunnel Cable", Genre.ACTION, 20, "A train rescue technician",
        "A tow cable must be rigged around a stalled passenger train while batteries run down inside its carriages.",
        "A train conductor collecting passengers at one end", StoryProductionScope.LEAN, "Tarun Narla",
    ),
    ACTION_THE_MUDFLAT_SHORTCUT(
        "The Mudflat Shortcut", Genre.ACTION, 26, "A rural paramedic",
        "A paramedic cuts across a retreating tidal flat when the coastal road disappears under fallen rubble.",
        "A shellfish harvester who knows a ridge of firm sand", StoryProductionScope.LEAN, "Nila Sudhakar",
    ),
    ACTION_SPILLWAY_THREE(
        "Spillway Three", Genre.ACTION, 28, "A dam control operator",
        "One stuck alarm masks the real water level and an inspection party must pass a closing gate.",
        "A hydrology student watching two upstream gauges", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    ACTION_THE_DECK_HANDSHAKE(
        "The Deck Handshake", Genre.ACTION, 15, "A sea pilot",
        "A cargo crew swaps pilots mid-maneuver when floodlights fail over a badly lit harbor entrance.",
        "A dock assistant signaling from a moving platform", StoryProductionScope.LEAN, "Vikram Enuganti",
    ),
    ACTION_CLIFF_YARD(
        "Cliff Yard", Genre.ACTION, 35, "A stone quarry supervisor",
        "A retired haul truck has to make one last climb to rescue a crew stranded above a collapse.",
        "A quarry geologist tracking which road sections remain firm", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_GATEHOUSE_SPRINT(
        "Gatehouse Sprint", Genre.ACTION, 17, "A newly promoted security officer",
        "A damaged gatehouse traps evacuation buses on the wrong side of a sporting ground.",
        "A club organizer moving spectators out of the remaining route", StoryProductionScope.LEAN, "Nila Sudhakar",
    ),
    ACTION_WET_LANDING(
        "Wet Landing", Genre.ACTION, 32, "A lake pilot",
        "A floatplane with an injured passenger must reach a rough landing strip before the wind shifts.",
        "A boat mechanic clearing floating equipment from the approach", StoryProductionScope.STANDARD, "Tarun Narla",
    ),
    ACTION_DUST_AT_NOON(
        "Dust at Noon", Genre.ACTION, 23, "A field equipment convoy driver",
        "Sand buries a temporary road while a convoy carries a generator to a stranded research team.",
        "A surveyor using weather instrumentation to mark the new route", StoryProductionScope.LEAN, "Nila Sudhakar",
    ),
    ACTION_WHEEL_SPARES(
        "Wheel Spares", Genre.ACTION, 21, "A repair shop owner",
        "Three mechanics improvise a rescue rig when a freight truck loses a wheel above a crowded market road.",
        "A market leader clearing a safe turnaround", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    COMEDY_COUNCIL_OF_LOST_HATS(
        "Council of Lost Hats", Genre.COMEDY, 23, "A museum volunteer",
        "A hat exchange at a civic portrait reveals three committees are posing as the same committee.",
        "A photographer", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_TWO_FOR_THE_SAME_FARE(
        "Two For the Same Fare", Genre.COMEDY, 18, "A conductor",
        "Two competing tour groups accidentally share one rented bus and must agree on a guide.",
        "A retired lecturer", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_MIDDLE_SEAT_SOCIETY(
        "Middle Seat Society", Genre.COMEDY, 23, "An airline clerk",
        "Passengers turn an overbooked flight into elections for the one spare middle seat.",
        "A campaign aide", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_STAMPED_TWICE(
        "Stamped Twice", Genre.COMEDY, 13, "A postal supervisor",
        "A mislabeled return bin sends the same retirement gift around an entire district.",
        "A sorting clerk", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_QUIET_PARKING(
        "Quiet Parking", Genre.COMEDY, 28, "A garage manager",
        "A garage offers free parking to drivers who can explain why their car alarm sounds like music.",
        "A cellist", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_CINNAMON_INSPECTION(
        "Cinnamon Inspection", Genre.COMEDY, 19, "A bakery owner",
        "A city health inspector catches a bakery testing an imaginary new pastry for a rival contest.",
        "A recipe columnist", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_SHARE_THE_CAKE_KNIFE(
        "Share the Cake Knife", Genre.COMEDY, 26, "A party planner",
        "Three office farewell parties share one cake knife and everyone is leaving at the same time.",
        "An apprentice baker", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_LOCAL_MASCOT_HIRE(
        "Local Mascot Hire", Genre.COMEDY, 18, "A rookie mascot",
        "A cinema mascot is double-booked as the town's fictional historical founder during a walking tour.",
        "A local guide", StoryProductionScope.LEAN, "Neel Ponnuru",
    ),
    COMEDY_THE_PIANO_DOES_NOT_FIT(
        "The Piano Does Not Fit", Genre.COMEDY, 28, "A delivery scheduler",
        "Two upright pianos are delivered to houses in a lane too narrow for either turn.",
        "A furniture appraiser", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_FOUND_AND_UNCLAIMED(
        "Found and Unclaimed", Genre.COMEDY, 19, "A lost-property clerk",
        "Passengers bid at a lost-property auction to deny that particular objects were ever theirs.",
        "A customs officer", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_WEDDING_BELLS_LOOP(
        "Wedding Bells Loop", Genre.COMEDY, 25, "A church bell ringer",
        "A bell ringer tries to stop two families following the wrong bell pattern to their rehearsals.",
        "A sound technician", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_SCAN_YOURSELF_IN(
        "Scan Yourself In", Genre.COMEDY, 26, "A cashier",
        "A supermarket's new scanner reports two ordinary shoppers as display equipment.",
        "A store detective", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_THE_MODEL_TRAFFIC_LIGHT(
        "The Model Traffic Light", Genre.COMEDY, 14, "A craft teacher",
        "A school science display is mistaken for a real traffic experiment at a town fair.",
        "A road engineer", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_WEEKEND_PERMIT(
        "Weekend Permit", Genre.COMEDY, 23, "A local decorator",
        "The town issues three festivals one permit and the organizers invent a combined itinerary.",
        "A permit clerk", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_EVERYBODY_BROUGHT_SOUP(
        "Everybody Brought Soup", Genre.COMEDY, 13, "A community cook",
        "A supper invitation asks each guest to bring soup and no one brings bowls.",
        "A ceramics seller", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_THE_DIVIDING_CURTAIN(
        "The Dividing Curtain", Genre.COMEDY, 33, "A drama club secretary",
        "Two plays use one rehearsal hall and manage to attract each other's paying audience.",
        "A stagehand", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_GLASSES_ON_LOAN(
        "Glasses on Loan", Genre.COMEDY, 26, "An optician",
        "A retired optician lends the wrong sets of glasses before a local photo competition.",
        "A wildlife photographer", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_THE_BONUS_QUEUE(
        "The Bonus Queue", Genre.COMEDY, 25, "A new branch manager",
        "A bank's loyalty campaign turns a line for free umbrellas into a queue for executive jobs.",
        "A branch doorman", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_NO_PRIZE_FOR_THIRD(
        "No Prize for Third", Genre.COMEDY, 15, "A youth coach",
        "A committee must invent a third prize for a contest that has only two entrants.",
        "A trophy engraver", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_EMPTY_SUGGESTIONS(
        "Empty Suggestions", Genre.COMEDY, 24, "An office analyst",
        "A new suggestion box triggers an argument over who submitted the only blank slip.",
        "A receptionist", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_A_JACKET_FOR_THE_JUDGE(
        "A Jacket for the Judge", Genre.COMEDY, 28, "A wardrobe attendant",
        "An auditorium coat mix-up forces visiting judges to attend a costume competition in disguise.",
        "A coat check volunteer", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_SIGN_HERE_FOR_THE_CROWD(
        "Sign Here for the Crowd", Genre.COMEDY, 20, "A substitute parade marshal",
        "A parade substitute takes an invitation literally and appoints every onlooker as a marching group.",
        "A high-school band leader", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_THE_OTHER_RIBBON(
        "The Other Ribbon", Genre.COMEDY, 13, "A barber",
        "Two shop openings receive one ceremonial ribbon and the mayor is already cutting it.",
        "A flower seller", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_WRONG_CHANGE_CLUB(
        "Wrong Change Club", Genre.COMEDY, 18, "A market treasurer",
        "A stallholder mistakenly declares every coin in the day's till a collector's item.",
        "A coin shop assistant", StoryProductionScope.LEAN, "Neel Ponnuru",
    ),
    COMEDY_TEAM_BUILDING_FLOOR(
        "Team Building Floor", Genre.COMEDY, 26, "An elevator operator",
        "A company runs a silent team exercise on an elevator it forgot was open to the public.",
        "A security guard", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_ONE_BUS_EIGHT_STOPS(
        "One Bus, Eight Stops", Genre.COMEDY, 29, "A bus driver",
        "A driver agrees to one ceremonial detour for each neighborhood association before remembering the bus is in service.",
        "A passenger wearing the assessor's badge", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_THE_BAGPIPE_DEPOSIT(
        "The Bagpipe Deposit", Genre.COMEDY, 23, "A landlord",
        "A tenancy agreement promises a refund for returning a supposed decorative instrument in tune.",
        "A music tutor", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_SECOND_BEST_TROPHY(
        "Second Best Trophy", Genre.COMEDY, 28, "A retired team captain",
        "A club accidentally orders a bigger trophy for second place and no one wants to win.",
        "A volunteer scorekeeper", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_INVOICE_FOR_AIR(
        "Invoice for Air", Genre.COMEDY, 25, "A purchasing manager",
        "A furniture shop gets charged for the empty space around its demonstration sofa.",
        "A warehouse clerk", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_NAPKIN_DIRECTIONS(
        "Napkin Directions", Genre.COMEDY, 34, "A restaurant hostess",
        "A dinner party follows directions on copied napkins to three restaurants with similar names.",
        "A kitchen porter", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_THE_SPARE_SPORTS_CAR(
        "The Spare Sports Car", Genre.COMEDY, 24, "A parade organizer",
        "A residents' club rents a convertible for the parade and receives a pedal car instead.",
        "A mechanic's apprentice", StoryProductionScope.STANDARD, "Neel Ponnuru",
    ),
    COMEDY_THE_FLOWER_COUNT(
        "The Flower Count", Genre.COMEDY, 25, "A wedding florist",
        "A municipal committee tries to count bouquets and accidentally judges the flowers from an opposing event.",
        "A greenhouse caretaker", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_TIME_OUT_FOR_TEA(
        "Time Out for Tea", Genre.COMEDY, 34, "A football referee",
        "A local match gets interrupted by a tea ritual written into a confused sponsor agreement.",
        "A tea shop owner", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_VOICEMAIL_ORCHESTRA(
        "Voicemail Orchestra", Genre.COMEDY, 16, "A switchboard operator",
        "An office answering service remixes every extension into the town orchestra's entrance fanfare.",
        "A volunteer conductor", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_BUILDING_INSPECTOR_BINGO(
        "Building Inspector Bingo", Genre.COMEDY, 27, "An apartment manager",
        "Residents mistake a genuine inspection checklist for a new building party game.",
        "A building inspector", StoryProductionScope.STANDARD, "Neel Ponnuru",
    ),
    COMEDY_THE_DELIVERY_UPSTAIRS(
        "The Delivery Upstairs", Genre.COMEDY, 17, "A young courier",
        "A courier spends a morning delivering furniture to a sixth floor that has never existed.",
        "A caretaker sorting the floor labels", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_NOT_A_REAL_PIGEON(
        "Not a Real Pigeon", Genre.COMEDY, 13, "A parks worker",
        "A replacement park sculpture attracts every competitor in a bird-counting contest.",
        "A birding guide", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_PARKING_SPACE_NUMBER_ZERO(
        "Parking Space Number Zero", Genre.COMEDY, 26, "An events registrar",
        "A confused parking plan sells a nonexistent premium spot to three visiting dignitaries.",
        "A council driver", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_CHEESE_FOR_THE_ROAD(
        "Cheese for the Road", Genre.COMEDY, 21, "A rural shopkeeper",
        "A dairy festival's official tasting accidentally moves onto a passing commuter train.",
        "A railway catering assistant", StoryProductionScope.LEAN, "Neel Ponnuru",
    ),
    COMEDY_OFFICE_OLYMPICS(
        "Office Olympics", Genre.COMEDY, 27, "An accounts assistant",
        "A misplaced expense code registers the entire payroll department for a local athletics meet.",
        "An assistant athletics coach", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    ROMANCE_THE_LANTERN_REPAIR(
        "The Lantern Repair", Genre.ROMANCE, 25, "A lampmaker",
        "A restored lantern brings two estranged friends back to a closing craft school.",
        "A village teacher", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_A_ROOM_FACING_EAST(
        "A Room Facing East", Genre.ROMANCE, 26, "A tenant",
        "Two occupants plan a flat swap while overlooking the benefit of being neighbors.",
        "A sunrise photographer", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_AT_THE_ROSE_STALL(
        "At the Rose Stall", Genre.ROMANCE, 20, "A florist",
        "Two florists share a market pitch and secretly save each other the best flowers.",
        "A visiting flower seller", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_THE_APRIL_BUS(
        "The April Bus", Genre.ROMANCE, 25, "A bus conductor",
        "A final rural bus service brings two former passengers together as volunteers.",
        "A census worker", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_A_POSTCARD_FROM_HERE(
        "A Postcard From Here", Genre.ROMANCE, 24, "A cartographer",
        "Two hikers compare routes written on postcards and find they always missed each other by one stop.",
        "A guesthouse cook", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_THE_CUP_WITH_A_CRACK(
        "The Cup With a Crack", Genre.ROMANCE, 14, "A ceramics apprentice",
        "A museum restorer has one week to explain why a familiar cup belongs in a family kitchen.",
        "A secondhand dealer", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_WAITING_AT_THE_MUSEUM(
        "Waiting at the Museum", Genre.ROMANCE, 21, "An exhibition guide",
        "Two volunteers give opposing museum tours until they are asked to write one together.",
        "A contract cataloguer", StoryProductionScope.LEAN, "Aarav Kesiraju",
    ),
    ROMANCE_THE_REHEARSAL_DOOR(
        "The Rehearsal Door", Genre.ROMANCE, 16, "A dance accompanist",
        "Two dancers trade rehearsal spaces and inherit one incomplete duet.",
        "A dance floor steward", StoryProductionScope.LEAN, "Aarav Kesiraju",
    ),
    ROMANCE_CLOSE_THE_FLOWER_SHOP(
        "Close the Flower Shop", Genre.ROMANCE, 24, "A shop assistant",
        "Two former shop workers reunite to sell a greenhouse rather than admit they want to keep it open.",
        "A landscape trainee", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_ACROSS_ONE_RIVER(
        "Across One River", Genre.ROMANCE, 28, "A ferry counter clerk",
        "Rival architects imagine different futures for the same furloughed river dock.",
        "A heritage architect", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_BEFORE_THE_BAKERY_OPENS(
        "Before the Bakery Opens", Genre.ROMANCE, 33, "A night baker",
        "A breakfast shopper joins a baker to develop a recipe that can survive delivery.",
        "A delivery rider", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_TWO_MAPS_HOME(
        "Two Maps Home", Genre.ROMANCE, 21, "A news researcher",
        "Two neighborhood historians trace a nameless landmark back to the places they grew up.",
        "A walking-tour coordinator", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_THREE_LUCKY_PENS(
        "Three Lucky Pens", Genre.ROMANCE, 26, "A novelist's editor",
        "A pen lent to one struggling writer keeps returning with another writer's hopeful notes.",
        "An apprentice bookseller", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_SKY_AT_SIX(
        "Sky at Six", Genre.ROMANCE, 24, "A park shift worker",
        "Two people who rarely meet awake record their mornings with the same telescope.",
        "A weather observer", StoryProductionScope.LEAN, "Aarav Kesiraju",
    ),
    ROMANCE_THE_HOLIDAY_ROOF_GARDEN(
        "The Holiday Roof Garden", Genre.ROMANCE, 25, "A gardener",
        "An apartment gardener and a traveler prepare a roof for winter and trade their summer plans.",
        "A holiday caretaker", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_AN_INVITATION_TO_CHANGE(
        "An Invitation to Change", Genre.ROMANCE, 27, "A copy editor",
        "Two invitation printers offering mixed-up wedding cards agree to finish an original commission together.",
        "A stationer", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_WAITING_FOR_A_SKETCH(
        "Waiting for a Sketch", Genre.ROMANCE, 29, "An art student",
        "Two sketch artists keep working on portraits they mistakenly believe belong to different customers.",
        "A gallery intern", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_THE_LATE_LIBRARY_VAN(
        "The Late Library Van", Genre.ROMANCE, 21, "A mobile librarian",
        "A long detour teaches two library route workers how much time they made for each other.",
        "A relief driver", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_EACH_LAST_PAGE(
        "Each Last Page", Genre.ROMANCE, 27, "A bookbinder",
        "Two book lovers restore the same worn novel and argue over whether to keep old annotations.",
        "A literature teacher", StoryProductionScope.LEAN, "Aarav Kesiraju",
    ),
    ROMANCE_BETWEEN_TWO_PREMIERES(
        "Between Two Premières", Genre.ROMANCE, 20, "A cinema scheduler",
        "Two ushers at neighboring cinemas stage a shared goodbye before one theater closes.",
        "A restored film programmer", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_THE_LOST_APRICOT_TREE(
        "The Lost Apricot Tree", Genre.ROMANCE, 32, "A nursery clerk",
        "A transplant planned for one tree restores a long conversation over whether to sell a garden.",
        "A garden surveyor", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    ROMANCE_WHEN_THE_READERS_ARRIVE(
        "When the Readers Arrive", Genre.ROMANCE, 27, "A library custodian",
        "The last two people awake at a poetry marathon agree to sit together at the next one.",
        "A volunteer poetry reader", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_A_WARM_SUNDAY_LEASE(
        "A Warm Sunday Lease", Genre.ROMANCE, 35, "A furniture restorer",
        "Two restorers share a temporary workshop and discover neither wants to work alone again.",
        "A tenant planning a return to the city", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_NO_CARRIAGE_FOR_ONE(
        "No Carriage for One", Genre.ROMANCE, 17, "A railway caterer",
        "Two commuters turned out of their usual carriage trace the coincidences that kept them apart.",
        "A ticket clerk", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_DRAW_THIS_STREET_TWICE(
        "Draw This Street Twice", Genre.ROMANCE, 17, "A municipal illustrator",
        "A city surveyor and a printmaker sketch a disappearing lane before it is redeveloped.",
        "A print shop assistant", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_WINTER_COURIERS(
        "Winter Couriers", Genre.ROMANCE, 17, "A courier dispatcher",
        "Two winter couriers choose whether to keep a road open for each other after their route ends.",
        "A postal station operator", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_ANOTHER_PHOTOGRAPHER_S_LIGHT(
        "Another Photographer's Light", Genre.ROMANCE, 19, "A stills photographer",
        "Two photographers combine outtakes to save an archive that held pictures of their own first meeting.",
        "A photograph conservator", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_THREE_TEAS_TO_TAKE_AWAY(
        "Three Teas to Take Away", Genre.ROMANCE, 13, "A tea shop owner",
        "A persistent customer and a tea maker argue over a third cup eventually intended for a shared table.",
        "A night shift nurse", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_THE_BACK_STAIRS_AT_HOME(
        "The Back Stairs at Home", Genre.ROMANCE, 30, "A building surveyor",
        "Two residents reconnect while documenting stairs they each used to avoid meeting the other.",
        "A handrail carpenter", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_A_TICKET_FOR_AUTUMN(
        "A Ticket for Autumn", Genre.ROMANCE, 22, "A station booking clerk",
        "Two adult language students keep postponing a promised train visit until the route is suspended.",
        "A volunteer language teacher", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_THE_BEACH_CLOCK(
        "The Beach Clock", Genre.ROMANCE, 24, "A beachside volunteer",
        "A clock restorer and a sea watcher repair a public clock whose stopped face marked when they first met.",
        "A timepiece specialist", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_AN_OPEN_SEAT_TOMORROW(
        "An Open Seat Tomorrow", Genre.ROMANCE, 21, "A home-cooking host",
        "Two people running rival supper clubs cooperate to offer one affordable table on alternate days.",
        "A bicycle food courier", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_BLUE_SCARF_EXCHANGE(
        "Blue Scarf Exchange", Genre.ROMANCE, 16, "A textile clerk",
        "Two colorists keep returning each other's lost blue scarves until a shop closing changes their routine.",
        "A textile wholesaler", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_THE_OLD_FERRY_SEAT(
        "The Old Ferry Seat", Genre.ROMANCE, 28, "A ferry carpenter",
        "Two builders repairing a carved bench learn their families left matching promises on its underside.",
        "A river historian", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    ROMANCE_HOUSEPLANTS_IN_TRANSIT(
        "Houseplants in Transit", Genre.ROMANCE, 33, "A gardener's apprentice",
        "Two strangers transporting houseplants to a community greenhouse discover they received the same farewell cutting.",
        "A tenant union volunteer", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    ROMANCE_A_CLEAN_HANDWRITTEN_MENU(
        "A Clean Handwritten Menu", Genre.ROMANCE, 22, "A restaurant partner",
        "A closed restaurant gives two former cooks a month to write a shared menu without copying the old one.",
        "A cookbook tester", StoryProductionScope.LEAN, "Aarav Kesiraju",
    ),
    ROMANCE_BALLAD_ON_CASSETTES(
        "Ballad On Cassettes", Genre.ROMANCE, 19, "A sound archivist",
        "Two musicians recover a duet in separate halves and write the missing bridge together.",
        "A hardware technician", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_THE_BREAD_LEDGER(
        "The Bread Ledger", Genre.ROMANCE, 34, "A café counter worker",
        "Two bakery customers exchanging debt-free breakfast favors eventually have to explain what they hope to share.",
        "A nonprofit bookkeeper", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_THE_PALE_PINK_AWNING(
        "The Pale Pink Awning", Genre.ROMANCE, 23, "A market permit officer",
        "Competing shop assistants install an awning neither stand can support alone.",
        "A young signwriter", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_A_MORNING_SWAP(
        "A Morning Swap", Genre.ROMANCE, 20, "A morning news announcer",
        "Two broadcasters swap shifts and discover they each preferred the other person's off-air company.",
        "A music librarian", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    THRILLER_THE_SPARE_PERMIT(
        "The Spare Permit", Genre.THRILLER, 33, "A permit archivist",
        "Identical signatures appear on permits issued by two councils that closed decades apart.",
        "A county engineering surveyor", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_WATERMARKS_IN_MARCH(
        "Watermarks in March", Genre.THRILLER, 22, "A document conservator",
        "Two witness letters carry a watermark manufactured after both statements were made.",
        "A stationery auditor", StoryProductionScope.LEAN, "Indu Karumanchi",
    ),
    THRILLER_PASSWORD_FOR_THE_WEATHER(
        "Password for the Weather", Genre.THRILLER, 16, "A harbor weather operator",
        "A locked forecast account sends an alert from an observation station disconnected years earlier.",
        "A field instrument maintenance engineer", StoryProductionScope.LEAN, "Ketan Veluri",
    ),
    THRILLER_INVOICES_IN_THE_SNOW(
        "Invoices in the Snow", Genre.THRILLER, 42, "A village accountant",
        "Snowed-in businesses receive invoices for deliveries confirmed while their roads were closed.",
        "A delivery depot analyst", StoryProductionScope.AMBITIOUS, "Indu Karumanchi",
    ),
    THRILLER_BORROWED_ALARM(
        "Borrowed Alarm", Genre.THRILLER, 38, "A security inspector",
        "A facility alarm sounds at an empty building each time an adjacent warehouse changes shift.",
        "A retired building electrician", StoryProductionScope.AMBITIOUS, "Ketan Veluri",
    ),
    THRILLER_OLD_CENSUS_DOOR(
        "Old Census Door", Genre.THRILLER, 32, "A records clerk",
        "A census returns an occupied house on a plot now occupied by one locked municipal gate.",
        "A local site planner", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_THE_LAST_CLEAN_TAPE(
        "The Last Clean Tape", Genre.THRILLER, 24, "A video transfer technician",
        "An archive repeatedly produces the same blank frames at the start of unrelated surveillance recordings.",
        "A camera service engineer", StoryProductionScope.LEAN, "Leela Manchala",
    ),
    THRILLER_THE_CART_WITH_NO_RECEIPT(
        "The Cart with No Receipt", Genre.THRILLER, 37, "A warehouse stocktaker",
        "An unlogged delivery cart appears in the dispatch yard just before each shipment discrepancy.",
        "An internal theft investigator", StoryProductionScope.AMBITIOUS, "Ketan Veluri",
    ),
    THRILLER_THE_SEVENTH_CHECKPOINT(
        "The Seventh Checkpoint", Genre.THRILLER, 22, "A road safety auditor",
        "A periodic emergency drill report lists seven checkpoints when the installed system has only six.",
        "An emergency dispatch operator", StoryProductionScope.STANDARD, "Amala Donepudi",
    ),
    THRILLER_SOMEONE_PRINTED_TOMORROW(
        "Someone Printed Tomorrow", Genre.THRILLER, 22, "A packing slip supervisor",
        "A future-dated receipt predicts which inventory records a warehouse's recovery system loses.",
        "A logistics site analyst", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_BELL_WITHOUT_A_ROPE(
        "Bell Without a Rope", Genre.THRILLER, 19, "A cathedral restoration manager",
        "A disused bell rings during late maintenance visits documented only in a caretaker's diary.",
        "A metal casting specialist", StoryProductionScope.LEAN, "Indu Karumanchi",
    ),
    THRILLER_TAPE_GRID(
        "Tape Grid", Genre.THRILLER, 29, "An acoustic consultant",
        "Several room recordings feature the same pattern of footsteps even when events took place miles apart.",
        "A restoration architect", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_HIDDEN_IN_THE_REGISTRY(
        "Hidden in the Registry", Genre.THRILLER, 32, "A municipal registrar",
        "A demolition permit traces every alternate resident to the same storage unit.",
        "A map records assistant", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_THIRD_EXTENSION(
        "Third Extension", Genre.THRILLER, 33, "A switchboard engineer",
        "A disconnected phone line receives monthly repair requests from the room where it used to terminate.",
        "A building surveyor", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    THRILLER_THE_BROKEN_COUNTERWEIGHT(
        "The Broken Counterweight", Genre.THRILLER, 33, "An elevator mechanic",
        "Hidden service stairs reappear on building plans just before someone attempts to replace the lift contract.",
        "A facilities board clerk", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_THREE_SEALS(
        "Three Seals", Genre.THRILLER, 25, "An evidence storage liaison",
        "A package arrives bearing seals from offices that should never have handled it.",
        "A district court records inspector", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_LOST_POSTCODE(
        "Lost Postcode", Genre.THRILLER, 21, "A sorting office foreman",
        "Mail delivered to a defunct postcode comes back opened and marked for a different region.",
        "A rural postal route clerk", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_NO_WITNESS_ON_THE_DOCK(
        "No Witness on the Dock", Genre.THRILLER, 26, "A port accounts clerk",
        "A fee log records payments to someone hired at a dock on dates it was patrolled but closed.",
        "A retired dock officer", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_FORGOTTEN_NUMBERING(
        "Forgotten Numbering", Genre.THRILLER, 23, "A construction bid reviewer",
        "Bids for equally sized lots all include a numbered room absent from every version of the design.",
        "A quantity surveyor", StoryProductionScope.STANDARD, "Amala Donepudi",
    ),
    THRILLER_A_SECOND_GREEN_LIGHT(
        "A Second Green Light", Genre.THRILLER, 27, "A transit incident analyst",
        "A blinking diagnostic light precedes electronic tickets issued while no service is running.",
        "A station electrical installer", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_THE_MUNICIPAL_FILM_PRINT(
        "The Municipal Film Print", Genre.THRILLER, 35, "An archive projectionist",
        "A short municipal film shows a road closure expected to happen on the day the print was developed.",
        "A projectionist's longtime editing partner", StoryProductionScope.AMBITIOUS, "Ketan Veluri",
    ),
    THRILLER_COLD_ROOM_FOUR(
        "Cold Room Four", Genre.THRILLER, 40, "A food storage supervisor",
        "All shipments from one freezer chamber have appeared on overdue recall lists before they leave storage.",
        "A food safety examiner", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    THRILLER_THE_WRONG_BROADCAST_SLOT(
        "The Wrong Broadcast Slot", Genre.THRILLER, 45, "A radio coordinator",
        "A nightly broadcast slot appears on clearance reports from a frequency no station currently owns.",
        "A radio license specialist", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    THRILLER_THE_THIEF_S_PROXY(
        "The Thief's Proxy", Genre.THRILLER, 25, "A corporate insurance planner",
        "Claims for stolen objects keep referencing a witness who had signed a sworn schedule from abroad.",
        "An insurance broker", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_NAMES_ON_BOTH_ROSTERS(
        "Names on Both Rosters", Genre.THRILLER, 22, "A contract payroll clerk",
        "The same workers appear on competing tenders for facilities never open at the same time.",
        "A contractor's auditor", StoryProductionScope.LEAN, "Ketan Veluri",
    ),
    THRILLER_UNCATALOGUED_STAIR_LANDING(
        "Uncatalogued Stair Landing", Genre.THRILLER, 19, "A housing safety officer",
        "Internal pictures of a stair landing are filed as safety records for a building yet to be constructed.",
        "A claimant hired to document inspection defects", StoryProductionScope.LEAN, "Amala Donepudi",
    ),
    THRILLER_RIVER_SURVEY_REVISIONS(
        "River Survey Revisions", Genre.THRILLER, 31, "A river map analyst",
        "Survey revisions depict a bankside shed that was removed before the ground was resurveyed.",
        "A hydrologist working off a private draft", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_SOUTH_STORE_KEY(
        "South Store Key", Genre.THRILLER, 34, "A night operations technician",
        "Old locks on a closed store have been replaced with labeled keys delivered by courier every two weeks.",
        "A municipal storage clerk", StoryProductionScope.STANDARD, "Amala Donepudi",
    ),
    THRILLER_WHO_S_WATCHING_GATE_FIVE(
        "Who's Watching Gate Five", Genre.THRILLER, 24, "A loading bay shift chief",
        "A gate entry list shows someone watching areas outside the camera's documented angle of view.",
        "A camera technician", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_SECOND_COPIES_OF_THE_DEED(
        "Second Copies of the Deed", Genre.THRILLER, 27, "A property conveyancer",
        "A property deed claims the same witness in two unrelated cities on the same morning.",
        "A land archive clerk", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_THE_TEMPERATURE_FILE(
        "The Temperature File", Genre.THRILLER, 14, "A cold-storage dispatch manager",
        "A set of temperature logs was falsified so smoothly that only an exact weekly repeat exposes it.",
        "A factory temperature technician", StoryProductionScope.LEAN, "Amala Donepudi",
    ),
    THRILLER_A_COPY_OF_THE_RETURN(
        "A Copy of the Return", Genre.THRILLER, 32, "A warehouse compliance clerk",
        "Returned parts are used to validate batches that were never delivered to the original customers.",
        "A returns depot assistant", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_SOMEONE_IS_CLOSING_AT_SIX(
        "Someone is Closing at Six", Genre.THRILLER, 34, "A city insurer",
        "The same witness signs off on evening closures across completely different districts before a series of claims.",
        "A cleaning contractor's estimator", StoryProductionScope.STANDARD, "Amala Donepudi",
    ),
    THRILLER_NO_ACTIVITY_DETECTED(
        "No Activity Detected", Genre.THRILLER, 36, "An alarm monitoring agent",
        "An on-call monitor sees one camera labeled inactive record four seemingly coordinated maintenance visits.",
        "An office tower repairs coordinator", StoryProductionScope.AMBITIOUS, "Amala Donepudi",
    ),
    THRILLER_MIRROR_FILE(
        "Mirror File", Genre.THRILLER, 14, "A court record transcriber",
        "Two cases share nearly identical testimony until one transcript identifies a different location by mistake.",
        "A transcription office manager", StoryProductionScope.LEAN, "Amala Donepudi",
    ),
    THRILLER_TEMPORARY_CHANNEL(
        "Temporary Channel", Genre.THRILLER, 23, "A rescue frequency surveyor",
        "A training recording turns up with a real rescue warning matching one remembered signal from off the coast.",
        "A coastal navigation examiner", StoryProductionScope.LEAN, "Leela Manchala",
    ),
    THRILLER_A_CARTOGRAPHER_S_ERASURE(
        "A Cartographer's Erasure", Genre.THRILLER, 22, "A survey office intern",
        "One lane disappears from digital maps every forty-eight hours during a redevelopment inquiry.",
        "A homeowners' survey adviser", StoryProductionScope.STANDARD, "Amala Donepudi",
    ),
    THRILLER_WRONG_EXIT_INTERVIEW(
        "Wrong Exit Interview", Genre.THRILLER, 24, "A recruitment administrator",
        "Exit interviews for people still employed identify identical reasons for leaving in different workplaces.",
        "A company placement coordinator", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_ONE_WAY_ARCHIVE(
        "One-Way Archive", Genre.THRILLER, 44, "A vehicle service analyst",
        "Mandated brake inspection sheets are uploaded only after the vehicles listed have left the fleet.",
        "A former test track coordinator", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    THRILLER_THE_CANCELED_BUILDING_WALK(
        "The Canceled Building Walk", Genre.THRILLER, 28, "A property inspector",
        "Photos found in a refurbished apartment show the same inspection happened at another address.",
        "A student architecture intern", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    DRAMA_A_SECOND_WORKSHOP(
        "A Second Workshop", Genre.DRAMA, 24, "A repair shop foreman",
        "Three apprentices take over a closing workshop and disagree about which long-standing customers should pay the new rates.",
        "A former apprentice arranging a cooperative loan", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_WAGE_BOOK_FOR_JUNE(
        "Wage Book for June", Genre.DRAMA, 14, "A textiles supervisor",
        "A worker inherits wage notes that reveal why members of their family left a cooperative in different years.",
        "A shop steward who kept indirect records", StoryProductionScope.LEAN, "Reva Vakkalanka",
    ),
    DRAMA_THE_LAST_WARM_ROOM(
        "The Last Warm Room", Genre.DRAMA, 26, "A housing care volunteer",
        "Residents choose one community room to keep heated through a winter of sharp energy costs.",
        "A teenager who studies there after work", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_THE_NEW_CASH_TIN(
        "The New Cash Tin", Genre.DRAMA, 18, "A market vendor",
        "Two generations negotiate a change in ownership when a market stall starts accepting its first digital payments.",
        "A grandchild who covers the earliest shifts", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_A_BENCH_AT_THE_ASSEMBLY(
        "A Bench at the Assembly", Genre.DRAMA, 28, "A school assembly volunteer",
        "A school changes its assembly format and a parent campaign asks why local former pupils are no longer invited.",
        "A school caretaker trying to keep the old benches accessible", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_FRIDAY_STARTS_AT_NIGHT(
        "Friday Starts at Night", Genre.DRAMA, 26, "A hospital kitchen assistant",
        "A late-night kitchen worker tries to move to daytime work without ending a friendship sustained by shared commutes.",
        "A co-worker looking for a shift with childcare", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_THE_SONG_TUTOR_S_NOTEBOOK(
        "The Song Tutor's Notebook", Genre.DRAMA, 28, "A music teacher nearing retirement",
        "An instructor invites past pupils to gather unfinished compositions to decide which should be left unfinished.",
        "A former pupil writing through a career break", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_LONG_ROUTE_PAY(
        "Long Route Pay", Genre.DRAMA, 26, "A school bus driver",
        "Drivers use a new schedule's reduced breaks to discuss who should take over the least profitable stop.",
        "A driver training for a license upgrade", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_BORROWED_STAGE_BOARDS(
        "Borrowed Stage Boards", Genre.DRAMA, 15, "A theater carpenter",
        "As a theater closes, its carpenters decide whether to donate old stage boards or build another space from them.",
        "A stagehand organizing a cooperative", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_MY_MOTHER_S_LATE_CLASS(
        "My Mother's Late Class", Genre.DRAMA, 25, "An adult literacy worker",
        "A teacher searches for ways to keep an evening class open for its youngest member's working mother.",
        "A community meal volunteer", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_THE_FINAL_VEGETABLE_ORDER(
        "The Final Vegetable Order", Genre.DRAMA, 19, "A market buyer",
        "A hospital food buyer places a last commission with an old family supplier and confronts the assumptions that sustained the contract.",
        "A kitchen assistant proposing a new route for the supplier", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_WHITE_CLOTH_RECORD(
        "White Cloth Record", Genre.DRAMA, 22, "A conservator's assistant",
        "A trades educator traces the stories of retired workers through the uniforms they donate.",
        "A museum volunteer drawing up donation terms", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_THE_QUARRY_CLUBHOUSE(
        "The Quarry Clubhouse", Genre.DRAMA, 33, "A retiring surveyor",
        "An old quarry site's clubhouse becomes a meeting point for workers deciding whether to finance a trade museum.",
        "A local carpenter with a workshop on the lease", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_SUNDAYS_AT_THE_COPYSHOP(
        "Sundays at the Copyshop", Genre.DRAMA, 16, "A copy shop operator",
        "A shop owner considers selling a low-margin business after regular customers explain why they print their family records there.",
        "A teen learning bookkeeping through the shop", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_AN_EMPTY_DEPOT_OFFICE(
        "An Empty Depot Office", Genre.DRAMA, 26, "A bus operations retiree",
        "An empty depot office is being let to a private company and three former workers want it preserved for training.",
        "A new driver who works from home between shifts", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_ONE_THEATER_SURVIVES(
        "One Theater Survives", Genre.DRAMA, 22, "A projectionist",
        "Three projectionists negotiate shared union shifts when only one cinema remains open in their district.",
        "A trainee who has only operated digital projectors", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_A_NOTE_ON_THE_GATE(
        "A Note on the Gate", Genre.DRAMA, 30, "A housing caseworker",
        "A community worker receives letters about a demolished gate and discovers that it helped residents recognize their own safety boundaries.",
        "A former resident who remembers the gate's first color", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_FOUR_SETS_OF_DISHES(
        "Four Sets of Dishes", Genre.DRAMA, 13, "A restaurant owner retiring",
        "Relatives choose what to do with spare dishes from a restaurant before the lease passes to someone else.",
        "A daughter who wants to keep a single weekly service", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_THE_LAST_DRUM_REPAIR(
        "The Last Drum Repair", Genre.DRAMA, 22, "A traditional drum repairer",
        "An elderly repairer prepares the last drum for a festival while deciding whether their new pupil can take over the trade.",
        "A musician returning after several years away", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_ONE_MONTH_AT_LOW_WATER(
        "One Month at Low Water", Genre.DRAMA, 23, "A village irrigation caretaker",
        "A caretaker lets neighboring farmers divide limited irrigation hours by lessons learned in earlier shortages.",
        "A first-season grower who risks losing the smallest crop", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_A_LONG_BALANCING_ACT(
        "A Long Balancing Act", Genre.DRAMA, 22, "A regional circus bookkeeper",
        "A bookkeeper attempts to preserve jobs after a circus gives away its least-used equipment.",
        "A longtime performer considering retirement", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_THE_CLERK_FOR_A_DAY(
        "The Clerk for a Day", Genre.DRAMA, 29, "A school office volunteer",
        "A replacement clerk discovers how many unpaid tasks a former clerk completed and asks staff to share them.",
        "A teaching aide coordinating attendance", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_PATCH_THE_SUNSHADE(
        "Patch the Sunshade", Genre.DRAMA, 27, "A playground maintenance worker",
        "A parents' group divides funding between playground accessibility and replacing a leaking shade canopy.",
        "A pupil's grandparent handling repairs each summer", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_THE_WINTER_CHOIR_AUDITION(
        "The Winter Choir Audition", Genre.DRAMA, 13, "A school choir coach",
        "A coach changes their last audition process when they learn some regular pupils can't travel in winter evenings.",
        "A trainee accompanist keeping the new venue open", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_UNDER_THE_COFFEE_COUNTER(
        "Under the Coffee Counter", Genre.DRAMA, 20, "A café manager",
        "A new barista keeps finding unpaid receipts tucked under a counter from customers who live nearby.",
        "A retiree documenting the café's earliest customers", StoryProductionScope.LEAN, "Reva Vakkalanka",
    ),
    DRAMA_FIRST_NIGHT_AT_THE_REFUGE(
        "First Night at the Refuge", Genre.DRAMA, 22, "A hostel cook",
        "A cook adjusting to shorter hours shares a meal plan with new evacuees who each remember a different version of the dish.",
        "A kitchen volunteer translating portions", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_A_FILM_WITHOUT_SEATS(
        "A Film Without Seats", Genre.DRAMA, 26, "A local film organizer",
        "A projection club evaluates whether to save more screenings or have fewer, fully accessible events.",
        "A caretaker redesigning a sports hall", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_PENCIL_ON_A_MEALBOX(
        "Pencil on a Mealbox", Genre.DRAMA, 28, "A lunch service employee",
        "Families exchange handwritten comments on the meals sent home, forcing a cook to decide what feedback to keep private.",
        "A nutrition adviser juggling the new requests", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_MY_FATHER_S_WEATHER_BOARD(
        "My Father's Weather Board", Genre.DRAMA, 20, "A community volunteer weather reader",
        "A daughter relaunches an informal weather noticeboard after watching her father struggle to write every winter forecast.",
        "A shopkeeper willing to lend a new board", StoryProductionScope.LEAN, "Reva Vakkalanka",
    ),
    DRAMA_HOLES_IN_THE_STAGE(
        "Holes in the Stage", Genre.DRAMA, 35, "A performance hall caretaker",
        "A retired theater has been used to host school meals and the caretaker must choose which traces of each use to preserve.",
        "A former actor volunteering as a cook", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_A_SEAT_AT_THE_LAST_WEIGH_IN(
        "A Seat at the Last Weigh-In", Genre.DRAMA, 19, "A market inspector",
        "A rural weights officer learns vendors are giving up their old scales while their customary allowances survive.",
        "A stall assistant who likes both systems", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_THE_SPARE_CLOTHESLINE(
        "The Spare Clothesline", Genre.DRAMA, 28, "A community laundry worker",
        "Residents plan new laundry breaks when a communal laundromat loses its courtyard lines.",
        "A tenant who works night shifts", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_PHOTOGRAPHS_WITHOUT_A_WALL(
        "Photographs Without a Wall", Genre.DRAMA, 32, "A community gallery curator",
        "People whose photographs are removed from a community hall decide to share their prints with audiences in living rooms.",
        "A mute former photographer returning to the gallery", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_AFTER_THE_HARVEST_LETTER(
        "After the Harvest Letter", Genre.DRAMA, 14, "A field labor organizer",
        "A letter sent at harvest reveals why some workers stayed away the week a cooperative needed them most.",
        "A farm bookkeeper who moved away before the disputes", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_STATION_TEA_AT_MIDNIGHT(
        "Station Tea at Midnight", Genre.DRAMA, 29, "A railway retiree",
        "Staff from a demobilized night route trade their last shift stories before a station cafeteria switches to breakfast service.",
        "A station café attendant taking new hours", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_LEARNING_TO_RETURN_TOOLS(
        "Learning to Return Tools", Genre.DRAMA, 22, "A lending library technician",
        "A community repair teacher tracks lent tools to rebuild a class funded by people who no longer visit it.",
        "A welder who taught the original class", StoryProductionScope.LEAN, "Reva Vakkalanka",
    ),
    DRAMA_THE_GRAY_CABINET(
        "The Gray Cabinet", Genre.DRAMA, 21, "A regional records librarian",
        "A municipal cabinet preserved through a flood holds handwritten grievance records that residents disagree about displaying.",
        "A council collections officer running the first exhibition", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_A_PENSION_BEFORE_FRIDAY(
        "A Pension Before Friday", Genre.DRAMA, 21, "An estate caseworker",
        "Workers approaching retirement share what delayed deposits cost their families while organizing a weekly legal clinic.",
        "A local court volunteer", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_ATTENDANCE_AT_DAWN(
        "Attendance at Dawn", Genre.DRAMA, 27, "A shift-work study coordinator",
        "Adult students try to keep their group intact when a class loses its once reliable early morning bus link.",
        "A route planner reviewing the bus usage matrix", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_THE_RETURNED_COAT(
        "The Returned Coat", Genre.DRAMA, 21, "A uniform mender",
        "A coat sent back to a municipal uniform room helps document people who worked for a service under several names.",
        "A records assistant tracing payroll surnames", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    ACTION_GLASS_ROOF_ROUTE(
        "Glass Roof Route", Genre.ACTION, 36, "A safety inspector",
        "An office tower must be evacuated through the roof after a repair incident blocks both lift cores.",
        "An apprentice who knows an unused service ledge", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    ACTION_BEFORE_THE_LOCKS_CLOSE(
        "Before the Locks Close", Genre.ACTION, 30, "A repair dispatcher",
        "A support crew must cross a chain of closing locks to retrieve a floating maintenance station.",
        "A lock-master requesting an emergency override", StoryProductionScope.STANDARD, "Tarun Narla",
    ),
    ACTION_NO_ROOM_TO_TURN(
        "No Room to Turn", Genre.ACTION, 19, "A mobile library driver",
        "A library van becomes the only transport for a mountain settlement during a long road closure.",
        "A librarian who knows the settlement's isolated households", StoryProductionScope.LEAN, "Vikram Enuganti",
    ),
    ACTION_BREAKWATER_RUN(
        "Breakwater Run", Genre.ACTION, 15, "A rescue runner",
        "A seafront competition turns into a rescue when spectators are trapped on a breakwater at high tide.",
        "A medic who can reach the stones only by harbor launch", StoryProductionScope.LEAN, "Nila Sudhakar",
    ),
    ACTION_FLOOD_DEPOT(
        "Flood Depot", Genre.ACTION, 42, "A train fleet caretaker",
        "Workers must move engines from a depot before water reaches the last usable siding.",
        "A freight planner clearing room on a rival railway's rails", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    ACTION_LAST_SHUTTLE_NORTH(
        "Last Shuttle North", Genre.ACTION, 27, "An airport shuttle mechanic",
        "A stranded terminal dispatches a rebuilt bus to reunite passengers with the only working rail station.",
        "A terminal volunteer managing the slowest travelers", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    ACTION_THE_MARBLE_RAMP(
        "The Marble Ramp", Genre.ACTION, 27, "A museum rigger",
        "A falling sculpture blocks a museum's evacuation route while a storm breaks through its roof.",
        "A collections registrar who knows the hidden freight ramp", StoryProductionScope.STANDARD, "Nila Sudhakar",
    ),
    ACTION_RED_FLAG_OUT(
        "Red Flag Out", Genre.ACTION, 45, "A ski rescue instructor",
        "A junior ski patrol team risks its qualifying run to evacuate a ridge after a warning marker goes down.",
        "A skier who saw the slide begin", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_EMPTY_RESERVOIR(
        "Empty Reservoir", Genre.ACTION, 41, "A waterworks repair planner",
        "A small crane crew descends a drained reservoir to lift a pump before water service fails in three towns.",
        "A dockworker who can adapt unfamiliar lifting gear", StoryProductionScope.AMBITIOUS, "Tarun Narla",
    ),
    ACTION_ROCKFALL_RELAY(
        "Rockfall Relay", Genre.ACTION, 32, "A trail ranger",
        "Rescuers carry supplies upriver while new rockfalls force the rendezvous point to move every twenty minutes.",
        "A rafting guide crossing the river at each new marker", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    ACTION_GREEN_BOAT_LIGHT(
        "Green Boat Light", Genre.ACTION, 28, "A night patrol dispatcher",
        "A defunct channel light lures delivery barges into a dangerous inlet until crews coordinate a rescue.",
        "A live-aboard mechanic who can move the last salvage boat", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_ONE_LIFT_LEFT(
        "One Lift Left", Genre.ACTION, 18, "A tower evacuation lead",
        "A base crew saves the final working lift for a medical team while other occupants descend scaffolding.",
        "A rigging inspector who can stabilize the exterior landings", StoryProductionScope.LEAN, "Chandra Gade",
    ),
    ACTION_BURIED_JUNCTION(
        "Buried Junction", Genre.ACTION, 15, "A regional switch coordinator",
        "Rail crews convert a buried spur into a temporary passenger line after a washout closes the main route.",
        "A train crew leader ready to take the slowest train through first", StoryProductionScope.LEAN, "Tarun Narla",
    ),
    ACTION_SPARE_SHELTER_RUN(
        "Spare Shelter Run", Genre.ACTION, 29, "A bus route supervisor",
        "A failing trolley wire traps evacuation buses behind a flooded intersection during a stadium concert.",
        "A tow driver opening an abandoned service lane", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_THE_HARBOR_RESET(
        "The Harbor Reset", Genre.ACTION, 34, "A container crane electrician",
        "A city loses its cargo computer at high tide and operators rebuild the sailing order from paper labels.",
        "A deck supervisor mapping urgent shipments by hand", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    ACTION_HAZARD_RIBBON(
        "Hazard Ribbon", Genre.ACTION, 37, "A tunnel survey chief",
        "The team must re-mark an emergency tunnel after a maintenance incident strips its direction signs.",
        "A repair diver who can inspect the waterlogged side passage", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_FROST_COUNT(
        "Frost Count", Genre.ACTION, 24, "A convoy snow scout",
        "A remote winter convoy discovers a warning hut empty and relies on its newest driver to choose a route.",
        "A shelter keeper attempting to reach the convoy from the far side", StoryProductionScope.LEAN, "Tarun Narla",
    ),
    ACTION_SAFE_MIDPOINT(
        "Safe Midpoint", Genre.ACTION, 22, "A bridge maintenance driver",
        "A runaway roadwork trailer blocks a causeway between two waves of evening commuters.",
        "A traffic assistant who can stop vehicles from the far island", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_NINETY_STEPS_UP(
        "Ninety Steps Up", Genre.ACTION, 38, "An event marshal",
        "A crowded music hall's elevator fails and volunteers turn the lighting staircase into an evacuation route.",
        "A lighting tech creating safe illumination with spare fixtures", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_COLD_START_RUN(
        "Cold Start Run", Genre.ACTION, 45, "A rescue equipment intern",
        "A flooded power yard needs one old engine to start manually before a clinic loses refrigeration.",
        "A retired technician who recognizes the unusual motor", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_OVER_THE_SWITCHBACKS(
        "Over the Switchbacks", Genre.ACTION, 29, "A nervous convoy pilot",
        "Five trucks descend a congested mountain route using a fragile radio relay and one clear checkpoint.",
        "A road patrol worker moving fallen branches ahead of the run", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_THE_LOST_LANDING_BELL(
        "The Lost Landing Bell", Genre.ACTION, 45, "A river mooring worker",
        "Three ferry boats arrive for a festival but the overloaded landing can't signal which should berth first.",
        "A volunteer dispatcher coordinating boats from the opposite quay", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_WRECK_AT_MARKER_FIVE(
        "Wreck at Marker Five", Genre.ACTION, 41, "A river search supervisor",
        "A rowing crew disappears near a submerged wreck and currents force rescuers to approach from two sides.",
        "A rowing coach who trained the missing crew on that bend", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_THE_THIRD_PIER_CRANE(
        "The Third Pier Crane", Genre.ACTION, 32, "A ship lift operator",
        "A broken pier traps a crew on its platform and the only usable crane is midway through a heavy cargo lift.",
        "A dock scheduler willing to give up the last outbound berth", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_THE_CABLE_SCHEDULE(
        "The Cable Schedule", Genre.ACTION, 34, "An electrical foreman",
        "A new cable route must be installed across a river before a flash flood takes out the remaining span.",
        "A community planner coordinating emergency generators", StoryProductionScope.STANDARD, "Chandra Gade",
    ),
    ACTION_DUNE_SCHOOL_BUS(
        "Dune School Bus", Genre.ACTION, 44, "A civil rescue dispatcher",
        "A school coach takes a wrong service road during a dust advisory and local teams follow fading wheel marks.",
        "A vehicle inspector familiar with the coach's limited range", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    ACTION_ROOF_SPAN(
        "Roof Span", Genre.ACTION, 44, "A market hall caretaker",
        "A torn section of roof traps a crew above the shops during a night of heavy rain.",
        "A shop owner who remembers a locking panel from its installation", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_SECOND_TRY_AT_THE_CAUSEWAY(
        "Second Try at the Causeway", Genre.ACTION, 32, "A utility convoy driver",
        "A convoy returns to the causeway after failing an earlier attempt and finds that its return path is already underwater.",
        "A flood forecaster tracking how quickly the gates can be opened", StoryProductionScope.STANDARD, "Vikram Enuganti",
    ),
    ACTION_CLEARWATER_CHAIN(
        "Clearwater Chain", Genre.ACTION, 40, "A floating crane operator",
        "Workers rig a chain of pontoons after a workboat collapses a narrow riverside platform used by medics.",
        "A boat engineer who can move replacement supports from one remaining berth", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    ACTION_THE_CRATE_RUNNER(
        "The Crate Runner", Genre.ACTION, 34, "A track official",
        "A running club evacuates its river trail while a jammed storage gate blocks access to the only dry route.",
        "A municipal garage worker adapting a handcart as a transport", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_HOTEL_STAIR_RESCUE(
        "Hotel Stair Rescue", Genre.ACTION, 37, "A building safety trainer",
        "A smoke-free evacuation drill becomes a real rescue after a mechanical fault leaves a stairwell dark and blocked.",
        "A veteran porter with a handwritten diagram of basement doors", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    ACTION_DRY_MARINA(
        "Dry Marina", Genre.ACTION, 38, "A rescue pump technician",
        "An old pumping station fails during dredging and workers must save equipment before the marina refills.",
        "A former diver who can find the intake in blind water", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_PRESSURE_GATE(
        "Pressure Gate", Genre.ACTION, 38, "A canal civil engineer",
        "Maintenance equipment has lodged in a gate whose backup controls only open from the submerged side.",
        "A rescue team captain prepared to rig an alternate control line", StoryProductionScope.AMBITIOUS, "Chandra Gade",
    ),
    ACTION_THE_ISLAND_CROSSING(
        "The Island Crossing", Genre.ACTION, 41, "A cable ferry attendant",
        "A cable ferry loses power while transporting a field clinic team, stranding both halves of an island evacuation plan.",
        "An island nurse managing arrival schedules from the far bank", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_MOORING_SPACE_NINE(
        "Mooring Space Nine", Genre.ACTION, 25, "A harbor operations trainee",
        "A new trainee must reroute workboats around a loose mooring platform before incoming traffic reaches the bay.",
        "A harbor ranger clearing a secondary channel", StoryProductionScope.STANDARD, "Nila Sudhakar",
    ),
    ACTION_DRIFT_LINE(
        "Drift Line", Genre.ACTION, 25, "A lakeside rescue diver",
        "A stranded research raft follows a wind line toward water where the rescue boat can no longer maneuver.",
        "A meteorology technician estimating the last workable launch", StoryProductionScope.STANDARD, "Tarun Narla",
    ),
    ACTION_BLACKOUT_MARKET_RUN(
        "Blackout Market Run", Genre.ACTION, 34, "A night market marshal",
        "A failed substation cuts signal across a market district just as a vehicle blocks its planned exit.",
        "A utility technician identifying which lights can be restored", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_UNUSED_LIFT_ROUTE(
        "Unused Lift Route", Genre.ACTION, 30, "A hill depot maintenance lead",
        "A warehouse crew must bring supplies down a broken goods lift service path before the outdoor temperature drops.",
        "A storekeeper checking which packages need immediate transport", StoryProductionScope.STANDARD, "Tarun Narla",
    ),
    ACTION_THE_LONG_CARRY(
        "The Long Carry", Genre.ACTION, 38, "A race medic",
        "A storm isolates five route checkpoints during a race and medics must combine mismatched teams into one moving aid station.",
        "A bus driver coordinating arrivals at the former finish", StoryProductionScope.AMBITIOUS, "Nila Sudhakar",
    ),
    ACTION_RAILS_BEFORE_RAIN(
        "Rails Before Rain", Genre.ACTION, 43, "A hillside rail volunteer",
        "Rail crews raise an abandoned station platform to evacuate a flooded tourist town before fresh rain returns.",
        "A local carpenter reconstructing the platform's support frame", StoryProductionScope.AMBITIOUS, "Vikram Enuganti",
    ),
    COMEDY_THE_ANNUAL_PHOTOCOPY(
        "The Annual Photocopy", Genre.COMEDY, 25, "A secretary",
        "A civic report copied out of order has each committee declaring it wrote the same speech.",
        "A newly elected chair", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_LAST_YEAR_S_BANNER(
        "Last Year's Banner", Genre.COMEDY, 29, "A sports planner",
        "A club reuses a banner announcing the wrong anniversary and schedules enough events to make it statistically true.",
        "A club historian", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_BORROWED_MICROPHONE(
        "Borrowed Microphone", Genre.COMEDY, 31, "A municipal clerk",
        "Several community speakers take the same wireless mic, broadcasting separate meetings to one audience.",
        "A hired sound mixer", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_THE_NOISE_MAP(
        "The Noise Map", Genre.COMEDY, 34, "A street musician",
        "A council instrument survey becomes a parade when musicians interpret it as a lineup roster.",
        "A noise technician", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_SPOONS_BEFORE_FORKS(
        "Spoons Before Forks", Genre.COMEDY, 33, "A trainee waiter",
        "A catering team has an entire afternoon to hide that forty place settings contain only dessert spoons.",
        "A bride's uncle who works in hospitality", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_NO_ONE_BOOKED_AN_ACTOR(
        "No One Booked an Actor", Genre.COMEDY, 27, "A library fundraiser",
        "A live murder-mystery fundraiser accidentally casts its suspects from library volunteers watching the reading.",
        "A volunteer actor filling in for a librarian", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_THE_HISSING_SURVEY(
        "The Hissing Survey", Genre.COMEDY, 13, "A park volunteer",
        "A public meeting debating a council fountain hears a suspicious hiss from a volunteer's rain jacket.",
        "A groundskeeper", StoryProductionScope.LEAN, "Neel Ponnuru",
    ),
    COMEDY_WHICH_BELL_IS_OURS(
        "Which Bell Is Ours", Genre.COMEDY, 25, "An apartment concierge",
        "Residents answer the wrong doorbells for a week because a new security manual uses optimistic numbering.",
        "A panel installer", StoryProductionScope.STANDARD, "Neel Ponnuru",
    ),
    COMEDY_EIGHT_STAGES_FOR_LUNCH(
        "Eight Stages for Lunch", Genre.COMEDY, 24, "A food critic",
        "A cafeteria's new service process opens an accidental eight-stage route between lunch and the cutlery.",
        "A school catering lead", StoryProductionScope.LEAN, "Neel Ponnuru",
    ),
    COMEDY_LATER_THAN_LATE(
        "Later Than Late", Genre.COMEDY, 15, "An office messenger",
        "A dispatch office starts using rival clocks and labels every delivery late twice.",
        "A shopkeeper with one accurate clock", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_PLEASE_QUEUE_BEHIND_ME(
        "Please Queue Behind Me", Genre.COMEDY, 25, "A contest registrar",
        "Volunteers set up a queue that turns back on itself and opens a second competition outside.",
        "A strategic competitor", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_THE_RUBBER_STAMP_CLUB(
        "The Rubber Stamp Club", Genre.COMEDY, 29, "A city desk clerk",
        "A payroll clerk committee chooses a stamp so large it covers every new signature.",
        "An archivist eager to preserve the first vote", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_DRESSING_ROOM_DEBATE(
        "Dressing Room Debate", Genre.COMEDY, 13, "An amateur actor",
        "An audience votes on the play's ending before the cast has learned it is performing a comedy.",
        "A stage manager with a script of cues", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_TENT_THREE(
        "Tent Three", Genre.COMEDY, 26, "A camp equipment clerk",
        "Wedding campers and a scouting troop share tent numbers and keep trying to return each other's equipment.",
        "A survival instructor", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_NO_ROOM_FOR_THE_JUDGE(
        "No Room for the Judge", Genre.COMEDY, 25, "A cake contest captain",
        "A judging hall fits all its entries except the judge's chair and the contestants improvise an auction.",
        "A retired furniture maker", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_TRIED_AND_TRUE_RECIPE(
        "Tried and True Recipe", Genre.COMEDY, 23, "A local recipe columnist",
        "A town's oldest stew recipe was copied from a label that no longer agrees with the town's annual judging criteria.",
        "A young cook defending the new version", StoryProductionScope.STANDARD, "Neel Ponnuru",
    ),
    COMEDY_THE_GREEN_FORM(
        "The Green Form", Genre.COMEDY, 18, "An office support worker",
        "A batch of green forms from two departments makes a powerful grant clerk distribute small prizes as traffic permits.",
        "A driver's license instructor", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_FRIDAY_REMOVAL_COMPANY(
        "Friday Removal Company", Genre.COMEDY, 14, "A landlord's agent",
        "The wrong removal truck returns everything in the same order to a busier flat in the next building.",
        "A tenant whose unpacking reveals the mistake", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_BISCUIT_PROOFREADING(
        "Biscuit Proofreading", Genre.COMEDY, 28, "A council proofreader",
        "A parent group uses biscuits to mark corrections and the school sends invitations spelling three incorrect names with crumbs.",
        "A visiting teacher", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_LIFT_MUSIC_ONLY(
        "Lift Music Only", Genre.COMEDY, 21, "A facilities trainee",
        "Elevator music announces open auditions in a neighboring building and its regular passengers turn up to sing.",
        "A volunteer audio engineer", StoryProductionScope.LEAN, "Pranavi Kota",
    ),
    COMEDY_FORMAL_COMPLAINT_DEPARTMENT(
        "Formal Complaint Department", Genre.COMEDY, 28, "A school governor",
        "A junior council invites only official complaints and has to process compliments as evidence of suspicious conduct.",
        "A clerk who created the complaint categories", StoryProductionScope.STANDARD, "Neel Ponnuru",
    ),
    COMEDY_NO_SINGING_BEFORE_FIVE(
        "No Singing Before Five", Genre.COMEDY, 29, "A baker's neighbor",
        "A noise agreement sends a choir to a bakery just as it begins a silent tasting.",
        "A substitute music coach", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_MY_BICYCLE_PROBABLY(
        "My Bicycle, Probably", Genre.COMEDY, 16, "An insurance assistant",
        "Six bikes have identical records and the insurer asks each claimed owner to deduce theirs by its ride.",
        "A volunteer bike mechanic", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_THE_IMPOSSIBLE_MEDAL_TABLE(
        "The Impossible Medal Table", Genre.COMEDY, 28, "A sports reporter",
        "A community gala swaps the names of sports and medals while someone tries to restore its order from handwritten results.",
        "A volunteer marshal", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_PICTURE_NOT_INCLUDED(
        "Picture Not Included", Genre.COMEDY, 13, "An exhibition planner",
        "Empty frames replace shipped paintings at an opening and guests offer better descriptions than the missing pictures.",
        "A curator who has seen the lost work", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_THE_PANCAKE_CEREMONY(
        "The Pancake Ceremony", Genre.COMEDY, 18, "A parks planner",
        "An inaugural breakfast combines an award ceremony with an emergency pancake shortage and no seated guests.",
        "A school caterer", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_HAT_SWAP_BEFORE_SEVEN(
        "Hat Swap Before Seven", Genre.COMEDY, 27, "A laundromat owner",
        "A washing batch swaps the identical ceremonial hats of every official at a choir festival.",
        "A uniform seller who knows the stitching", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_THE_FREE_CHAIR_TEST(
        "The Free Chair Test", Genre.COMEDY, 35, "An amateur set designer",
        "A newspaper review of borrowed chairs prompts every club in town to demand a chair having exactly the same defect.",
        "An upholsterer", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    COMEDY_WRONG_SEAT_RIGHT_SHOW(
        "Wrong Seat, Right Show", Genre.COMEDY, 34, "A theater supervisor",
        "Two audiences arrive for different events and everybody decides the unwanted show was the intended one.",
        "An event promoter", StoryProductionScope.STANDARD, "Neel Ponnuru",
    ),
    COMEDY_LAMP_NUMBER_FOUR(
        "Lamp Number Four", Genre.COMEDY, 35, "A household appliance rep",
        "A garage sale lists estate lighting under wrong serials and six buyers begin competing for one visibly ordinary lamp.",
        "An auction runner", StoryProductionScope.STANDARD, "Neel Ponnuru",
    ),
    COMEDY_ASK_BEFORE_LEAVING(
        "Ask Before Leaving", Genre.COMEDY, 28, "A subway announcer",
        "A recorded voice asks passengers leaving a station to hand their questions to someone else.",
        "A platform volunteer", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_SIX_FREE_LESSONS(
        "Six Free Lessons", Genre.COMEDY, 26, "A swimming instructor",
        "Club forms promise new swimmers a home lesson and instructors try to convert a series of hallways into pools.",
        "A building manager", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_NO_DOG_IN_THE_BOOTH(
        "No Dog in the Booth", Genre.COMEDY, 33, "A community radio volunteer",
        "The famous silent station mascot must replace the vocal one when the microphones suddenly start working.",
        "A night engineer", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_WHAT_WAS_IN_THE_BUCKET(
        "What Was in the Bucket", Genre.COMEDY, 28, "A civic maintenance apprentice",
        "A mislabeled demonstration bucket makes the mayor judge a cleaning team on its drawing skills.",
        "A local cartoonist", StoryProductionScope.STANDARD, "Pranavi Kota",
    ),
    COMEDY_BOOK_NOT_FOR_SALE(
        "Book Not For Sale", Genre.COMEDY, 25, "A town bookstore manager",
        "A bookstore's raffle book is purchased by someone who will only return it if they win the raffle themselves.",
        "A regular customer", StoryProductionScope.STANDARD, "Sathya Korrapati",
    ),
    COMEDY_BENCH_NUMBER_ELEVEN(
        "Bench Number Eleven", Genre.COMEDY, 24, "An outdoor performance director",
        "The town's only public bench being repaired becomes the stage for every group denied a rehearsal hall.",
        "A volunteer bench carpenter", StoryProductionScope.LEAN, "Neel Ponnuru",
    ),
    COMEDY_SECOND_HAND_WEATHER(
        "Second-Hand Weather", Genre.COMEDY, 22, "A local weather presenter",
        "A street fair adopts last week's weather bulletin as a schedule of performances.",
        "A hot drinks seller", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_THE_LOST_BADGE(
        "The Lost Badge", Genre.COMEDY, 13, "A conference host",
        "An assistant host drops an all-area badge and people start treating any badge lanyard as a VIP pass.",
        "A festival receptionist", StoryProductionScope.LEAN, "Sathya Korrapati",
    ),
    COMEDY_HOLD_THE_LAST_DOOR(
        "Hold the Last Door", Genre.COMEDY, 25, "A reunion organizer",
        "Two families accidentally organize the same surprise reunion and the volunteers cannot reveal the door they entered.",
        "A former doorkeeper", StoryProductionScope.LEAN, "Vamsi Sajja",
    ),
    COMEDY_THE_MYSTERY_CAKE_TABLE(
        "The Mystery Cake Table", Genre.COMEDY, 28, "A county fair steward",
        "Without labels every entrant is asked to choose and describe the cake they believe they baked.",
        "A guest food writer", StoryProductionScope.STANDARD, "Vamsi Sajja",
    ),
    ROMANCE_TEN_STEPS_PAST_THE_HILL(
        "Ten Steps Past the Hill", Genre.ROMANCE, 29, "A tour bus scheduler",
        "Two guides take the long route to argue about the view and avoid their last goodbyes.",
        "A visitor center planner", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_SOMEONE_SAVED_MY_SEAT(
        "Someone Saved My Seat", Genre.ROMANCE, 27, "A part-time usher",
        "Two concert patrons volunteer for the same empty chair throughout a renovation.",
        "A concert photographer", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_COLOR_OF_THE_KEY(
        "Color of the Key", Genre.ROMANCE, 27, "A locksmith's apprentice",
        "Two people with spare keys to separate abandoned studios decide to share the one surviving workspace.",
        "A potter", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_A_LAMP_FOR_THE_WINDOW(
        "A Lamp for the Window", Genre.ROMANCE, 18, "A theater scenic painter",
        "Two painters help a host restore an old lamp long used as a nightly signal from a rehearsal space.",
        "A lighting technician", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_SWITCHBOARDS_IN_SUMMER(
        "Switchboards in Summer", Genre.ROMANCE, 19, "A telephone repair worker",
        "Two phone booth restorers uncover private recordings they once used as excuses to call each other.",
        "A theater usher", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_WE_MET_IN_THE_MARGIN(
        "We Met in the Margin", Genre.ROMANCE, 23, "A bookshop manager",
        "Two collectors find notes left in the same used atlas and trace the trips neither took alone.",
        "A travel columnist", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_EXTRA_DAY_IN_TOWN(
        "Extra Day in Town", Genre.ROMANCE, 14, "A walking-tour host",
        "Two summer visitors stay to repair the lodging's garden gate and postpone their separate coach rides.",
        "A visiting furniture maker", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_THE_SPARE_WEDDING_GLASS(
        "The Spare Wedding Glass", Genre.ROMANCE, 16, "A jeweler's assistant",
        "Two divorced friends help rebuild fragile wedding tableware for someone else and renegotiate their own plans.",
        "A glass polisher", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_RARE_MORNING_RAIN(
        "Rare Morning Rain", Genre.ROMANCE, 18, "A community weather recorder",
        "Two friends continue to exchange notes from a rain gauge after the novelty of sharing a hobby wears off.",
        "A landscape photographer", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_WHEN_THE_CURTAINS_TURN(
        "When the Curtains Turn", Genre.ROMANCE, 25, "A cinema projectionist",
        "Two returning team members paint new curtains for a cinema and agree to stop restoring everything exactly.",
        "A stage designer", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_THE_WRONG_GOODNIGHT(
        "The Wrong Goodnight", Genre.ROMANCE, 26, "A subtitling assistant",
        "Two voice actors record opposing translations for a movie farewell and begin writing their own ending.",
        "A dubbing director", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_RIDE_THE_LONGER_LOOP(
        "Ride the Longer Loop", Genre.ROMANCE, 21, "A bicycle tour sales clerk",
        "Two cyclists choose a slower route while delivering a shared bicycle to a new owner.",
        "A wheel builder", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    ROMANCE_THE_QUIET_TRAIN_WINDOW(
        "The Quiet Train Window", Genre.ROMANCE, 32, "A railway artist",
        "A mural painter and an inherited railway guide collect stories through windows that no longer open.",
        "A preservation planner", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_RECEIPTS_FOR_FLOWERS(
        "Receipts for Flowers", Genre.ROMANCE, 31, "A delivery counter clerk",
        "A flower receipt brings two old colleagues together at the shared garden their shop used to supply.",
        "A municipal gardener", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_THE_SMALL_MAP_PRINT(
        "The Small Map Print", Genre.ROMANCE, 22, "A printmaker",
        "Two map makers exchange simplified travel maps for different routes and decide to draw one destination together.",
        "A route surveyor", StoryProductionScope.LEAN, "Aarav Kesiraju",
    ),
    ROMANCE_TIED_TO_TOMORROW(
        "Tied to Tomorrow", Genre.ROMANCE, 26, "A uniform tailor",
        "Two theater costumers return borrowed clothes sold to pay for an unsuccessful show and reopen the project.",
        "A wardrobe sorter", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_A_PAIR_OF_WHITE_GLOVES(
        "A Pair of White Gloves", Genre.ROMANCE, 29, "A collections registrar",
        "Two museum registrars agree to deliver one loan themselves and learn why everyone assumed they were competing.",
        "A paper conservator", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_OUR_APARTMENT_S_VIEW(
        "Our Apartment's View", Genre.ROMANCE, 27, "A housing coordinator",
        "Residents could save their roof garden through opposite renovations and revisit why they first shared the plot.",
        "A gardener who plans to move", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_A_WAITING_ROOM_OF_LEAVES(
        "A Waiting Room of Leaves", Genre.ROMANCE, 27, "A clinic gardener",
        "Two carers restore a neglected waiting room garden on alternating schedules and meet only when it rains.",
        "A medical records clerk", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_THE_BALCONY_FILM_CLUB(
        "The Balcony Film Club", Genre.ROMANCE, 26, "A cinema booker",
        "Two neighbors revive an old balcony film club and worry their growing partnership will be mistaken for nostalgia.",
        "A home movie archivist", StoryProductionScope.STANDARD, "Aarav Kesiraju",
    ),
    ROMANCE_IF_THE_BRIDGE_REOPENS(
        "If the Bridge Reopens", Genre.ROMANCE, 17, "A bus dispatcher",
        "Two residents on opposite sides of a canal adjust their plans after a footbridge they blamed for late visits reopens.",
        "A volunteer relief conductor", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_THAT_REPAIR_INVOICE(
        "That Repair Invoice", Genre.ROMANCE, 25, "A repair café volunteer",
        "A musician and a repair worker argue over returning a repaired instrument while pretending the problem is billing.",
        "A retired composer", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_THE_LETTERPRESS_TIMETABLE(
        "The Letterpress Timetable", Genre.ROMANCE, 27, "A typographic apprentice",
        "Two letterpress operators print separate timetables for a new routine and decide they want fewer different lists.",
        "A bookbinding instructor", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_SOUND_THROUGH_THE_APARTMENT(
        "Sound Through the Apartment", Genre.ROMANCE, 26, "A sound recordist",
        "Two recordists in neighboring rooms identify each other by clues in unfinished soundtracks.",
        "A foley artist", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_WARM_BUNS_AT_THREE(
        "Warm Buns at Three", Genre.ROMANCE, 15, "A bakery shift worker",
        "A carefully timed bun delivery crosses two adults' unexpected ambitions to leave the neighborhood.",
        "A street market steward", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_THE_WEEKDAY_ASSEMBLY(
        "The Weekday Assembly", Genre.ROMANCE, 16, "A museum carpenter",
        "Two gallery carpenters stretch the work on a small display because neither will admit relying on the other.",
        "A storage label designer", StoryProductionScope.LEAN, "Maya Nallapudi",
    ),
    ROMANCE_MY_NEXT_SHARED_KITCHEN(
        "My Next Shared Kitchen", Genre.ROMANCE, 21, "A community cafeteria volunteer",
        "Two kitchen organizers write competing plans for the same afternoon class and settle on a night meal together.",
        "A local nutritionist", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_THE_BLUE_TRAVEL_DIARY(
        "The Blue Travel Diary", Genre.ROMANCE, 18, "A guidebook illustrator",
        "Two travel illustrators agree to use one old diary and realize it belongs to a friend who knew both of them.",
        "A secondhand book clerk", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_THE_BENCH_ACROSS_THE_WATER(
        "The Bench Across the Water", Genre.ROMANCE, 31, "A municipal carpenter",
        "A walker requests an accessible bench near a ferry and the carpenter sees more in the commission than a place to sit.",
        "A community route adviser", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_SOMEONE_SAW_THE_PAINTING(
        "Someone Saw the Painting", Genre.ROMANCE, 13, "A gallery owner",
        "Two art dealers pool resources when an original painting appears in a town where they promised never to compete.",
        "A painter's estate manager", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_A_LAUNDRY_LINE_BETWEEN_US(
        "A Laundry Line Between Us", Genre.ROMANCE, 23, "A tenants' board member",
        "Two neighbors sharing a courtyard clothesline bring their wardrobes indoors to make room for a long-delayed conversation.",
        "A building caretaker", StoryProductionScope.STANDARD, "Isha Peddireddi",
    ),
    ROMANCE_A_SECOND_CAMERA_BAG(
        "A Second Camera Bag", Genre.ROMANCE, 21, "A wedding photographer",
        "Two photographers offer to return equipment from a shared shoot and borrow another day to decide what to do next.",
        "A picture editor", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_THE_WINTER_SEAT_PLAN(
        "The Winter Seat Plan", Genre.ROMANCE, 25, "A train café attendant",
        "Two regular customers gather signatures to preserve winter lunch seats and learn they have very different future plans.",
        "A service supervisor", StoryProductionScope.LEAN, "Isha Peddireddi",
    ),
    ROMANCE_CYANOTYPE_DAYS(
        "Cyanotype Days", Genre.ROMANCE, 27, "A museum volunteer",
        "Two people exposed to the same family letters make cyanotypes of what they keep and what they can give away.",
        "A botanical collector", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    ROMANCE_A_LIFT_BETWEEN_ROOMS(
        "A Lift Between Rooms", Genre.ROMANCE, 14, "A venue accessibility planner",
        "Two familiar strangers build a temporary lift route and must decide whether to continue their evening walks when it opens.",
        "A venue designer", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_THE_FORECAST_OF_BREAKFAST(
        "The Forecast of Breakfast", Genre.ROMANCE, 23, "A newsreader",
        "Two friends begin sharing mornings after a mistaken weather forecast sends them to a canceled market.",
        "A district weather spotter", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    ROMANCE_A_DAY_BEFORE_THE_DELIVERY(
        "A Day Before the Delivery", Genre.ROMANCE, 25, "A courier business manager",
        "Two dispatchers plan a short trip when a posted package lingers one day longer than either expected.",
        "A library renter", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_PAST_THE_BELL_TOWER(
        "Past the Bell Tower", Genre.ROMANCE, 14, "A bell repairer",
        "Two residents climb to the bell tower before repairs to exchange the messages they left in an old visitors' book.",
        "A conservation officer", StoryProductionScope.LEAN, "Keerthi Bellam",
    ),
    ROMANCE_HERBAL_TEA_AT_THE_CROSSWALK(
        "Herbal Tea at the Crosswalk", Genre.ROMANCE, 28, "A city crossing guard",
        "Two adults plan a tea stand to prolong a friendship that started while their shops waited for the crosswalk to open.",
        "A tea importer", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    ROMANCE_THE_OTHER_SET_OF_BRUSHES(
        "The Other Set of Brushes", Genre.ROMANCE, 26, "An illustration teacher",
        "Two teachers use one borrowed set of brushes to make a mural for different reasons and agree to show both versions.",
        "A local decorator", StoryProductionScope.STANDARD, "Maya Nallapudi",
    ),
    THRILLER_SIGNAL_TAPE_NORTH(
        "Signal Tape North", Genre.THRILLER, 23, "A corridor project surveyor",
        "A highway warning appears on a forgotten survey tape from before the event was forecast.",
        "A site operations planner", StoryProductionScope.LEAN, "Indu Karumanchi",
    ),
    THRILLER_SILENT_CONTACT(
        "Silent Contact", Genre.THRILLER, 40, "A public counter clerk",
        "Anonymous callers request forms that have not been printed since an office consolidation.",
        "A municipal forms specialist", StoryProductionScope.AMBITIOUS, "Indu Karumanchi",
    ),
    THRILLER_ROOM_PLAN_BLACKLINE(
        "Room Plan Blackline", Genre.THRILLER, 17, "A hotel architect",
        "The same hidden space appears on plans submitted for three unrelated hotel projects.",
        "A hotel maintenance manager", StoryProductionScope.LEAN, "Ketan Veluri",
    ),
    THRILLER_THE_REPLACED_PLATE(
        "The Replaced Plate", Genre.THRILLER, 44, "A vehicle recovery officer",
        "Cameras repeat a registration from a wrecked vehicle days after the plate was surrendered.",
        "A salvage yard clerk", StoryProductionScope.AMBITIOUS, "Indu Karumanchi",
    ),
    THRILLER_CORRIDOR_OF_CLEAN_HANDS(
        "Corridor of Clean Hands", Genre.THRILLER, 45, "A manufacturing auditor",
        "Evidence pallets move only when a specific paper trail declares the safety camera in service.",
        "A forklift depot lead", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    THRILLER_MISSING_LONG_WEEKEND(
        "Missing Long Weekend", Genre.THRILLER, 26, "A forensic accountant",
        "One department's timestamp sequence lacks every day of a long weekend when an unauthorized purchase settled.",
        "A bank records administrator", StoryProductionScope.LEAN, "Ketan Veluri",
    ),
    THRILLER_THE_AIRPORT_COFFEE_RECEIPT(
        "The Airport Coffee Receipt", Genre.THRILLER, 35, "An airport service manager",
        "An old terminal café prints receipts for passengers routed through a terminal that no longer exists.",
        "An airside catering contract manager", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_NORTHBOUND_NOTE(
        "Northbound Note", Genre.THRILLER, 27, "A taxi route researcher",
        "Every driver covering an unprofitable night route logs the same unexpected fare without billing anyone.",
        "A district fleet operator", StoryProductionScope.LEAN, "Leela Manchala",
    ),
    THRILLER_GLOVE_COMPARTMENT_CARBON(
        "Glove Compartment Carbon", Genre.THRILLER, 46, "A printing salvage assessor",
        "Charcoal marks on identical service receipts encode locations of vehicles supposedly taken off the road.",
        "A contract motor inspector", StoryProductionScope.AMBITIOUS, "Indu Karumanchi",
    ),
    THRILLER_AN_UNFILED_DRILL(
        "An Unfiled Drill", Genre.THRILLER, 45, "A safety exercise coordinator",
        "Passersby recall taking part in a security drill for which no event team was ever assigned.",
        "A transit workers' representative", StoryProductionScope.AMBITIOUS, "Amala Donepudi",
    ),
    THRILLER_THE_FLOODLIGHT_CLIP(
        "The Floodlight Clip", Genre.THRILLER, 21, "A criminal courtroom video technician",
        "A film frame brightens at the same instant in clips assembled from cameras installed months apart.",
        "A municipal lighting engineer", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_DOOR_NINE_REPORT(
        "Door Nine Report", Genre.THRILLER, 34, "A venue security analyst",
        "A hidden address surfaces during a records transfer with no corresponding municipal building entry.",
        "A town planner's records assistant", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_ONE_PUMP_IN_REVERSE(
        "One Pump in Reverse", Genre.THRILLER, 27, "A water systems audit officer",
        "A plan for domestic water reuse reports its flow destination only on draft reports that were never published.",
        "A site water engineer", StoryProductionScope.LEAN, "Amala Donepudi",
    ),
    THRILLER_RAILCAR_FIVE_RETURNED(
        "Railcar Five Returned", Genre.THRILLER, 35, "A freight asset appraiser",
        "An old railcar returns after every refurbishment with ownership documents belonging to a different buyer.",
        "An equipment leasing agent", StoryProductionScope.AMBITIOUS, "Indu Karumanchi",
    ),
    THRILLER_NEVER_ACTIVATED(
        "Never Activated", Genre.THRILLER, 43, "A registry examiner",
        "Newly sold access cards appear on logs from a facility still waiting for its power connection.",
        "A doors and hardware inspector", StoryProductionScope.AMBITIOUS, "Amala Donepudi",
    ),
    THRILLER_DEFAULT_PRINTER(
        "Default Printer", Genre.THRILLER, 28, "An office network service worker",
        "A network printer that was never connected issues duplicate grant approvals whenever a particular switch is replaced.",
        "A parliamentary facilities coordinator", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_THE_NIGHT_LOGGER(
        "The Night Logger", Genre.THRILLER, 33, "A transport data analyst",
        "A missing set of traffic counts appears as sunken data in a weekend stoplight repair invoice.",
        "A pole repair technician", StoryProductionScope.AMBITIOUS, "Indu Karumanchi",
    ),
    THRILLER_ISSUE_COUNTER_SEVEN(
        "Issue Counter Seven", Genre.THRILLER, 33, "A licensing staff officer",
        "Outdated inspection seals vanish only from the files of concessions that hold unusually similar addresses.",
        "A depot permits inspector", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_BUILDING_SHELL(
        "Building Shell", Genre.THRILLER, 36, "A restoration clerk",
        "A damage photo reused across several claims reveals that its background should have disappeared before the alleged incidents.",
        "A building documentation photographer", StoryProductionScope.AMBITIOUS, "Amala Donepudi",
    ),
    THRILLER_CLOSED_CASE_OPEN_FILE(
        "Closed Case, Open File", Genre.THRILLER, 36, "A shipping insurer",
        "A warehouse claim dismissed years ago reopens whenever a certain high-cost item arrives at a neighboring depot.",
        "A dock accountant's assistant", StoryProductionScope.AMBITIOUS, "Ketan Veluri",
    ),
    THRILLER_MISSING_EIGHT_SECONDS(
        "Missing Eight Seconds", Genre.THRILLER, 36, "A transit study technician",
        "A dozen traffic studies independently lose eight seconds just before the same delivery van passes.",
        "A road signals measurer", StoryProductionScope.AMBITIOUS, "Ketan Veluri",
    ),
    THRILLER_THE_LAST_SERIAL_CODE(
        "The Last Serial Code", Genre.THRILLER, 22, "A technical college lab storekeeper",
        "Inventory serial codes for retired apparatus appear on a set of items supposedly inspected for a new lab.",
        "A science equipment rep", StoryProductionScope.LEAN, "Ketan Veluri",
    ),
    THRILLER_THE_UNUSED_MIRROR(
        "The Unused Mirror", Genre.THRILLER, 21, "A city maintenance rider",
        "An observation mirror taken out of service reflects deliveries from a checkpoint it was never meant to see.",
        "A shop owner who archives streetscape changes", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_STRAY_MINUTES(
        "Stray Minutes", Genre.THRILLER, 28, "A public meeting organizer",
        "Draft minutes mention deliberations held after each meeting was officially adjourned.",
        "A council video clerk", StoryProductionScope.STANDARD, "Leela Manchala",
    ),
    THRILLER_THE_REDACTED_SUPPLIER(
        "The Redacted Supplier", Genre.THRILLER, 39, "A supply-chain risk officer",
        "Pricing sheets indicate a common unnamed supplier behind apparently unrelated warehouse breaches.",
        "A courier dispatch administrator", StoryProductionScope.AMBITIOUS, "Indu Karumanchi",
    ),
    THRILLER_FAINT_CHIME(
        "Faint Chime", Genre.THRILLER, 40, "A sound damage assessor",
        "A set of acoustic observations contains a chime from an early-warning console that was removed during renovations.",
        "An emergency radio training aide", StoryProductionScope.AMBITIOUS, "Amala Donepudi",
    ),
    THRILLER_THE_SERIAL_APPROVER(
        "The Serial Approver", Genre.THRILLER, 28, "An urban procurement clerk",
        "Every approval on a disputed contractor list was stamped while the approver was off site.",
        "An investigative committee secretary", StoryProductionScope.STANDARD, "Ketan Veluri",
    ),
    THRILLER_NO_RUSH_ON_THE_GRID(
        "No Rush on the Grid", Genre.THRILLER, 22, "A utility scheduler",
        "A queue reorder occurs just before no one else's repair calls can reach a certain district.",
        "A volunteer switchboard operator", StoryProductionScope.LEAN, "Ketan Veluri",
    ),
    THRILLER_HALF_A_BOX_OF_KEYS(
        "Half a Box of Keys", Genre.THRILLER, 27, "A school resource manager",
        "A replacement key delivery arrives missing exactly the keys to resources previously marked inaccessible.",
        "A team facilities coordinator", StoryProductionScope.LEAN, "Indu Karumanchi",
    ),
    THRILLER_WATCH_ROTATION(
        "Watch Rotation", Genre.THRILLER, 38, "A ship compliance checker",
        "Safety watches continue accounting for a crew position whose vacancy no one can document.",
        "A manifests inspector", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    THRILLER_DUPLICATE_EVIDENCE_CUP(
        "Duplicate Evidence Cup", Genre.THRILLER, 30, "A research safety officer",
        "A field sample shows the same handwritten line in two separate test kits acquired years apart.",
        "A lab quality recorder", StoryProductionScope.STANDARD, "Amala Donepudi",
    ),
    THRILLER_LAST_INSPECTOR_STANDING(
        "Last Inspector Standing", Genre.THRILLER, 18, "A building audit trainee",
        "Inspections share one unexplained signature block across renovations in unrelated districts.",
        "An assessor once prompted to sign a blank form", StoryProductionScope.LEAN, "Ketan Veluri",
    ),
    THRILLER_THE_GLASS_CARRIER(
        "The Glass Carrier", Genre.THRILLER, 21, "A museum insurance assessor",
        "A picture shows a rare work inside a transport crate the ledger places in another province.",
        "A specialist art shipper", StoryProductionScope.LEAN, "Indu Karumanchi",
    ),
    THRILLER_CIRCUIT_ROOM_LEDGER(
        "Circuit Room Ledger", Genre.THRILLER, 46, "A hospital electrician",
        "A shift entry lists an ambulance changing screens long before supply logs reflect the repair order.",
        "A hospital test records clerk", StoryProductionScope.AMBITIOUS, "Ketan Veluri",
    ),
    THRILLER_UNCONFIRMED_COLLECT(
        "Unconfirmed Collect", Genre.THRILLER, 38, "A courier insurer",
        "All contested packages were labeled collected by a desk without a public counter.",
        "A route compliance aide", StoryProductionScope.AMBITIOUS, "Ketan Veluri",
    ),
    THRILLER_RIGHT_NUMBER_WRONG_FLOOR(
        "Right Number, Wrong Floor", Genre.THRILLER, 45, "A hotel security coordinator",
        "Repeated midnight room calls connect to the phone of a room marked out of service for years.",
        "An interior renovation technician", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    THRILLER_HIDDEN_PEER_REVIEW(
        "Hidden Peer Review", Genre.THRILLER, 28, "A journal industry archivist",
        "A retracted study returns in several unrelated reports with all its contributors reversed.",
        "An academic industry liaison", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_THE_HANDWRITTEN_LINE(
        "The Handwritten Line", Genre.THRILLER, 24, "An event transcription clerk",
        "A single handwritten line appears in several versions of a municipal evacuation transcript before the recording was requested.",
        "A former evening dispatcher", StoryProductionScope.STANDARD, "Amala Donepudi",
    ),
    THRILLER_CHECK_NO_45(
        "Check No. 45", Genre.THRILLER, 22, "A bank queue attendant",
        "A receipt identifier keeps appearing in branch records after a branch has issued its closing report.",
        "A local clearing office clerk", StoryProductionScope.STANDARD, "Indu Karumanchi",
    ),
    THRILLER_THE_AMBER_DOOR(
        "The Amber Door", Genre.THRILLER, 36, "An insurance security consultant",
        "A building door's last access log is also the first entry at a new warehouse with identical camera placement.",
        "A security installers' technician", StoryProductionScope.AMBITIOUS, "Leela Manchala",
    ),
    DRAMA_A_NEW_SIGN_FOR_THE_HALL(
        "A New Sign for the Hall", Genre.DRAMA, 14, "A community letting agent",
        "Youth groups disagree over naming a hall renovated by the first trades workers to use it for apprenticeships.",
        "A caretaker preserving a transport workshop emblem", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_DISCARDED_UNDER_THE_RAMP(
        "Discarded Under the Ramp", Genre.DRAMA, 22, "A dentist's clinic caretaker",
        "A clinic refurbishment reveals notes from parents waiting beneath an access ramp and a debate about who was being left behind.",
        "A childhood patient helping design the new entry", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_THE_USED_WORKBENCH(
        "The Used Workbench", Genre.DRAMA, 25, "A bicycle repair instructor",
        "A former workbench returns to its first owner when an evening class moves, but the owner now hopes the pupils will keep it.",
        "A student planning a mobile workshop", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_SUMMER_AFTER_THE_MUSIC_SHOP(
        "Summer after the Music Shop", Genre.DRAMA, 19, "A neighborhood band organizer",
        "Current and former band members set up public instrument lending after a small music shop closes.",
        "An instructor overseeing repairs", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_A_WINDOW_USED_AS_A_DOOR(
        "A Window Used as a Door", Genre.DRAMA, 30, "A maintenance architect",
        "Residents remember sharing food through a laundry shutter that is due to disappear under a housing retrofit.",
        "A surveyor tasked with saving only essential fixtures", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_REPAIR_MY_TICKET(
        "Repair My Ticket", Genre.DRAMA, 35, "A retired transit cashier",
        "A box of old route tickets leads a former cashier to find records of why the earliest commuters gave up their trips.",
        "A directory researcher working at a library", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_THE_BLANKET_AT_THE_STATION(
        "The Blanket at the Station", Genre.DRAMA, 31, "A station hospitality worker",
        "A rail volunteer distributes old spare blankets and tries to reconnect with a man who used to supply them.",
        "A cleaning supervisor managing station storage", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_ONE_QUEUE_FOR_SUPPER(
        "One Queue for Supper", Genre.DRAMA, 27, "A mutual aid volunteer",
        "Organizers decide whether to keep volunteering quietly or adopt a formal structure to survive a funding cut.",
        "A retired accountant running the supper register", StoryProductionScope.LEAN, "Reva Vakkalanka",
    ),
    DRAMA_NO_SOUND_AFTER_BREAKFAST(
        "No Sound after Breakfast", Genre.DRAMA, 14, "A school club coordinator",
        "A neighborhood radio show can continue only if its older volunteers adopt a new production timetable.",
        "A student helping to edit the pilot", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_LEAVING_THE_BLUE_BOXES(
        "Leaving the Blue Boxes", Genre.DRAMA, 27, "A theater archives clerk",
        "A local collection ends its lease and its volunteers disagree about where to store records of low-grossing films.",
        "A projection supervisor whose club can receive the boxes", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_WINDING_THE_LAST_CLOCK(
        "Winding the Last Clock", Genre.DRAMA, 14, "A town clock caretaker",
        "Two families dispute who taught the original keeper to wind the town clock while repairing its damaged front face.",
        "A former apprentice learning the last schedule", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_BUYING_RAINWEAR_TOGETHER(
        "Buying Rainwear Together", Genre.DRAMA, 29, "A courier cooperative member",
        "Couriers discuss splitting protective equipment costs when they lose access to secure storage between shifts.",
        "A dispatcher who coordinates shared buying", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_LATE_MEDICAL_APPOINTMENT(
        "Late Medical Appointment", Genre.DRAMA, 13, "A public appointment scheduler",
        "Ill passengers can't safely reach a departing clinic service and employees devise an evening visit paid from existing hours.",
        "A clinic shuttle supervisor", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_WHAT_WE_DID_WITH_THE_FLOORBOARDS(
        "What We Did with the Floorboards", Genre.DRAMA, 23, "A carpenter's organizer",
        "A skills club learns a former workshop floor became a dance venue, and has to decide whether reclaiming it would hurt the venue.",
        "A dance tutor with a building restoration background", StoryProductionScope.LEAN, "Chaitanya Ramineni",
    ),
    DRAMA_THE_LETTER_IN_THE_BREAK_ROOM(
        "The Letter in the Break Room", Genre.DRAMA, 32, "A union noticeboard volunteer",
        "A retired worker sends a letter about a dangerous shift and a new staff group debates what counts as a correct public response.",
        "A former job trainer helping younger workers hear the story", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_WHO_RIDES_IN_WINTER(
        "Who Rides in Winter", Genre.DRAMA, 27, "A community bus liaison",
        "A last-mile operator wants to cut its winter service, forcing passengers to document more than usage figures.",
        "A senior route driver preparing a new route plan", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_AT_THE_EMPTY_FISH_COUNTER(
        "At the Empty Fish Counter", Genre.DRAMA, 33, "A fish shop caretaker",
        "When an old fish counter loses its delivery route, its customers arrange a shared cold room instead of a new shop.",
        "A delivery operator working toward a smaller vehicle", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_CLOSING_TIME_FOR_THE_BENCH(
        "Closing Time for the Bench", Genre.DRAMA, 23, "A neighborhood maintenance manager",
        "An official plan moves benches away from a clinic before permanent visitors explain why they use that setback.",
        "A clinic volunteer reading neighborhood maintenance budgets", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_THE_APRON_ON_THE_HOOK(
        "The Apron on the Hook", Genre.DRAMA, 29, "A diner kitchen supervisor",
        "A family keeps a favorite cook's apron hanging in their old dining room after changing opening hours.",
        "A new chef who knows the stories secondhand", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_THE_NEW_PUBLIC_SHELF(
        "The New Public Shelf", Genre.DRAMA, 28, "A librarians' association worker",
        "Families that relied on a small free book shelf help decide if a new lending branch needs different hours.",
        "A local housing cooperative chair", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_A_SECOND_GREENHOUSE(
        "A Second Greenhouse", Genre.DRAMA, 25, "A city parks volunteer",
        "A repaired greenhouse has space for only one network of growers and each proposes a different system of sharing keys.",
        "A gardener who first restored the water feed", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_THE_OLD_CANAL_CENSUS(
        "The Old Canal Census", Genre.DRAMA, 24, "A regional demographer",
        "A refreshed survey returns to households that organized winter deliveries long before a power connection reached the canal.",
        "A retired ferry route supervisor", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_LETTER_BEFORE_RELEASE(
        "Letter Before Release", Genre.DRAMA, 23, "A community film captioner",
        "A subtitle writer opening an adaptation discusses with local contributors what they wish had been left untranslated.",
        "A writer who crafted the original oral history", StoryProductionScope.LEAN, "Reva Vakkalanka",
    ),
    DRAMA_CARRY_MY_OLD_SONGS(
        "Carry My Old Songs", Genre.DRAMA, 29, "A community choir secretary",
        "Two school choirs share a retiring conductor's handwritten music and argue about which arrangements suit their pupils.",
        "A choir mentor who taught the competing conductor", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_FAR_FROM_THE_WORKSHOP(
        "Far from the Workshop", Genre.DRAMA, 35, "An engineering tutor",
        "Adult pupils finish a training assignment after their course relocates from their neighborhood and half their equipment disappears.",
        "A transport officer trying to plan the move fairly", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_THE_CHAIR_BY_CHAIR_FAREWELL(
        "The Chair-by-Chair Farewell", Genre.DRAMA, 35, "An usher's supervisor",
        "A film hall distributes donated chairs and its ushers mark the small rivalries and friendships each row produced.",
        "A local seating planner", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_THE_BOX_FOR_MONDAY(
        "The Box for Monday", Genre.DRAMA, 34, "A takeaway stall owner",
        "A stallholder begins sending returns home every Monday after a family stops collecting prepared meals in person.",
        "A student who helps carry donations", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_WHEN_THE_BADGE_WAS_SHARED(
        "When the Badge Was Shared", Genre.DRAMA, 28, "A museum ticket agent",
        "Museum volunteers decide whether to keep sharing a single badge that let lower-income residents attend unpaid events.",
        "A venue manager redesigning their ticket ledger", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_SUPPER_ON_THE_WIDE_STAIR(
        "Supper on the Wide Stair", Genre.DRAMA, 14, "A stairway repair coordinator",
        "An apartment meeting discusses new access rules while residents have their last shared dinner on the broad landing.",
        "A resident-stair caretaker", StoryProductionScope.LEAN, "Reva Vakkalanka",
    ),
    DRAMA_THE_TEMPORARY_BOOKSHOP(
        "The Temporary Bookshop", Genre.DRAMA, 18, "A shopfront landlord",
        "A temporary bookshop expands into a first lease and neighbors ask who can afford to keep using the space.",
        "A former book-club convenor who volunteers on Sundays", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_AN_ALARM_FOR_ONE(
        "An Alarm for One", Genre.DRAMA, 34, "A disabled tenants' organizer",
        "An apartment inspection shows one resident has no reliable emergency alert and neighbors propose a design they can all use.",
        "A retired electrical installer", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_PAPER_STUBS_FOR_EVERYONE(
        "Paper Stubs for Everyone", Genre.DRAMA, 34, "A neighborhood cinema clerk",
        "Residents organize a campaign to keep old reservation slots as a cinema stops accepting cash ticket sales.",
        "A student projectionist who can train patrons", StoryProductionScope.STANDARD, "Chaitanya Ramineni",
    ),
    DRAMA_A_RECIPE_FROM_THE_WAITRESS(
        "A Recipe from the Waitress", Genre.DRAMA, 24, "A small-cafe dishwasher",
        "A cafe documents its recipes and decides whether the cheapest meals' creators will be recognized.",
        "A former waitress returning for a cooperative dinner", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_UPSTAIRS_AT_THE_METALWORKS(
        "Upstairs at the Metalworks", Genre.DRAMA, 27, "A shop safety educator",
        "Workers training on old factory equipment make a case to keep part of the final shift's records available to young trainees.",
        "A worker whose partner helped remediate the site", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_STORIES_AT_THE_TAG_DESK(
        "Stories at the Tag Desk", Genre.DRAMA, 17, "A thrift-store sorter",
        "A charity shop collecting donated clothes asks longtime sorters what to do about clothing associations that might harm someone if shared.",
        "A local social worker who runs a lending wardrobe", StoryProductionScope.LEAN, "Samar Atluri",
    ),
    DRAMA_THE_SECOND_EXIT_PLAN(
        "The Second Exit Plan", Genre.DRAMA, 31, "A venue access assessor",
        "An events venue's second exit is technically compliant but inaccessible to a group already accustomed to waiting outside.",
        "A caretaker who knows the unofficial route used at events", StoryProductionScope.STANDARD, "Padma Adusumilli",
    ),
    DRAMA_THE_LAST_EVENING_VISIT(
        "The Last Evening Visit", Genre.DRAMA, 33, "A volunteer home visitor",
        "As a visit scheme ends for budget reasons, one volunteer asks which relationships can be sustained outside the program.",
        "A long-term recipient rebuilding transport contacts", StoryProductionScope.STANDARD, "Samar Atluri",
    ),
    DRAMA_LABEL_THIS_WORK(
        "Label This Work", Genre.DRAMA, 21, "A workshop records keeper",
        "A workshop cooperative sorts decades of items with producer names missing and must decide which labels to attach.",
        "A baker who learned the labeling system as a child", StoryProductionScope.LEAN, "Padma Adusumilli",
    ),
    DRAMA_SCREWDRIVER_BEFORE_TEA(
        "Screwdriver Before Tea", Genre.DRAMA, 32, "A library repair tutor",
        "Students and retired tradespeople teach one another after learning their repair club only has funding for the first part of the winter.",
        "A maintenance worker whose earlier club lost its lease", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    ),
    DRAMA_A_SHED_FOR_THE_REELS(
        "A Shed for the Reels", Genre.DRAMA, 34, "A volunteer cinema preservationist",
        "A coastal community stores its last working reels in a spare garden shed until salt and rain suggest another solution.",
        "A retired shipping clerk with a dry-space offer", StoryProductionScope.STANDARD, "Reva Vakkalanka",
    );

    private constructor(
        title: String, genre: Genre, fee: Int, lead: String, premise: String,
        coLead: String, scope: StoryProductionScope, writer: String,
    ) : this(title, genre, fee, lead, premise,
        strongFits = expansionCast.getValue(genre).first,
        workableFits = expansionCast.getValue(genre).second,
        scope = scope, coLead = coLead, writer = writer,
    )

    fun suitability(talent: Talent): CharacterSuitability = when {
        talent in strongFits || talent.specialty == genre -> CharacterSuitability.STRONG
        talent in workableFits || talent.secondarySpecialty == genre -> CharacterSuitability.WORKABLE
        else -> CharacterSuitability.AGAINST_TYPE
    }

    internal companion object {
        fun fromSave(id: String): StoryScript? = entries.firstOrNull { it.name == id }
    }
}

private val expansionCast by lazy {
    mapOf(
        Genre.ACTION to (setOf(Talent.STAR, Talent.KIRAN_TELAGAM) to setOf(Talent.NEWCOMER, Talent.ANIKA_VELURI)),
        Genre.COMEDY to (setOf(Talent.ESTABLISHED, Talent.DEV_MARLAPUDI) to setOf(Talent.NEWCOMER, Talent.MEERA_VANAM)),
        Genre.ROMANCE to (setOf(Talent.ESTABLISHED, Talent.ANIKA_VELURI) to setOf(Talent.MEERA_VANAM, Talent.KIRAN_TELAGAM)),
        Genre.THRILLER to (setOf(Talent.KIRAN_TELAGAM, Talent.MEERA_VANAM) to setOf(Talent.ANIKA_VELURI, Talent.STAR)),
        Genre.DRAMA to (setOf(Talent.MEERA_VANAM, Talent.ANIKA_VELURI) to setOf(Talent.ESTABLISHED, Talent.NEWCOMER)),
    )
}

internal data class StoryLibrary(
    val owned: Set<StoryScript> = emptySet(),
    val unallocatedRights: Map<StoryScript, Int> = emptyMap(),
) {
    fun acquire(script: StoryScript, spendableCash: Long): StoryLibrary? =
        if (script in owned || spendableCash < script.fee) null
        else copy(owned = owned + script, unallocatedRights = unallocatedRights + (script to script.fee))
}

internal fun Save.unattributedStoryRights(script: StoryScript?): Int =
    script?.let { storyLibrary.unallocatedRights[it] } ?: 0

internal fun Save.acquireStory(script: StoryScript, spendableCash: Long): Save? {
    if (!StoryMarketplace.isOffered(script, gameDay)) return null
    val updatedLibrary = storyLibrary.acquire(script, minOf(spendableCash, career.cash.toLong())) ?: return null
    return copy(
        career = career.copy(cash = career.cash - script.fee),
        accounts = accounts.record(-script.fee.toLong()),
        storyLibrary = updatedLibrary,
    )
}
