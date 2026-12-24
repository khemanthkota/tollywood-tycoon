package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.json.JSONArray

private fun decodeProduction(p: JSONObject): Production =
    Production(
        plan = FilmPlan(
            title = p.getString("title"),
            genre = Genre.valueOf(p.getString("genre")),
            cast = Talent.valueOf(p.getString("cast")),
            director = Director.valueOf(p.getString("director")),
            budget = p.getInt("budget"),
            hybrid = p.optString("primary").takeIf { it.isNotEmpty() }?.let { primary ->
                HybridFilm(
                    StoryGenre.valueOf(primary),
                    p.optString("secondary").takeIf { it.isNotEmpty() }?.let(StoryGenre::valueOf),
                    p.optString("tertiary").takeIf { it.isNotEmpty() }?.let(StoryGenre::valueOf),
                    scale = ProductionScale.valueOf(p.optString("scale", "INDEPENDENT"))
                )
            },
            creativeControl = DirectorCreativeControl.fromSave(p.optString("creativeControl")),
            supportingCast = EnsembleCastingPersistence.decode(p.optJSONArray("supportingCast")),
            chemistryTest = p.optBoolean("chemistryTest"),
            leadPremiumLakh = p.optInt("leadPremiumLakh"),
            otherLead = Talent.entries.firstOrNull { it.name == p.optString("otherLead") },
            otherLeadPremiumLakh = p.optInt("otherLeadPremiumLakh"),
            itemizedBudget = p.optBoolean("itemizedBudget"), pricing = p.optInt("priceBasis"), indexTerms = p.optBoolean("indexTerms"), studioSaving = p.optInt("studioSaving").coerceIn(0, 40), studioRebate = p.optInt("studioRebate").coerceIn(0, MAX_STUDIO_REBATE), posterLooks = PosterLooksPersistence.decode(p.optJSONObject("posterLooks")), posterStyle = PosterStyle.from(p.optString("posterStyle")), ensemble = p.optJSONObject("ensemble")?.readEnsemble(), operationsQuote = p.optInt("operationsQuote").takeIf { it>0 },
            originalBudget = p.optInt("originalBudget", p.getInt("budget"))
        ),
        event = p.getBoolean("event"),
        seed = p.getInt("seed"),
        capability = p.optInt("potential", -1).takeIf { it >= 0 }?.let {
            CapabilityAssessment(emptyMap(), emptyMap(), it, 0, 0, false)
        },
        eventLedger = EmpireEventPersistence.decode(p.optJSONObject("eventLedger")),
        script = StoryScript.fromSave(p.optString("storyScript")),
        originalPremise = p.optString("originalPremise").takeIf { it.isNotBlank() },
        craftFees = CraftQuotePersistence.decode(p.optJSONObject("craftFees")),
        craftSuppliers = CraftQuotePersistence.decodeSuppliers(p.optJSONObject("craftSuppliers")),
        originalBrief = p.optJSONObject("originalBrief")?.let(::decodeOriginalBrief)
    )

