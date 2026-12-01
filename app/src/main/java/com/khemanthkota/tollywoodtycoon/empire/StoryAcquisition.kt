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
