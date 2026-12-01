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