private fun encodeProduction(p: Production): JSONObject = JSONObject().put("title", p.plan.title).put("genre", p.plan.genre.name)
            .put("cast", p.plan.cast.name).put("director", p.plan.director.name).put("budget", p.plan.budget)
            .put("originalBudget", p.plan.originalBudget)
            .put("creativeControl", p.plan.creativeControl.name).put("itemizedBudget", p.plan.itemizedBudget).put("priceBasis", p.plan.pricing).put("indexTerms", p.plan.indexTerms).put("studioSaving", p.plan.studioSaving).put("studioRebate", p.plan.studioRebate).put("posterLooks", PosterLooksPersistence.encode(p.plan.posterLooks)).put("posterStyle", p.plan.posterStyle?.name).put("operationsQuote", p.plan.operationsQuote).put("ensemble", p.plan.ensemble?.encode())
            .put("supportingCast", EnsembleCastingPersistence.encode(p.plan.supportingCast))
            .put("leadPremiumLakh", p.plan.leadPremiumLakh).put("chemistryTest", p.plan.chemistryTest)
            .put("otherLead", p.plan.otherLead?.name).put("otherLeadPremiumLakh", p.plan.otherLeadPremiumLakh)
            .put("event", p.event).put("seed", p.seed).put("primary",p.plan.hybrid?.primary?.name ?: "").put("secondary",p.plan.hybrid?.secondary?.name ?: "").put("tertiary",p.plan.hybrid?.tertiary?.name ?: "").put("scale",p.plan.hybrid?.scale?.name ?: "INDEPENDENT").put("potential",p.capability?.qualityPotential ?: -1).put("eventLedger",EmpireEventPersistence.encode(p.eventLedger))
            .put("storyScript", p.script?.name ?: "").put("originalPremise", p.originalPremise ?: "")
            .put("originalBrief", p.originalBrief?.let(::encodeOriginalBrief))
            .put("craftFees", CraftQuotePersistence.encode(p.craftFees))
            .put("craftSuppliers", CraftQuotePersistence.encodeSuppliers(p.craftSuppliers))

private fun decodeSlots(j: JSONObject): ProductionSlots {
    val arr = j.optJSONArray("movieSlots") ?: return ProductionSlots()
    val movies = (0 until arr.length()).map { i ->
        val x = arr.getJSONObject(i)
        val crafts = FilmCraft.values().mapNotNull { craft -> x.optJSONObject("crafts")?.optString(craft.name)?.takeIf { it.isNotEmpty() }?.let { craft to CraftInvestment.valueOf(it) } }.toMap()
        ProductionSlot(x.getString("id"), decodeProduction(x.getJSONObject("production")), x.getInt("stage"), x.optString("response").takeIf { it.isNotEmpty() }?.let { Response.valueOf(it) }, crafts, x.optInt("releaseDay",-1).takeIf { it >= 0 }, x.optInt("stageReadyDay",0), decodeOtt(x.optJSONObject("ottDeal")), decodeNegotiations(x.optJSONArray("ottOffers")))
    }
    return ProductionSlots(movies, j.optString("selectedMovie").takeIf { it.isNotEmpty() })
}

private fun encodeSlots(slots: ProductionSlots): JSONArray = JSONArray().apply {
    slots.movies.forEach { slot -> put(JSONObject().put("id",slot.id).put("ottOffers",encodeNegotiations(slot.ottOffers)).put("ottDeal",encodeOtt(slot.ottDeal)).put("stageReadyDay",slot.stageReadyDay).put("releaseDay",slot.releaseDay ?: -1).put("production",encodeProduction(slot.production)).put("stage",slot.stage).put("response",slot.response?.name ?: "").put("crafts",JSONObject().apply { slot.crafts.forEach { (k,v) -> put(k.name,v.name) } })) }
}

private fun decodeTalentRoster(json: JSONObject?): TalentRoster {
    val items = json?.optJSONArray("discovered") ?: return TalentRoster()
    val discovered = (0 until items.length()).mapNotNull { index ->
        Talent.entries.firstOrNull { it.requiresScouting && it.name == items.optString(index) }
    }.toSet()
    return TalentRoster(discovered, json.optInt("nextScoutingDay").coerceAtLeast(0))
}

private fun encodeTalentRoster(roster: TalentRoster) = JSONObject()
    .put("discovered", JSONArray(roster.discovered.map { it.name }))
    .put("nextScoutingDay", roster.nextScoutingDay)

internal data class CareerSnapshot(val save: Save, val journal: CashJournal)

