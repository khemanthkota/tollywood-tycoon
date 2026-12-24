package com.khemanthkota.tollywoodtycoon.empire

internal data class Save(val career: Career = Career(seed = kotlin.random.Random.nextInt()), val history: List<FilmResult> = emptyList(), val pending: Production? = null, val owned: List<StudioAsset> = emptyList(), val research: Set<String> = emptySet(), val stage: Int = 0, val response: Response? = null, val crafts: Map<FilmCraft,CraftInvestment> = emptyMap(), val contracts: List<TalentContract> = emptyList(), val loans: List<StudioLoan> = emptyList(), val overdue: Int = 0, val managers: List<StudioManager> = emptyList(), val slots: ProductionSlots = ProductionSlots(), val releaseDay: Int? = null, val gameDay: Int = 0, val stageReadyDay: Int = 0, val ottDeal: RightsOffer? = null, val ottOffers: List<RightsNegotiation> = emptyList(), val streamingPayments: List<StreamingPayment> = emptyList(), val accounts: BusinessAccounts = BusinessAccounts(), val theaters: List<StudioTheater> = emptyList(), val relationships: StudioRelationships = StudioRelationships(), val talentRoster: TalentRoster = TalentRoster(), val studioIdentity: StudioIdentity = StudioIdentity(), val storyLibrary: StoryLibrary = StoryLibrary(), val craftStaff: CraftStaff = CraftStaff(), val requiresOwnedCrew: Boolean = false, val craftAssets: CraftAssets = CraftAssets(), val rivalFilmCredits: List<RivalFilmCredit> = emptyList(), val rosterSeed: Int = career.seed, val marketEconomy: Boolean = false, val rent: StudioRent = StudioRent(), val lab: ResearchLab = ResearchLab(), val care: StudioCare = StudioCare())
internal fun newStudioSave(seed: Int, difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD): Save =
    Save(career = Career.newStudio(seed, difficulty), requiresOwnedCrew = true)

internal fun Save.hasBlockingProductionEvent(): Boolean {
    val movie = pending ?: return false
    return movie.eventLedger.pendingId != null ||
        ProductionEventSchedule.due(stage, movie, gameDay, stageReadyDay, releaseDay) != null ||
        (movie.event && stage == 1 && response == null && gameDay >= stageReadyDay)
}