internal object CareerSaveCodec {
    fun decode(raw: String): CareerSnapshot {
        val j = JSONObject(raw)
        require(j.getInt("version") == 1)
        val a = j.getJSONArray("history")
        val history = (0 until a.length()).map {
            val f = a.getJSONObject(it)
            FilmResult(f.getString("title"), f.getInt("quality"), f.getInt("gross"), f.getInt("rights"), f.getInt("revenue"), f.getInt("cost"), f.getInt("delay"), f.optInt("actualReleaseDay",-1), f.optBoolean("ottSold",true), f.optInt("ottRound",-1), f.optString("ottNegotiationJson",""), Genre.values().firstOrNull { it.name == f.optString("genre") }, EmpireEventPersistence.decodeDecisions(f.optJSONArray("productionDecisions")), StudioIdentityPersistence.decode(f.optJSONObject("studioIdentity")),
                supportingCast = EnsembleCastingPersistence.decode(f.optJSONArray("supportingCast")),
                performance = FilmPerformance.decode(f.optJSONObject("performance")),
                exhibition = ExhibitionRun.decode(f.optJSONObject("exhibition")),
                credits = FilmCreditsPersistence.decode(f.optJSONObject("credits")),
                posterGenre = StoryGenre.entries.firstOrNull { it.name == f.optString("posterGenre") },
                posterStory = StoryScript.entries.firstOrNull { it.name == f.optString("posterStory") },
                posterPremise = f.optString("posterPremise").takeIf(String::isNotBlank),
                storyGenre = StoryGenre.entries.firstOrNull { it.name == f.optString("storyGenre") },
                posterLooks = PosterLooksPersistence.decode(f.optJSONObject("posterLooks")),
                posterStyle = PosterStyle.from(f.optString("posterStyle")))
        }
        val rivals = j.optJSONArray("rivals")?.let { arr ->
            (0 until arr.length()).map { i ->
                val s = arr.getJSONObject(i)
                RivalStudio(s.getString("name"), s.getInt("cash"), Genre.valueOf(s.getString("genre")), s.getInt("ambition"))
            }
        } ?: EmpireMarket.initialRivals
        val pending = j.optJSONObject("pending")?.let { p ->
            decodeProduction(p)
        }
        val career = Career(
            cash = j.getInt("cash"),
            completed = j.getInt("completed"),
            credibility = j.getInt("credibility"),
            audience = j.getInt("audience"),
            seed = j.getInt("seed"),
            rivals = rivals,
            genreHits = Genre.values().associateWith { g -> j.optJSONObject("genreHits")?.optInt(g.name, 0) ?: 0 },
            difficulty = EconomicDifficulty.fromSave(j.optString("economicDifficulty"))
        )
        val journal = CashJournal.decode(j.optJSONObject("cashJournal"))
        val restored = Save(career, history, pending, j.optJSONArray("owned")?.let { arr -> (0 until arr.length()).map { i -> val x = arr.getJSONObject(i); StudioAsset(x.getString("id"), x.getString("technology"), x.optString("owner","player"), x.getInt("value"), x.optInt("debt",0), x.optString("renter","").takeIf { it.isNotEmpty() }, x.optInt("bookedUntil",0), x.optBoolean("auction",false), x.optBoolean("autoRental",true)) } } ?: emptyList(), j.optJSONArray("research")?.let { arr -> (0 until arr.length()).map { arr.getString(it) }.toSet() } ?: emptySet(), j.optInt("stage",0), j.optString("response","").takeIf { it.isNotEmpty() }?.let { Response.valueOf(it) }, FilmCraft.values().mapNotNull { craft -> j.optJSONObject("crafts")?.optString(craft.name)?.takeIf { it.isNotEmpty() }?.let { craft to CraftInvestment.valueOf(it) } }.toMap(), j.optJSONArray("contracts")?.let { arr -> (0 until arr.length()).map { i -> val t = arr.getJSONObject(i); TalentContract(t.getString("id"),t.getString("talent"),"player",ContractType.valueOf(t.getString("type")),t.getInt("remaining"),t.getInt("fee"),t.getInt("advance"),t.getInt("share"),t.getInt("expires")) } } ?: emptyList(), j.optJSONArray("loans")?.let { arr -> (0 until arr.length()).map { i -> val l=arr.getJSONObject(i); StudioLoan(l.getString("id"),l.getInt("principal"),l.getInt("outstanding"),l.getInt("rate"),l.getInt("months")) } } ?: emptyList(), j.optInt("overdue",0), j.optJSONArray("managers")?.let { arr -> (0 until arr.length()).map { i -> val m=arr.getJSONObject(i); StudioManager(m.getString("id"),Department.valueOf(m.getString("department")),m.getInt("skill"),m.getInt("reliability"),m.getInt("salary"),m.optInt("experience")) } } ?: emptyList(), decodeSlots(j), j.optInt("releaseDay",-1).takeIf { it >= 0 }, j.optInt("gameDay", j.getInt("completed")*30), j.optInt("stageReadyDay",0), decodeOtt(j.optJSONObject("ottDeal")), decodeNegotiations(j.optJSONArray("ottOffers")), j.optJSONArray("streamingPayments")?.let { arr -> (0 until arr.length()).map { i -> val t=arr.getJSONObject(i); StreamingPayment(t.getString("film"),t.getString("buyer"),t.getInt("day"),t.getInt("amount")) } } ?: emptyList(), BusinessAccounts(j.optLong("taxableProfit"),j.optLong("businessArrears"),j.optLong("lastTax")), j.optJSONArray("theaters")?.let { a -> (0 until a.length()).map { i -> val t=a.getJSONObject(i); StudioTheater(t.getString("id"),TheaterAcquisition.valueOf(t.getString("type")),t.getInt("opening"), TheaterCity.entries.firstOrNull { it.name == t.optString("city") }) } } ?: emptyList(), StudioRelationships(j.optJSONObject("relationships")?.let { o -> o.keys().asSequence().associateWith { o.getInt(it) } } ?: emptyMap()), decodeTalentRoster(j.optJSONObject("talentRoster")), studioIdentity = StudioIdentityPersistence.decode(j.optJSONObject("studioIdentity")),
            storyLibrary = StoryLibraryPersistence.decode(j.optJSONArray("storyLibrary")),
            craftStaff = StudioCraftStaffPersistence.decode(j.optJSONObject("craftStaff")),
            marketEconomy = j.optBoolean("marketEconomy"), requiresOwnedCrew = j.optBoolean("requiresOwnedCrew"), craftAssets = CraftAssets.decode(j.optJSONObject("craftAssets")),
            rivalFilmCredits = RivalFilmCredit.decode(j.optJSONArray("rivalFilmCredits")),
            rosterSeed = j.optInt("rosterSeed", career.seed),
            rent = StudioRent.decode(j.optJSONObject("studioRent")), lab = ResearchLab.decode(j.optJSONObject("researchLab")),
            care = StudioCare.decode(j.optJSONObject("studioCare")))
        return CareerSnapshot(restored, journal)
    }

    fun encode(s: Save, nextJournal: CashJournal): String {
        val c = s.career
        val a = JSONArray()
        s.history.forEach { f ->
            a.put(JSONObject().put("genre",f.genre?.name ?: "").put("actualReleaseDay",f.actualReleaseDay).put("ottSold",f.ottSold).put("ottRound",f.ottRound).put("ottNegotiationJson",f.ottNegotiationJson).put("title", f.title).put("quality", f.quality).put("gross", f.gross)
                .put("rights", f.rights).put("revenue", f.revenue).put("cost", f.cost).put("delay", f.delay)
                .put("productionDecisions", EmpireEventPersistence.encodeDecisions(f.productionDecisions))
                .put("studioIdentity", StudioIdentityPersistence.encode(f.studioIdentity))
                .put("supportingCast", EnsembleCastingPersistence.encode(f.supportingCast))
                .put("performance", f.performance?.encode())
                .put("exhibition", f.exhibition?.encode())
                .put("credits", FilmCreditsPersistence.encode(f.credits))
                .put("posterGenre", f.posterGenre?.name)
                .put("posterStory", f.posterStory?.name)
                .put("posterPremise", f.posterPremise)
                .put("storyGenre", f.storyGenre?.name)
                .put("posterLooks", PosterLooksPersistence.encode(f.posterLooks))
                .put("posterStyle", f.posterStyle?.name))
        }
        val rivals = JSONArray()
        c.rivals.forEach { s -> rivals.put(JSONObject().put("name", s.name).put("cash", s.cash).put("genre", s.preferredGenre.name).put("ambition", s.ambition)) }
        val pending = s.pending?.let { encodeProduction(it) }
        val owned = JSONArray()
        s.owned.forEach { x -> owned.put(JSONObject().put("id",x.id).put("technology",x.technologyId).put("value",x.value).put("debt",x.debt).put("owner",x.owner).put("renter",x.renter ?: "").put("bookedUntil",x.bookedUntil).put("auction",x.auction).put("autoRental",x.autoRental)) }
        return JSONObject().put("talentRoster", encodeTalentRoster(s.talentRoster)).put("theaters",JSONArray().apply { s.theaters.forEach { t -> put(JSONObject().put("id",t.id).put("type",t.acquisition.name).put("opening",t.openingDay).put("city",t.city?.name)) } }).put("relationships",JSONObject().apply { s.relationships.scores.forEach { (k,v) -> put(k,v) } }).put("taxableProfit",s.accounts.taxableProfit).put("businessArrears",s.accounts.arrears).put("lastTax",s.accounts.lastTax).put("streamingPayments",JSONArray().apply { s.streamingPayments.forEach { t -> put(JSONObject().put("film",t.film).put("buyer",t.buyer).put("day",t.dueDay).put("amount",t.amount)) } }).put("ottOffers",encodeNegotiations(s.ottOffers)).put("ottDeal",encodeOtt(s.ottDeal)).put("stageReadyDay",s.stageReadyDay).put("gameDay",s.gameDay).put("releaseDay",s.releaseDay ?: -1).put("movieSlots",encodeSlots(s.slots)).put("selectedMovie",s.slots.selectedId ?: "").put("managers",JSONArray().apply { s.managers.forEach { m -> put(JSONObject().put("id",m.id).put("department",m.department.name).put("skill",m.skill).put("reliability",m.reliability).put("salary",m.salary).put("experience",m.experience)) } }).put("overdue",s.overdue).put("loans",JSONArray().apply { s.loans.forEach { l -> put(JSONObject().put("id",l.id).put("principal",l.principal).put("outstanding",l.outstanding).put("rate",l.annualRateBps).put("months",l.monthsRemaining)) } }).put("contracts",JSONArray().apply { s.contracts.forEach { t -> put(JSONObject().put("id",t.id).put("talent",t.talent).put("type",t.type.name).put("remaining",t.remainingFilms).put("fee",t.fee).put("advance",t.advance).put("share",t.profitShare).put("expires",t.expiresDay)) } }).put("crafts",JSONObject().apply { s.crafts.forEach { (k,v) -> put(k.name,v.name) } }).put("stage",s.stage).put("response",s.response?.name ?: "").put("research",JSONArray(s.research.toList())).put("owned",owned).put("genreHits", JSONObject().apply { c.genreHits.forEach { (g, hits) -> put(g.name, hits) } }).put("pending", pending ?: JSONObject.NULL).put("rivals", rivals).put("version", 1).put("cash", c.cash)
            .put("completed", c.completed).put("credibility", c.credibility).put("audience", c.audience)
            .put("seed", c.seed).put("economicDifficulty", c.difficulty.name).put("history", a)
            .put("studioIdentity", StudioIdentityPersistence.encode(s.studioIdentity))
            .put("storyLibrary", StoryLibraryPersistence.encode(s.storyLibrary))
            .put("marketEconomy", s.marketEconomy).put("requiresOwnedCrew", s.requiresOwnedCrew)
            .put("craftAssets", s.craftAssets.encode())
            .put("craftStaff", StudioCraftStaffPersistence.encode(s.craftStaff))
            .put("rivalFilmCredits", JSONArray().apply { s.rivalFilmCredits.forEach { put(it.encode()) } })
            .put("rosterSeed", s.rosterSeed)
            .put("studioRent", s.rent.encode()).put("researchLab", s.lab.encode()).put("studioCare", s.care.encode())
            .put("cashJournal", nextJournal.encode()).toString()
    }
}
