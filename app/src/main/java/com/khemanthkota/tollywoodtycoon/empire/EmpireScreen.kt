package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray

internal fun artisticCredibility(history: List<FilmResult>): Int {
    val recent = history.takeLast(10)
    return ((recent.sumOf { it.quality.coerceIn(0,100) } + 250.0) / (recent.size + 5)).toInt().coerceIn(0,100)
}

internal fun commercialCredibility(history: List<FilmResult>): Int {
    val recent = history.takeLast(10)
    val scores = recent.map { film ->
        if (film.cost <= 0) 50.0 else (50.0 + 50.0 * film.profit.toDouble() / film.cost).coerceIn(0.0,100.0)
    }
    return ((scores.sum() + 250.0) / (scores.size + 5)).toInt().coerceIn(0,100)
}

internal fun streamingCredibility(history: List<FilmResult>): Int =
    (artisticCredibility(history) * 4 + commercialCredibility(history) * 6) / 10

internal fun productionFundsAvailable(cash: Int, budget: Int, payroll: Int, craft: Int = 0, contingency: Int = 0): Long =
    cash.toLong() - budget - payroll - craft - contingency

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
            directorAdjustmentLakh = p.optInt("directorAdjustmentLakh"),
            newcomerPromotionLakh = p.optInt("newcomerPromotionLakh").coerceAtLeast(0),
            newcomerAppealDelta = p.optInt("newcomerAppealDelta").coerceIn(-100, 100),
            newcomerSkillDelta = p.optInt("newcomerSkillDelta").coerceIn(-100, 100)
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
        craftSuppliers = CraftQuotePersistence.decodeSuppliers(p.optJSONObject("craftSuppliers"))
    )

private fun encodeProduction(p: Production): JSONObject = JSONObject().put("title", p.plan.title).put("genre", p.plan.genre.name)
            .put("cast", p.plan.cast.name).put("director", p.plan.director.name).put("budget", p.plan.budget)
            .put("creativeControl", p.plan.creativeControl.name)
            .put("supportingCast", EnsembleCastingPersistence.encode(p.plan.supportingCast))
            .put("leadPremiumLakh", p.plan.leadPremiumLakh).put("chemistryTest", p.plan.chemistryTest)
            .put("otherLead", p.plan.otherLead?.name).put("otherLeadPremiumLakh", p.plan.otherLeadPremiumLakh).put("directorAdjustmentLakh", p.plan.directorAdjustmentLakh).put("newcomerPromotionLakh", p.plan.newcomerPromotionLakh).put("newcomerAppealDelta", p.plan.newcomerAppealDelta).put("newcomerSkillDelta", p.plan.newcomerSkillDelta)
            .put("event", p.event).put("seed", p.seed).put("primary",p.plan.hybrid?.primary?.name ?: "").put("secondary",p.plan.hybrid?.secondary?.name ?: "").put("tertiary",p.plan.hybrid?.tertiary?.name ?: "").put("scale",p.plan.hybrid?.scale?.name ?: "INDEPENDENT").put("potential",p.capability?.qualityPotential ?: -1).put("eventLedger",EmpireEventPersistence.encode(p.eventLedger))
            .put("storyScript", p.script?.name ?: "").put("originalPremise", p.originalPremise ?: "")
            .put("craftFees", CraftQuotePersistence.encode(p.craftFees))
            .put("craftSuppliers", CraftQuotePersistence.encodeSuppliers(p.craftSuppliers))

private fun encodeOtt(offer: RightsOffer?): Any = offer?.let { JSONObject().put("buyer",it.buyer).put("guarantee",it.guaranteedLakh).put("bonus",it.bonusLakh).put("threshold",it.grossThresholdLakh).put("window",it.theatricalWindowDays).put("direct",it.directStreaming) } ?: JSONObject.NULL
private fun decodeOtt(j: JSONObject?): RightsOffer? = j?.let { RightsOffer(it.getString("buyer"),RightsCategory.OTT,it.getInt("guarantee"),it.optInt("bonus"),it.optInt("threshold"),it.optInt("window"),it.optBoolean("direct")) }

private fun encodeNegotiations(offers: List<RightsNegotiation>): JSONArray = JSONArray().apply {
    offers.forEach { negotiation ->
        put(JSONObject()
            .put("offer", encodeOtt(negotiation.offer))
            .put("rounds", negotiation.rounds)
            .put("status", negotiation.status.name)
            .put("expiresDay", negotiation.expiresDay ?: -1)
            .put("basis", negotiation.basis?.let { basis ->
                JSONObject().put("guarantee", basis.guarantee)
                    .put("valuation", basis.valuation).put("current", basis.currentValuation)
            }))
    }
}
private fun decodeNegotiations(arr: JSONArray?): List<RightsNegotiation> = if(arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
    val j = arr.getJSONObject(i)
    val basis = j.optJSONObject("basis")?.let { saved ->
        val guarantee = saved.optInt("guarantee", -1)
        val valuation = saved.optInt("valuation")
        val current = saved.optInt("current", valuation)
        if (guarantee >= 0 && valuation > 0 && current > 0) OttQuoteBasis(guarantee, valuation, current) else null
    }
    decodeOtt(j.optJSONObject("offer"))?.let {
        RightsNegotiation(it, j.optInt("rounds"), DealStatus.valueOf(j.optString("status", "OPEN")),
            j.optInt("expiresDay", -1).takeIf { day -> day >= 0 }, basis)
    }
}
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

internal fun Save.hasBlockingProductionEvent(): Boolean {
    val movie = pending ?: return false
    return movie.eventLedger.pendingId != null ||
        ProductionEventSchedule.due(stage, movie, gameDay, stageReadyDay, releaseDay) != null ||
        (movie.event && stage == 1 && response == null && gameDay >= stageReadyDay)
}

private fun decodeTalentRoster(json: JSONObject?): TalentRoster {
    val items = json?.optJSONArray("discovered") ?: return TalentRoster()
    val discovered = (0 until items.length()).mapNotNull { index ->
        Talent.entries.firstOrNull { it.requiresScouting && it.name == items.optString(index) }
    }.toSet()
    val newcomers = json.optJSONArray("newcomers")?.let { entries ->
        (0 until entries.length()).mapNotNull { index ->
            val entry = entries.optJSONObject(index) ?: return@mapNotNull null
            val talent = discovered.firstOrNull { it.name == entry.optString("talent") } ?: return@mapNotNull null
            talent to NewcomerCareer(talent, entry.optInt("debutDay").coerceAtLeast(0),
                entry.optInt("popularity", 10).coerceIn(0, 100),
                entry.optInt("films").coerceAtLeast(0),
                entry.optInt("acting", talent.skill).coerceIn(0, 100))
        }.toMap()
    } ?: emptyMap()
    return TalentRoster(discovered, json.optInt("nextScoutingDay").coerceAtLeast(0),
        newcomers, json.optInt("nextIntakeDay", NewcomerIntake.INTERVAL_DAYS).coerceAtLeast(0))
}

private fun encodeTalentRoster(roster: TalentRoster) = JSONObject()
    .put("discovered", JSONArray(roster.discovered.map { it.name }))
    .put("nextScoutingDay", roster.nextScoutingDay)
    .put("nextIntakeDay", roster.nextIntakeDay)
    .put("newcomers", JSONArray().apply {
        roster.newcomers.values.forEach { career ->
            put(JSONObject().put("talent", career.talent.name).put("debutDay", career.debutDay)
                .put("popularity", career.popularity).put("films", career.films).put("acting", career.acting))
        }
    })

private data class PremiereResult(
    val film: FilmResult,
    val pendingOttPayment: StreamingPayment?,
    val lead: Talent,
    val historical: Boolean
)

internal data class Save(val career: Career = Career(seed = kotlin.random.Random.nextInt()), val history: List<FilmResult> = emptyList(), val pending: Production? = null, val owned: List<StudioAsset> = emptyList(), val research: Set<String> = emptySet(), val stage: Int = 0, val response: Response? = null, val crafts: Map<FilmCraft,CraftInvestment> = emptyMap(), val contracts: List<TalentContract> = emptyList(), val loans: List<StudioLoan> = emptyList(), val overdue: Int = 0, val managers: List<StudioManager> = emptyList(), val slots: ProductionSlots = ProductionSlots(), val releaseDay: Int? = null, val gameDay: Int = 0, val stageReadyDay: Int = 0, val ottDeal: RightsOffer? = null, val ottOffers: List<RightsNegotiation> = emptyList(), val streamingPayments: List<StreamingPayment> = emptyList(), val accounts: BusinessAccounts = BusinessAccounts(), val theaters: List<StudioTheater> = emptyList(), val relationships: StudioRelationships = StudioRelationships(), val talentRoster: TalentRoster = TalentRoster(), val studioIdentity: StudioIdentity = StudioIdentity(), val storyLibrary: StoryLibrary = StoryLibrary(), val craftStaff: CraftStaff = CraftStaff(), val requiresOwnedCrew: Boolean = false, val craftAssets: CraftAssets = CraftAssets(), val supplierAgreements: List<SupplierAgreement> = emptyList())
internal fun newStudioSave(seed: Int, difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD): Save =
    Save(career = Career.newStudio(seed, difficulty), requiresOwnedCrew = true)

internal class CareerStore(context: Context, slot: String = "legacy") {
    private val prefs = empireCareerPreferences(context, slot)
    var journal by mutableStateOf(CashJournal())
        private set
    private var lastCash: Int? = null
    var notice by mutableStateOf("")
        private set

    fun load(): Save {
        val raw = prefs.getString("career", null) ?: return newStudioSave(kotlin.random.Random.nextInt())
        return try {
            decodeSave(raw)
        } catch (failure: Exception) {
            val backup = prefs.getString("career_backup", null) ?: throw failure
            // Never downgrade a save written by a newer version.
            val version = try { JSONObject(raw).optInt("version", -1) } catch (_: Exception) { -1 }
            if (version > 1) throw failure
            val recovered = decodeSave(backup)
            // Keep the damaged bytes for future recovery and restore atomically.
            if (!prefs.edit().putString("career_damaged", raw)
                    .putString("career", backup).commit()) throw failure
            notice = "Career restored from the previous save. Recent progress may have been lost."
            recovered
        }
    }

    private fun decodeSave(raw: String): Save {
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
                posterStory = StoryScript.entries.firstOrNull { it.name == f.optString("posterStory") })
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
        lastCash = career.cash
        journal = CashJournal.decode(j.optJSONObject("cashJournal"))
        return Save(career, history, pending, j.optJSONArray("owned")?.let { arr -> (0 until arr.length()).map { i -> val x = arr.getJSONObject(i); StudioAsset(x.getString("id"), x.getString("technology"), x.optString("owner","player"), x.getInt("value"), x.optInt("debt",0), x.optString("renter","").takeIf { it.isNotEmpty() }, x.optInt("bookedUntil",0), x.optBoolean("auction",false)) } } ?: emptyList(), j.optJSONArray("research")?.let { arr -> (0 until arr.length()).map { arr.getString(it) }.toSet() } ?: emptySet(), j.optInt("stage",0), j.optString("response","").takeIf { it.isNotEmpty() }?.let { Response.valueOf(it) }, FilmCraft.values().mapNotNull { craft -> j.optJSONObject("crafts")?.optString(craft.name)?.takeIf { it.isNotEmpty() }?.let { craft to CraftInvestment.valueOf(it) } }.toMap(), j.optJSONArray("contracts")?.let { arr -> (0 until arr.length()).map { i -> val t = arr.getJSONObject(i); TalentContract(t.getString("id"),t.getString("talent"),"player",ContractType.valueOf(t.getString("type")),t.getInt("remaining"),t.getInt("fee"),t.getInt("advance"),t.getInt("share"),t.getInt("expires")) } } ?: emptyList(), j.optJSONArray("loans")?.let { arr -> (0 until arr.length()).map { i -> val l=arr.getJSONObject(i); StudioLoan(l.getString("id"),l.getInt("principal"),l.getInt("outstanding"),l.getInt("rate"),l.getInt("months")) } } ?: emptyList(), j.optInt("overdue",0), j.optJSONArray("managers")?.let { arr -> (0 until arr.length()).map { i -> val m=arr.getJSONObject(i); StudioManager(m.getString("id"),Department.valueOf(m.getString("department")),m.getInt("skill"),m.getInt("reliability"),m.getInt("salary"),m.optInt("experience")) } } ?: emptyList(), decodeSlots(j), j.optInt("releaseDay",-1).takeIf { it >= 0 }, j.optInt("gameDay", j.getInt("completed")*30), j.optInt("stageReadyDay",0), decodeOtt(j.optJSONObject("ottDeal")), decodeNegotiations(j.optJSONArray("ottOffers")), j.optJSONArray("streamingPayments")?.let { arr -> (0 until arr.length()).map { i -> val t=arr.getJSONObject(i); StreamingPayment(t.getString("film"),t.getString("buyer"),t.getInt("day"),t.getInt("amount")) } } ?: emptyList(), BusinessAccounts(j.optLong("taxableProfit"),j.optLong("businessArrears"),j.optLong("lastTax")), j.optJSONArray("theaters")?.let { a -> (0 until a.length()).map { i -> val t=a.getJSONObject(i); StudioTheater(t.getString("id"),TheaterAcquisition.valueOf(t.getString("type")),t.getInt("opening")) } } ?: emptyList(), StudioRelationships(j.optJSONObject("relationships")?.let { o -> o.keys().asSequence().associateWith { o.getInt(it) } } ?: emptyMap()), decodeTalentRoster(j.optJSONObject("talentRoster")), studioIdentity = StudioIdentityPersistence.decode(j.optJSONObject("studioIdentity")),
            storyLibrary = StoryLibraryPersistence.decode(j.optJSONArray("storyLibrary")),
            craftStaff = StudioCraftStaffPersistence.decode(j.optJSONObject("craftStaff")),
            requiresOwnedCrew = j.optBoolean("requiresOwnedCrew"), craftAssets = CraftAssets.decode(j.optJSONObject("craftAssets")), supplierAgreements = decodeSupplierAgreements(j.optJSONArray("supplierAgreements")))
    }
    fun write(
        s: Save,
        reason: String = "Studio transaction",
        known: List<Pair<String, Long>> = emptyList(),
    ): Boolean {
        val startingCash = lastCash ?: if (s.requiresOwnedCrew) EconomicDifficulty.STANDARD.newStudioCash else Career().cash
        val restarting = reason == "New studio"
        val nextJournal = if (restarting) CashJournal(started = s.gameDay)
            else journal.record(s.gameDay, startingCash, s.career.cash, known, reason)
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
                .put("posterStory", f.posterStory?.name))
        }
        val rivals = JSONArray()
        c.rivals.forEach { s -> rivals.put(JSONObject().put("name", s.name).put("cash", s.cash).put("genre", s.preferredGenre.name).put("ambition", s.ambition)) }
        val pending = s.pending?.let { encodeProduction(it) }
        val owned = JSONArray()
        s.owned.forEach { x -> owned.put(JSONObject().put("id",x.id).put("technology",x.technologyId).put("value",x.value).put("debt",x.debt).put("owner",x.owner).put("renter",x.renter ?: "").put("bookedUntil",x.bookedUntil).put("auction",x.auction)) }
        val previous = if (restarting) null else prefs.getString("career", null)
        val editor = prefs.edit()
        if (restarting) editor.remove("career_backup")
        else if (previous != null) {
            val savedCash = lastCash
            val savedJournal = journal
            try {
                decodeSave(previous)
                editor.putString("career_backup", previous)
            } catch (_: Exception) {
                // Preserve the last known good backup.
            } finally {
                lastCash = savedCash
                journal = savedJournal
            }
        }
        val committed = editor.putString("career", JSONObject().put("talentRoster", encodeTalentRoster(s.talentRoster)).put("theaters",JSONArray().apply { s.theaters.forEach { t -> put(JSONObject().put("id",t.id).put("type",t.acquisition.name).put("opening",t.openingDay)) } }).put("relationships",JSONObject().apply { s.relationships.scores.forEach { (k,v) -> put(k,v) } }).put("taxableProfit",s.accounts.taxableProfit).put("businessArrears",s.accounts.arrears).put("lastTax",s.accounts.lastTax).put("streamingPayments",JSONArray().apply { s.streamingPayments.forEach { t -> put(JSONObject().put("film",t.film).put("buyer",t.buyer).put("day",t.dueDay).put("amount",t.amount)) } }).put("ottOffers",encodeNegotiations(s.ottOffers)).put("ottDeal",encodeOtt(s.ottDeal)).put("stageReadyDay",s.stageReadyDay).put("gameDay",s.gameDay).put("releaseDay",s.releaseDay ?: -1).put("movieSlots",encodeSlots(s.slots)).put("selectedMovie",s.slots.selectedId ?: "").put("managers",JSONArray().apply { s.managers.forEach { m -> put(JSONObject().put("id",m.id).put("department",m.department.name).put("skill",m.skill).put("reliability",m.reliability).put("salary",m.salary).put("experience",m.experience)) } }).put("overdue",s.overdue).put("loans",JSONArray().apply { s.loans.forEach { l -> put(JSONObject().put("id",l.id).put("principal",l.principal).put("outstanding",l.outstanding).put("rate",l.annualRateBps).put("months",l.monthsRemaining)) } }).put("contracts",JSONArray().apply { s.contracts.forEach { t -> put(JSONObject().put("id",t.id).put("talent",t.talent).put("type",t.type.name).put("remaining",t.remainingFilms).put("fee",t.fee).put("advance",t.advance).put("share",t.profitShare).put("expires",t.expiresDay)) } }).put("crafts",JSONObject().apply { s.crafts.forEach { (k,v) -> put(k.name,v.name) } }).put("stage",s.stage).put("response",s.response?.name ?: "").put("research",JSONArray(s.research.toList())).put("owned",owned).put("genreHits", JSONObject().apply { c.genreHits.forEach { (g, hits) -> put(g.name, hits) } }).put("pending", pending ?: JSONObject.NULL).put("rivals", rivals).put("version", 1).put("cash", c.cash)
            .put("completed", c.completed).put("credibility", c.credibility).put("audience", c.audience)
            .put("seed", c.seed).put("economicDifficulty", c.difficulty.name).put("history", a)
            .put("studioIdentity", StudioIdentityPersistence.encode(s.studioIdentity))
            .put("storyLibrary", StoryLibraryPersistence.encode(s.storyLibrary))
            .put("requiresOwnedCrew", s.requiresOwnedCrew)
            .put("craftAssets", s.craftAssets.encode())
            .put("supplierAgreements", encodeSupplierAgreements(s.supplierAgreements))
            .put("craftStaff", StudioCraftStaffPersistence.encode(s.craftStaff))
            .put("cashJournal", nextJournal.encode()).toString()).commit()
        if (committed) {
            val change = s.career.cash.toLong() - startingCash
            val keyItems = known.filter { (label, amount) ->
                amount != 0L && (label.startsWith("Streaming") || label.startsWith("Salaries") || label.startsWith("Annual tax"))
            }
            if (keyItems.isNotEmpty()) {
                notice = keyItems.joinToString(" · ") { (label, amount) -> "$label ₹${kotlin.math.abs(amount)}L" }
            } else if (restarting) {
                notice = ""
            } else if (kotlin.math.abs(change) >= 25 && known.none { it.first == "Theater operations" }) {
                notice = "$reason · ${if (change > 0) "+" else "−"}₹${kotlin.math.abs(change)}L"
            }
            lastCash = s.career.cash
            journal = nextJournal
        }
        return committed
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmpireScreen(onBack: () -> Unit, modifier: Modifier = Modifier) = EmpireCareerGame(onBack, modifier)

@Composable
internal fun EmpireCareerGame(onBack: () -> Unit, modifier: Modifier, slot: String = "legacy", showSetup: Boolean = false) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store = remember(context, slot) { CareerStore(context, slot) }
    val audio = remember { EmpireAudio() }
    val audioPrefs = remember { context.getSharedPreferences("empire_audio", Context.MODE_PRIVATE) }
    var musicVolume by remember { mutableStateOf(audioPrefs.getFloat("music", .25f)) }
    var effectsVolume by remember { mutableStateOf(audioPrefs.getFloat("effects", .45f)) }
    var ambienceVolume by remember { mutableStateOf(audioPrefs.getFloat("ambience", .18f)) }
    var audioSettings by remember { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(true) }
    DisposableEffect(audio, context) {
        val owner = context as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when(event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> { foreground = false; audio.pause() }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> { foreground = true; audio.resume() }
                else -> Unit
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer); audio.release() }
    }
    LaunchedEffect(musicVolume, effectsVolume, ambienceVolume) {
        audio.musicVolume = musicVolume
        audio.effectsVolume = effectsVolume
        audio.ambienceVolume = ambienceVolume
        audioPrefs.edit().putFloat("music",musicVolume).putFloat("effects",effectsVolume).putFloat("ambience",ambienceVolume).apply()
    }
    val loaded = remember { runCatching { store.load() } }
    var save by remember { mutableStateOf(loaded.getOrNull() ?: Save()) }
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(Genre.ACTION) }
    var selectedScript by remember { mutableStateOf<StoryScript?>(null) }
    var originalSelected by remember { mutableStateOf(false) }
    var originalPremise by remember { mutableStateOf("") }
    var showScripts by remember { mutableStateOf(false) }
    var learningOpen by remember { mutableStateOf(false) }
    var secondaryGenres by remember { mutableStateOf(emptyList<StoryGenre>()) }
    var scale by remember { mutableStateOf(ProductionScale.INDEPENDENT) }
    var genrePopup by remember { mutableStateOf(false) }
    var cast by remember { mutableStateOf(Talent.NEWCOMER) }
    var leadActress by remember { mutableStateOf(Talent.SRAVYA_GUMMADI) }
    var supportingSelection by remember { mutableStateOf<Map<SupportingRole, Talent>>(emptyMap()) }
    fun selectLead(talent: Talent) {
        when (talent.role) {
            LeadRole.ACTOR -> cast = talent
            LeadRole.ACTRESS -> leadActress = talent
        }
        supportingSelection = supportingSelection.filterValues { it != talent }
    }
    var director by remember { mutableStateOf(Director.DEBUT) }
    var creativeControl by remember { mutableStateOf(DirectorCreativeControl.SHARED) }
    var budget by remember { mutableStateOf("200") }
    var pending by remember { mutableStateOf<Production?>(save.pending) }
    var error by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Studio") }
    var showCraftStaff by remember { mutableStateOf(false) }
    var showCraftLessons by remember { mutableStateOf(false) }
    fun chooseScript(script: StoryScript) {
        selectedScript = script
        originalSelected = false
        genre = script.genre
        if (title.isBlank()) title = script.title
        showScripts = false
        tab = "Produce"
    }
    var selectedCelebrity by remember { mutableStateOf<CelebrityProfile?>(null) }
    var resultPopup by remember { mutableStateOf<PremiereResult?>(null) }
    LaunchedEffect(tab, foreground, resultPopup, pending, save.stage, save.response) {
        if (foreground) audio.scene(when {
            resultPopup != null -> if (resultPopup?.film?.exhibition?.complete == false ||
                (resultPopup?.film?.profit ?: 0) > 0) "Premiere" else "Crisis"
            pending?.event == true && save.stage == 1 && save.response == null && tab == "Produce" -> "Crisis"
            else -> tab
        })
    }
    var clockSpeed by remember { mutableStateOf(0) }
    fun openCraftStaff() {
        clockSpeed = 0
        showCraftStaff = true
    }
    var ottDialogSeed by remember { mutableStateOf<Int?>(null) }
    var deadlineJump by remember { mutableStateOf<SimulationDeadline?>(null) }
    var deadlineSettingsOpen by remember { mutableStateOf(false) }
    val deadlinePrefs = remember { context.getSharedPreferences("empire_deadlines", Context.MODE_PRIVATE) }
    var guard by remember { mutableStateOf(DeadlineGuard.entries.firstOrNull {
        it.name == deadlinePrefs.getString("guard", "")
    } ?: DeadlineGuard.PAUSE) }
    var deadlineSound by remember { mutableStateOf(deadlinePrefs.getBoolean("sound", false)) }
    var deadlineVibration by remember { mutableStateOf(deadlinePrefs.getBoolean("vibration", false)) }
    var deadlineReducedMotion by remember { mutableStateOf(deadlinePrefs.getBoolean("reducedMotion", false)) }
    val haptic = LocalHapticFeedback.current
    var acknowledgedDeadlines by remember { mutableStateOf(emptySet<String>()) }
    var overriddenDeadlines by remember { mutableStateOf(emptySet<String>()) }
    fun activeDeadlines(state: Save): List<SimulationDeadline> =
        state.simulationDeadlines().filter { it.token(state.gameDay) !in acknowledgedDeadlines }
    fun effectiveSpeed(state: Save): Int = guardedSimulationSpeed(clockSpeed, guard,
        activeDeadlines(state).any {
            it.urgency(state.gameDay) == DeadlineUrgency.CRITICAL && it.token(state.gameDay) !in overriddenDeadlines
        })
    val visibleDeadlines = remember(save, acknowledgedDeadlines) { activeDeadlines(save) }
    val simulationSpeed = effectiveSpeed(save)
    val firstDeadline = visibleDeadlines.firstOrNull()?.token(save.gameDay)
    LaunchedEffect(firstDeadline, foreground) {
        if (firstDeadline != null && foreground && !save.hasBlockingProductionEvent()) {
            if (deadlineSound) audio.cue()
            if (deadlineVibration) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    fun chooseDeadlineSpeed(speed: Int) {
        overriddenDeadlines = visibleDeadlines.map { it.token(save.gameDay) }.toSet()
        clockSpeed = speed
    }
    fun acknowledgeDeadline(deadline: SimulationDeadline) {
        if (simulationSpeed < clockSpeed) clockSpeed = simulationSpeed
        val liveTokens = save.simulationDeadlines().map { it.token(save.gameDay) }.toSet()
        acknowledgedDeadlines = (acknowledgedDeadlines intersect liveTokens) + deadline.token(save.gameDay)
    }
    fun activateSlot(slot: ProductionSlot): Boolean {
        val current = save.pending
        val remaining = save.slots.movies.filterNot { it.id == slot.id }
        val parked = if (current == null) remaining else remaining + ProductionSlot(
            java.util.UUID.randomUUID().toString(), current, save.stage, save.response, save.crafts,
            save.releaseDay, save.stageReadyDay, save.ottDeal, save.ottOffers
        )
        val updated = save.copy(slots = ProductionSlots(parked), pending = slot.production, stage = slot.stage,
            response = slot.response, crafts = slot.crafts, releaseDay = slot.releaseDay,
            stageReadyDay = slot.stageReadyDay, ottDeal = slot.ottDeal, ottOffers = slot.ottOffers)
        if (!store.write(updated)) { error = "Save failed."; return false }
        save = updated
        pending = slot.production
        error = ""
        return true
    }
    fun reviewDeadline(deadline: SimulationDeadline) {
        clockSpeed = 0
        acknowledgeDeadline(deadline)
        when (deadline.destination) {
            DeadlineDestination.OTT -> {
                val slot = deadline.slotId?.let { id -> save.slots.movies.firstOrNull { it.id == id } }
                if (slot == null || activateSlot(slot)) {
                    tab = "Produce"
                    ottDialogSeed = save.pending?.seed
                }
            }
            DeadlineDestination.LIBRARY -> { tab = "Career"; deadlineJump = deadline }
            DeadlineDestination.CONTRACTS -> {
                val agreement = save.contracts.firstOrNull { "contract:${it.id}" == deadline.key }
                selectedCelebrity = Talent.entries.firstOrNull { it.name == agreement?.talent }?.profile()
                if (selectedCelebrity == null) { tab = "Assets"; deadlineJump = deadline }
            }
            DeadlineDestination.ASSETS -> { tab = "Assets"; deadlineJump = deadline }
        }
    }

    val queuedEvent = save.pending?.eventLedger?.pendingId?.let(EmpireEventCatalog::find)
    LaunchedEffect(save.pending, save.stage, save.gameDay, save.stageReadyDay, save.releaseDay) {
        val movie = save.pending ?: return@LaunchedEffect
        val event = ProductionEventSchedule.due(save.stage, movie, save.gameDay, save.stageReadyDay, save.releaseDay)
            ?: return@LaunchedEffect
        val updated = save.copy(pending = movie.copy(eventLedger = movie.eventLedger.queue(event)))
        if (store.write(updated)) { save = updated; pending = updated.pending; tab = "Produce" }
        else { clockSpeed = 0; error = "Event save failed." }
    }
    val incidentPending = queuedEvent != null || save.hasBlockingProductionEvent()
    LaunchedEffect(incidentPending) {
        if (incidentPending) tab = "Produce"
    }
    LaunchedEffect(simulationSpeed, foreground, incidentPending, learningOpen) {
        while (simulationSpeed > 0 && foreground && loaded.isSuccess && !incidentPending && !learningOpen) {
            kotlinx.coroutines.delay(4000L / simulationSpeed)
            if (save.hasBlockingProductionEvent() || effectiveSpeed(save) != simulationSpeed) break
            val day = save.gameDay + 1
            val settlement = settleStreaming(save.streamingPayments,day)
            var filmReceipts = 0
            var credibility = save.career.credibility
            var genreHits = save.career.genreHits
            val forecast = ReleaseSeasonPlanner.year(day/365, "Telugu", 0).forecast(day, "Telugu", 60, 100)
            val screenAllocations = LiveDistribution.screensFor(save.history, day, forecast.availableScreens,
                save.theaters.count { it.operating(day) })
            val films = save.history.mapIndexed { index, previous ->
                val run = previous.exhibition
                if (run == null || run.complete) previous
                else {
                    val collected = run.collect(previous, day, screenAllocations[index])
                    filmReceipts = Math.addExact(filmReceipts, collected.revenue - previous.revenue)
                    val genre = collected.genre
                    val earnedHit = if (run.distribution != null) collected.exhibition?.complete == true
                        else !EmpireMastery.isHit(previous)
                    if (genre != null && earnedHit && EmpireMastery.isHit(collected)) {
                        genreHits = genreHits + (genre to ((genreHits[genre] ?: 0) + 1))
                    }
                    if (collected.exhibition?.complete == true) {
                        credibility = (credibility + if (collected.profit >= 0) 4 else -5).coerceIn(0, 100)
                    }
                    collected
                }
            }
            val reserved = save.slots.movies.sumOf { it.commitment().total } + (save.pending?.let { it.plan.budget.toLong() + it.eventLedger.totalCost + EmpireProductionCrafts.assess(save.crafts, it.craftFees).extraCost + it.crisisReserve(save.response) } ?: 0L)
            val ownFilm = save.history.any { it.actualReleaseDay >= 0 && day-it.actualReleaseDay in 1..28 && it.gross > 0 }
            val occupancy = StudioEvents.occupancy(forecast.occupancy,ownFilm,forecast.rivals.size)
            val birthdays = StudioEvents.birthdays(day).filter { talent ->
                save.talentRoster.isAvailable(talent, save.career.completed) &&
                    (talent.specialty == null || talent.name in save.relationships.scores)
            }
            var relations = save.relationships
            var gifts = 0
            if(save.managers.isNotEmpty()) birthdays.forEach { talent ->
                if(StudioEvents.managerGift(save.career.cash-gifts,reserved,relations.score(talent.name))) {
                    gifts += 5
                    relations = relations.gift(talent.name,5)
                }
            }
            val theaterNet = save.theaters.sumOf { t -> t.dailyMargin(day,occupancy,ownFilm) - if(BusinessCalendar.monthBoundary(day) && t.operating(day)) t.acquisition.monthly else 0 }
            val facilities = closeStudioFacilities(save.owned, day)
            val operatingCosts = save.monthlyOperatingCosts(day)
            val business = BusinessCalendar.closeDay(
                day, Math.addExact(Math.addExact(save.career.cash, settlement.received), Math.addExact(filmReceipts, theaterNet - gifts)),
                save.accounts.record(theaterNet.toLong() + filmReceipts), save.managers.sumOf { it.salary } + save.craftStaff.salaries,
                reserved, operatingExpense = operatingCosts.total
            )
            val finance = FinanceLedger(business.cash,save.loans,save.overdue)
            val monthly = if(BusinessCalendar.monthBoundary(day)) {
                val available = (business.cash.toLong()-reserved).coerceAtLeast(0).toInt()
                val paid = FinanceLedger(available,save.loans,save.overdue).month()
                FinanceLedger(Math.addExact(business.cash-available,paid.cash),paid.loans,paid.overdue)
            } else finance
            val updated = save.copy(talentRoster = save.talentRoster.intake(day, save.career.completed), history = films, relationships=relations, owned = facilities.assets, gameDay = day, streamingPayments = settlement.remaining, accounts = business.accounts, loans = monthly.loans, overdue = monthly.overdue, career = save.career.copy(cash = monthly.cash, credibility = credibility, genreHits = genreHits, rivals = if(BusinessCalendar.monthBoundary(day)) StudioEvents.rivalMonth(save.career.rivals,day,save.career.seed) else save.career.rivals))
            val cashMovements = listOf(
                "Streaming payments collected" to settlement.received.toLong(),
                "Theatrical receipts" to filmReceipts.toLong(),
                "Theater operations" to theaterNet.toLong(),
                "Talent gifts" to -gifts.toLong(),
                "Salaries and benefits paid" to -business.payrollPaid,
                "Annual tax paid" to -business.taxPaid,
                "Studio operations paid" to -business.facilityPaid,
                "Previous bills paid" to -business.arrearsPaid,
                "Loan repayment" to (monthly.cash.toLong() - business.cash),
            )
            val repriced = OttValuation.reprice(updated)
            if (store.write(repriced, known = cashMovements)) save = repriced
            else { clockSpeed = 0; error = "Clock save failed." }
        }
    }
    val stages = listOf("Pre-production", "Principal photography", "Post-production", "Premiere")
    val c = save.career
    val castRoster = save.talentRoster.available(c.completed)
    val directorRoster = Director.available(c.completed)
    val reserves = save.productionReserves()
    val monthlyPayroll = reserves.payroll
    val loanReserve = reserves.loans
    val otherMovieReserve = reserves.parkedFilms
    val productionCash = reserves.cash
    val studioSpendingCash = productionCash.toLong() - monthlyPayroll - (save.pending?.let { movie ->
        movie.plan.budget.toLong() + movie.eventLedger.totalCost +
            EmpireProductionCrafts.assess(save.crafts, movie.craftFees).extraCost + movie.crisisReserve(save.response)
    } ?: 0L)
    if (queuedEvent != null) {
        val movie = save.pending
        if (movie != null) {
            val available = studioSpendingCash.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            val recommended = queuedEvent.managerChoice(save.managers, available)
            fun resolveEvent(choice: EventChoice) {
                val current = save.pending ?: return
                if (current.eventLedger.pendingId != queuedEvent.id || choice.cost > available) return
                val updated = save.resolveProductionEvent(queuedEvent, choice, available)
                if (store.write(updated)) { save = updated; pending = updated.pending; error = "" }
                else error = "Decision save failed."
            }
            AlertDialog(onDismissRequest = {}, title = {
                EmpireSection(queuedEvent.title, "Cost reduces the remaining film budget. Quality changes affect audience appeal and offer valuations. Delays push the stage schedule and may change your release date. The clock stays paused until you decide.")
            },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(60.dp)) {
                        EmpireStageScene(queuedEvent.stage.ordinal.coerceAtMost(3))
                    }
                    Text("Clock paused · ₹${available}L available")
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                    queuedEvent.choices.forEach { choice ->
                        val enabled = choice.cost <= available
                        val content: @Composable RowScope.() -> Unit = {
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(choice.label)
                                Text(
                                    "₹${choice.cost}L · Quality ${choice.quality} · ${choice.delay} days",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (choice == recommended) Text("Manager recommends", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (choice == recommended) {
                            Button(onClick = { resolveEvent(choice) }, enabled = enabled,
                                modifier = Modifier.fillMaxWidth(), content = content)
                        } else {
                            OutlinedButton(onClick = { resolveEvent(choice) }, enabled = enabled,
                                modifier = Modifier.fillMaxWidth(), content = content)
                        }
                    }
                } }, confirmButton = {})
        }
    }
    fun studioScreensOnDay(day: Int): Int =
        StudioExhibition.availableScreens(day, save.theaters, save.history, save.ottDeal?.directStreaming == true)
    fun stageIsReady(movie: Production): Boolean = save.gameDay >= save.stageReadyDay &&
        ProductionEventSchedule.complete(save.stage, movie) && movie.eventLedger.pendingId == null
    fun advanceStage(movie: Production, response: Response? = save.response) {
        if (save.pending != movie || !stageIsReady(movie) || save.stage >= 3) return
        val duration = when (save.stage) {
            0 -> 45
            1 -> 20
            else -> 0
        }
        val updated = OttValuation.reprice(save.copy(stage = save.stage + 1, response = response, stageReadyDay = save.gameDay + duration).reserveStageCrew())
        if (store.write(updated)) { save = updated; audio.event("clapper"); error = "" } else error = "Save failed."
    }
    fun finish(p: Production, response: Response? = null) {
        if (save.pending != p) return
        try {
            require(productionFundsAvailable(productionCash, p.plan.budget, monthlyPayroll, EmpireProductionCrafts.assess(save.crafts, p.craftFees).extraCost + p.eventLedger.totalCost, response?.cost ?: 0) >= 0) { "Insufficient reserved funds for production and payroll." }
            val forecast = save.releaseDay?.let {
                val day = save.gameDay
                ReleaseSeasonPlanner.around(day, "Telugu", 0)
                    .forecast(day, "Telugu", p.releaseAppeal(), 100, studioScreensOnDay(day), p.plan.genre)
            }
            val rights = save.ottDeal?.let { RightsBook().accept(it) } ?: RightsBook()
            val (rawNext, rawFilm) = EmpireEngine.finishWithRights(save.career, p, response, save.crafts, rights, forecast, staff = save.craftStaff, craftAssets = save.craftAssets)
            val agreements = p.plan.leads.mapNotNull { talent ->
                save.contracts.firstOrNull {
                    it.talent == talent.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay
                }?.let { talent to it }
            }
            val discount = agreements.sumOf { (talent, agreement) -> ((if (talent == p.plan.cast) p.plan.primaryLeadFee else p.plan.otherLeadFee) - agreement.fee).coerceAtLeast(0) }
            val projectedFilm = rawFilm.copy(
                cost = rawFilm.cost - discount,
                actualReleaseDay = save.gameDay,
                ottSold = save.ottDeal != null,
                studioIdentity = save.studioIdentity
            )
            val film = ExhibitionRun.open(projectedFilm, forecast)
            val payment = save.ottDeal?.let { StreamingPayment.from(p.plan.title,it,save.gameDay,projectedFilm.gross) }?.takeIf { it.dueDay > save.gameDay }
            val next = rawNext.copy(cash=save.career.cash+film.profit-(payment?.amount ?: 0),
                credibility = if (film.exhibition != null) c.credibility else rawNext.credibility, genreHits = if (film.exhibition?.distribution == null && EmpireMastery.isHit(film)) c.genreHits + (p.plan.genre to ((c.genreHits[p.plan.genre] ?: 0) + 1)) else c.genreHits)
            val agreementIds = agreements.map { it.second.id }.toSet()
            val updatedContracts = save.contracts.map {
                if (it.id in agreementIds) it.copy(remainingFilms = it.remainingFilms - 1) else it
            }
            val payroll = monthlyPayroll
            val finance = FinanceLedger(next.cash,save.loans,save.overdue)
            val reserved = save.slots.movies.sumOf { it.commitment().total } + payroll.toLong() + loanReserve + save.nextStudioOperatingCosts().total
            require(finance.cash.toLong() >= reserved) { "Settlement would consume funds reserved for other productions." }
            val supplierPayments = p.craftSuppliers.entries.filter { (role, _) ->
                save.crafts[role] in setOf(CraftInvestment.FREELANCE, CraftInvestment.OUTSOURCED)
            }.groupBy { it.value }.mapValues { (_, entries) ->
                entries.sumOf { (role, _) -> p.craftFees[role] ?: 0 }
            }.filterValues { it > 0 }
            var settledRelationships = save.ottDeal?.let { save.relationships.change(it.buyer,3) } ?: save.relationships
            supplierPayments.keys.forEach { name -> settledRelationships = settledRelationships.change("supplier:" + name, 2) }
            val settledAgreements = save.supplierAgreements.map { agreement ->
                val paid = supplierPayments[agreement.supplier] ?: 0
                if (paid > 0 && agreement.active(save.gameDay)) agreement.recordBooking(paid, save.gameDay) else agreement
            }
            val updated = save.copy(talentRoster = save.talentRoster.afterRelease(p.plan.leads, projectedFilm.quality, projectedFilm.performance?.occupancyPercent ?: projectedFilm.quality), supplierAgreements = settledAgreements, relationships = settledRelationships, accounts = save.accounts.record(film.profit.toLong()), career = next.copy(cash=finance.cash), loans=finance.loans, overdue=finance.overdue, history = save.history + film, craftStaff = save.craftStaff.completeFilm(save.crafts), streamingPayments = save.streamingPayments + listOfNotNull(payment), contracts = updatedContracts, pending = null, stage = 0, response = null, crafts = emptyMap(), releaseDay = null, ottDeal = null, ottOffers = emptyList())
            if (!store.write(updated, reason = "${film.title} release settlement", known = listOf(
                    "Producer receipts · ${film.title}" to (film.revenue.toLong() - (payment?.amount ?: 0)),
                    "Production expenses · ${film.title}" to -film.cost.toLong(),
                ))) { error = "Save failed. Please retry."; return }
            save = updated
            pending = null
            title = ""
            resultPopup = PremiereResult(film, payment, p.plan.cast, StoryGenre.HISTORICAL in p.plan.hybrid?.genres.orEmpty())
            audio.event(if (film.exhibition != null || film.profit > 0) "applause" else "crisis")
            tab = "Studio"
            error = ""
        } catch (e: Exception) { error = e.message ?: "Cannot complete film." }
    }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFFFD080), onPrimary = Color(0xFF372400),
        secondary = EmpireMint, tertiary = EmpireLilac,
        background = Color(0xFF0D1120), surface = Color(0xFF171E32),
        surfaceVariant = Color(0xDD252D48), onSurfaceVariant = Color(0xFFCDD4ED),
        secondaryContainer = Color(0xDD293D53), onSecondaryContainer = Color(0xFFD8F8F3),
        error = EmpireCoral,
    )) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(Modifier.fillMaxSize()) {
    val scene = when (tab) {
        "Produce" -> if (pending == null) 0 else save.stage
        "Market", "Career" -> 3
        "Assets" -> 2
        else -> 1
    }
    EmpireStageScene(scene)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        var showFinances by remember { mutableStateOf(false) }
        var showHelp by remember { mutableStateOf(false) }
        EmpireToolbar(save.gameDay, simulationSpeed, studioSpendingCash, { if (loaded.isSuccess) chooseDeadlineSpeed(it) }, onBack,
            { showFinances = true }, { audio.cue(); audioSettings = true }, { deadlineSettingsOpen = true }, { learningOpen = true }, { showHelp = true })
        if (showCraftLessons) EmpireCraftLessons { showCraftLessons = false }
        if (showHelp) EmpireBeginnerHelp(tab, save, { showHelp = false; learningOpen = true }) { showHelp = false }
        if (learningOpen) EmpireLearningCenter { learningOpen = false }
        val cashNotice = store.notice
        var showCashNotice by remember { mutableStateOf(false) }
        LaunchedEffect(cashNotice) {
            showCashNotice = cashNotice.isNotEmpty()
            if (showCashNotice) {
                kotlinx.coroutines.delay(4000)
                showCashNotice = false
            }
        }
        if (showCashNotice) TextButton(onClick = { showFinances = true; showCashNotice = false }) {
            Text(cashNotice, maxLines = 1)
        }
        if (deadlineSettingsOpen) DeadlineSettingsDialog(
            guard, deadlineSound, deadlineVibration, deadlineReducedMotion,
            { guard = it; deadlinePrefs.edit().putString("guard", it.name).apply() },
            { deadlineSound = it; deadlinePrefs.edit().putBoolean("sound", it).apply() },
            { deadlineVibration = it; deadlinePrefs.edit().putBoolean("vibration", it).apply() },
            { deadlineReducedMotion = it; deadlinePrefs.edit().putBoolean("reducedMotion", it).apply() },
            { deadlineSettingsOpen = false }
        )
        if (showFinances) StudioFinanceDashboard(save, studioSpendingCash, store.journal, monthlyPayroll) {
            showFinances = false
        }
        if (audioSettings) AlertDialog(
            onDismissRequest = { audioSettings = false },
            title = { Text("Studio audio") },
            text = { Column {
                Text("Music • ${(musicVolume*100).toInt()}%")
                Slider(value = musicVolume, onValueChange = { musicVolume = it })
                Text("Sound effects • ${(effectsVolume*100).toInt()}%")
                Slider(value = effectsVolume, onValueChange = { effectsVolume = it }, onValueChangeFinished = { audio.cue() })
                Text("Studio ambience • ${(ambienceVolume*100).toInt()}%")
                Slider(value = ambienceVolume, onValueChange = { ambienceVolume = it })
                TextButton(onClick = { musicVolume = 0f; effectsVolume = 0f; ambienceVolume = 0f }) { Text("Mute all") }
            } },
            confirmButton = { TextButton(onClick = { audioSettings = false }) { Text("Done") } }
        )
        if (loaded.isFailure) {
            Text("Career save could not be read. Existing data has not been overwritten.")
            return@Column
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        selectedCelebrity?.let { profile ->
            val talent = profile.talent
            val agreement = talent?.let { actor ->
                save.contracts.firstOrNull { it.talent == actor.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay }
            }
            val activeBooking = save.pending?.takeIf {
                save.stage < 3 && ((talent != null && talent in it.plan.castMembers) || profile.director == it.plan.director)
            }?.plan?.title
            val parkedBooking = talent?.let(save.slots::bookedProduction)
                ?: profile.director?.let(save.slots::bookedProduction)
            EmpireCelebrityProfile(profile, talent?.let { save.relationships.score(it.name) }, agreement,
                profile.studioFilmography(save.history), activeBooking ?: parkedBooking?.production?.plan?.title, save.gameDay) {
                selectedCelebrity = null
            }
        }
        resultPopup?.let { (film, payment, lead, historical) ->
            val animatedGross by animateIntAsState(targetValue = film.gross, animationSpec = tween(1200))
            AlertDialog(onDismissRequest = { resultPopup = null }, title = { Text("Premiere") },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpirePremierePoster(film, lead, historical,
                        listOfNotNull(film.credits?.leadActor, film.credits?.leadActress) + film.supportingCast.map { it.talent })
                    if (film.exhibition != null) Text("Opening day box office ₹${animatedGross} lakh")
                    else if (film.gross > 0) Text("Box office ₹${animatedGross} lakh")
                    if (film.exhibition?.complete == false) {
                        Text("Theatrical run underway. Follow daily collections in the movie library. The commercial result appears after day ${ExhibitionRun.DURATION}.")
                    }
                    val pendingAmount = payment?.amount ?: 0
                    Text("Cash result to date ₹${film.profit.toLong() - pendingAmount} lakh")
                    if (payment != null && payment.amount > 0) {
                        Text("OTT payment due from ${payment.buyer} · ₹${payment.amount} lakh · ${empireCalendarDate(payment.dueDay)}")
                        Text("Recognized result to date ₹${film.profit} lakh")
                    } else if (!film.ottSold) {
                        Text("OTT rights available to sell after release")
                    } else if (film.rights > 0) {
                        Text("OTT revenue included at release · ₹${film.rights} lakh")
                    }
                    film.commercialOutcome?.let { Text("Commercial result · ${it.label}") }
                    Text("Quality ${film.quality}/100")
                    film.performance?.takeUnless { it.directStreaming }?.audienceResponse?.let {
                        Text("Audience word of mouth · ${performanceLabel(it)}")
                    }
                } },
                confirmButton = { Button(onClick = { resultPopup = null }) { Text("Continue") } })
        }
        key(tab) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (c.completed == 0) {
            EmpirePanel(accent = EmpireMint) {
                Text("Try this next", color = EmpireMint, style = MaterialTheme.typography.titleSmall)
                Text(beginnerNextAction(tab, save))
                if (tab == "Studio") TextButton(onClick = { clockSpeed = 0; showCraftLessons = true }) {
                    Text("Meet the movie crew")
                }
            }
        }
        if (tab == "Studio") {
        StudioIdentityHeader(save.studioIdentity)
        if (pending == null && save.slots.movies.isEmpty()) {
            OutlinedButton(onClick = ::openCraftStaff, modifier = Modifier.fillMaxWidth()) {
                Text("Buy or upgrade craft resources")
            }
        }
        EmpireActionButton("Start / resume production", { tab = "Produce" }, Modifier.fillMaxWidth())
        EmpireStudioOverview(save, visibleDeadlines, ::reviewDeadline, { showFinances = true },
            { tab = "Assets" }, { tab = "Market" })
        var editIdentity by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { editIdentity = true }) { Text("Edit studio identity") }
        if (editIdentity) {
            StudioIdentityEditor(
                save.studioIdentity,
                onApply = { identity ->
                    val updated = save.copy(studioIdentity = identity)
                    val written = store.write(updated)
                    if (written) save = updated
                    written
                },
                onDismiss = { editIdentity = false }
            )
        }
        var showMilestones by remember { mutableStateOf(false) }
        OutlinedButton(onClick={showMilestones=true}) { Text("Career achievements") }
        if(showMilestones) AlertDialog(onDismissRequest={showMilestones=false},title={Text("Studio milestones")},text={Column {
            listOf(1 to "First premiere",5 to "Established producer",10 to "Studio veteran",25 to "Film mogul",50 to "Industry legend",100 to "Cinema empire").forEach { (goal,label) -> Text("$label • ${minOf(c.completed,goal)}/$goal ${if(c.completed>=goal) "✓" else ""}") }
        }},confirmButton={TextButton(onClick={showMilestones=false}) { Text("Close") }})
        StudioEvents.birthdays(save.gameDay).filter { it in castRoster }.forEach { Text("Birthday today: ${it.displayName}") }
        Text("Business arrears: ₹${save.accounts.arrears}L • Last annual tax: ₹${save.accounts.lastTax}L")
        fun openingFunds(difficulty: EconomicDifficulty) = if (save.requiresOwnedCrew) difficulty.newStudioCash else difficulty.openingCash
        val canSelectDifficulty = save.gameDay == 0 && c.completed == 0 &&
            c.cash == openingFunds(c.difficulty) && save.pending == null && save.slots.movies.isEmpty() &&
            save.loans.isEmpty() && save.owned.isEmpty() && save.theaters.isEmpty() &&
            save.contracts.isEmpty() && save.managers.isEmpty() && save.craftStaff.specialists.isEmpty() && save.craftAssets.levels.isEmpty() && save.research.isEmpty()
        Text("Economic difficulty • ${c.difficulty.label}")
        if (save.requiresOwnedCrew) {
            var setupGuide by remember { mutableStateOf(showSetup) }
            EmpireGameplayAction("Studio setup guide", "Learn which jobs to fund, how to save money for the movie, and how to start your first film.",
                onClick = { clockSpeed = 0; setupGuide = true })
            if (setupGuide) StudioSetupGuide(
                onOpenCrafts = { setupGuide = false; openCraftStaff() },
                onClose = { setupGuide = false },
            )
        }
        if (canSelectDifficulty) {
            var chooseDifficulty by remember { mutableStateOf(false) }
            OutlinedButton(onClick = { clockSpeed = 0; chooseDifficulty = true }) { Text("Choose starting difficulty") }
            if (chooseDifficulty) {
                AlertDialog(
                    onDismissRequest = { chooseDifficulty = false },
                    title = { Text("Economic difficulty") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            EconomicDifficulty.entries.forEach { difficulty ->
                                TextButton(onClick = {
                                    val updated = save.copy(career = c.copy(cash = openingFunds(difficulty), difficulty = difficulty))
                                    if (store.write(updated)) {
                                        save = updated
                                        chooseDifficulty = false
                                        error = ""
                                    } else error = "Difficulty save failed."
                                }) { Text(difficulty.label) }
                                Text("₹${openingFunds(difficulty)}L starting cash • ${difficulty.boxOfficeSharePercent}% of box office")
                                Text("Yearly loan rate at current credibility • ${difficulty.loanRateBps(c.credibility) / 100.0}%")
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { chooseDifficulty = false }) { Text("Close") } }
                )
            }
        }
        if(StudioEvents.distressed(c.cash,save.accounts.arrears+save.overdue.toLong()) || c.cash<0) {
            Text("Financial distress: sell assets or arrange financing.",color=MaterialTheme.colorScheme.error)
            var confirmBankruptcy by remember { mutableStateOf(false) }
            OutlinedButton(onClick={confirmBankruptcy=true}) { Text("Declare bankruptcy") }
            if(confirmBankruptcy) AlertDialog(onDismissRequest={confirmBankruptcy=false},title={Text("Close studio and restart?")},text={Text("This ends your current career, cancels productions and removes assets, debts and film history. Start a new studio.")},confirmButton={TextButton(onClick={
                val updated = newStudioSave(kotlin.random.Random.nextInt(), c.difficulty).copy(studioIdentity = save.studioIdentity)
                if(store.write(updated, reason = "New studio")) { clockSpeed=0; save=updated; pending=null; cast=Talent.NEWCOMER; leadActress=Talent.SRAVYA_GUMMADI; director=Director.DEBUT; confirmBankruptcy=false; error="" } else error="Save failed."
            }) { Text("Restart career") }},dismissButton={TextButton(onClick={confirmBankruptcy=false}) { Text("Cancel") }})
        }
        if(save.managers.isNotEmpty()) Text("Managers send affordable birthday gifts to studio contacts.")
        var showNews by remember { mutableStateOf(false) }
        OutlinedButton(onClick={showNews=true}) { Text("Industry news") }
        if(showNews) AlertDialog(onDismissRequest={showNews=false},title={Text("Industry news • ${empireCalendarDate(save.gameDay)}")},text={Column(Modifier.verticalScroll(rememberScrollState())) { IndustryNews.headlines(save.gameDay,c,save.history).forEach { Text(it); HorizontalDivider() } }},confirmButton={TextButton(onClick={showNews=false}) { Text("Close") }})
        val last = save.history.lastOrNull()
        if (last != null) {
            EmpirePanel {
                val leads = listOfNotNull(last.credits?.leadActor, last.credits?.leadActress)
                EmpirePremierePoster(last, leads.firstOrNull(), cast = leads + last.supportingCast.map { it.talent })
                val liveRun = last.exhibition?.takeUnless { it.complete }
                if (liveRun != null) {
                    Text("Theatrical run · Day ${liveRun.daysCollected}/${ExhibitionRun.DURATION} · Box office to date ₹${last.gross}L")
                } else {
                    Text("Box office ₹${last.gross}L · Studio profit ₹${last.profit}L",
                        color = if (last.profit >= 0) EmpireMint else EmpireCoral)
                }
            }
        }
        }
        if (tab == "Produce") {
            EmpireSection("Production portfolio", "Greenlight commits cash and principal cast. Park an active project to start another. Parked films continue to reserve their budgets and talent.")
            if (c.completed == 0 && pending == null) Text(beginnerNextAction("Produce", save), color = EmpireMint)
            if (pending != null) {
                EmpireGameplayAction("Park movie / start another",
                    "Switch away from this film and open a new draft. Its budget, crew bookings and signed agreements stay committed.",
                    onClick = {
                    val current = pending ?: return@EmpireGameplayAction
                    val slot = ProductionSlot(java.util.UUID.randomUUID().toString(), current, save.stage, save.response, save.crafts, save.releaseDay, save.stageReadyDay, save.ottDeal, save.ottOffers)
                    val parked = ProductionSlots(save.slots.movies + slot)
                    val updated = save.copy(slots = parked, pending = null, stage = 0, response = null, crafts = emptyMap(), releaseDay = null, ottDeal = null, ottOffers = emptyList())
                    if (store.write(updated)) { save = updated; pending = null; title = ""; error = "" } else error = "Save failed."
                })
            }
            save.slots.movies.forEach { slot ->
                EmpireGameplayAction("Resume ${slot.production.plan.title} • Stage ${slot.stage + 1}",
                    "Open this production with its saved decisions and commitments. Any active film moves to the parked portfolio.") {
                    activateSlot(slot)
                }
            }

        val p = pending
        if (p != null) {
            val stage = save.stage.coerceIn(0,3)
            val earliestRelease = maxOf(save.gameDay, save.stageReadyDay) + listOf(65,20,0,0)[stage]
            val forecastRelease = maxOf(earliestRelease, save.releaseDay ?: earliestRelease)
            val plannedDays = (0..3).map { ProductionEventSchedule.plannedStageDuration(it, p.plan.creativeControl) }
            val baseDuration = plannedDays[stage]
            val stageEvents = ProductionEventSchedule.stages(stage)
            val addedDays = p.eventLedger.decisions.sumOf { decision ->
                if (EmpireEventCatalog.find(decision.eventId)?.stage in stageEvents) decision.delay else 0
            }
            val duration = baseDuration + addedDays
            val remaining = (save.stageReadyDay - save.gameDay).coerceAtLeast(0)
            val elapsed = (duration - remaining).coerceIn(0, duration)
            val fraction = if (duration == 0) 1f else elapsed.toFloat() / duration
            val overall = (plannedDays.take(stage).sum() + baseDuration * fraction) / plannedDays.sum()
            Box(Modifier.fillMaxWidth().heightIn(min = 180.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(p.plan.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("Stage ${stage+1} of 4 • ${stages[stage]}", color = Color.White)
                    if (remaining > 0) Text("$remaining game days remaining", color = Color.White)
                    val activities = listOf(
                        listOf("Script development","Casting discussions","Location scouting","Crew and schedule preparation"),
                        listOf("Set preparation","Principal photography","Action and dialogue scenes","Final scenes and pickups"),
                        listOf("Rough cut editing","Visual effects and sound design","Music and color grading","Final mastering"),
                        listOf("Premiere preparation")
                    )[stage]
                    val activityIndex = (fraction * activities.size).toInt().coerceIn(0, activities.lastIndex)
                    Text("Now: ${activities[activityIndex]}", color = Color.White)
                    val activity = when {
                        queuedEvent != null -> queuedEvent.title
                        remaining > 0 -> "Stage ready ${empireCalendarDate(save.stageReadyDay)}"
                        stage == 3 && save.releaseDay == null -> "Choose a release date"
                        stage == 3 && forecastRelease > save.gameDay -> "Release booked for ${empireCalendarDate(forecastRelease)}"
                        else -> "Ready to continue"
                    }
                    Text(activity, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text("Production work: ${(overall*100).toInt()}%", color = Color.White)
                    LinearProgressIndicator(progress = { overall }, modifier = Modifier.fillMaxWidth(), color = EmpireMint)
                    Spacer(Modifier.height(8.dp))
                    Text("Estimated release: ${empireCalendarDate(forecastRelease)}", color = Color.White)
                    Text("Current stage: ${(fraction*100).toInt()}%", color = Color.White)
                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth(), color = EmpireLilac)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                p.plan.leads.forEach { lead ->
                    TextButton(onClick = { selectedCelebrity = lead.profile() }) {
                        Text("${lead.role.label} • ${lead.displayName}")
                    }
                }
                p.plan.supportingCast.forEach { performer ->
                    TextButton(onClick = { selectedCelebrity = performer.talent.profile() }) {
                        Text("${performer.role.label} • ${performer.talent.displayName}")
                    }
                }
                TextButton(onClick = { selectedCelebrity = p.plan.director.profile() }) {
                    Text("Director • ${p.plan.director.displayName}")
                }
            }
            Card { Column(Modifier.padding(16.dp)) {
                Text(listOf("Finalize cast and production budget.","Shoot the movie on set.","Complete editing and prepare the release.","Release the film and reveal box office results.")[stage])
                Text("Committed budget: ₹${p.plan.budget} lakh")
                Text("Cast and director fees included · ₹${p.plan.remuneration}L")
                if (p.plan.chemistryTest) Text("Screen test and rehearsal included · ₹${p.plan.chemistryTestCost}L")
                Text("${p.plan.creativeControl.label} · Director fee ₹${p.plan.directorFee} lakh")
            } }
            p.script?.let { Text("Story · ${it.title}") }
            p.originalPremise?.let { Text("Original story · $it") }
            val extra = EmpireProductionCrafts.assess(save.crafts, p.craftFees).extraCost + p.eventLedger.totalCost
            val payrollReserve = monthlyPayroll
            val responseReserve = p.crisisReserve(save.response)

            // Reprice only open negotiations using the change in committed craft investment.
            fun repriceCraftOffers(plan: CraftSourcingPlan): List<RightsNegotiation> {
                if (save.ottDeal != null) return save.ottOffers
                val oldCost = EmpireProductionCrafts.assess(save.crafts, save.pending?.craftFees.orEmpty()).extraCost
                val newCost = plan.cost
                fun factor(cost: Int) = 100 + (cost.toLong()*30 / p.plan.budget.coerceAtLeast(1)).toInt().coerceIn(0,30)
                return save.ottOffers.map { deal ->
                    if (deal.basis != null || !deal.isOpenOn(save.gameDay)) deal else deal.copy(offer=deal.offer.copy(
                        guaranteedLakh=(deal.offer.guaranteedLakh.toLong()*factor(newCost)/factor(oldCost)).toInt().coerceAtLeast(1)))
                }
            }

            val craftStage = CraftStage.entries[stage]
            val craftBudget = productionFundsAvailable(
                productionCash, p.plan.budget, payrollReserve, p.eventLedger.totalCost, responseReserve,
            )
            val craftMarket = save.resourceMarket(p)
            val craftPlan = CraftSourcingPlan(save.crafts, p.craftFees, p.craftSuppliers)
            fun applyCraftPlan(plan: CraftSourcingPlan) {
                val movie = save.pending ?: return
                val updated = OttValuation.reprice(save.copy(
                    pending = movie.copy(craftFees = plan.fees, craftSuppliers = plan.suppliers),
                    crafts = plan.assignments,
                    ottOffers = repriceCraftOffers(plan),
                ))
                if (store.write(updated)) { save = updated; pending = updated.pending; audio.cue(); error = "" }
                else error = "Save failed."
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    var expanded by remember(p.seed) { mutableStateOf(false) }
                    val remainingCash = productionFundsAvailable(productionCash, p.plan.budget, payrollReserve, extra, responseReserve)
                    TextButton(onClick = { expanded = !expanded }) {
                        Text(if (expanded) "Hide production finances" else "Production finances · ₹${remainingCash}L available")
                    }
                    if (expanded) {
                        Text("Base film: ₹${p.plan.budget}L • Craft sourcing: ₹${extra - p.eventLedger.totalCost}L")
                        Text("Payroll: ₹${payrollReserve}L • Crisis reserve: ₹${responseReserve}L")
                        Text("Uncommitted cash: ₹${productionFundsAvailable(productionCash,p.plan.budget,payrollReserve,extra,responseReserve)}L")
                        Text("Event commitments: ₹${p.eventLedger.totalCost}L")
                        Text("Craft roles assigned: ${save.crafts.size}/${FilmCraft.entries.size}")
                        save.crafts.entries.forEach { (craft, investment) ->
                            Text("${craft.name.replace('_',' ')}: ${investment.sourceLabel} (+₹${p.craftFees[craft] ?: investment.cost}L)")
                        }
                    }
                }
            }
            if (save.managers.isNotEmpty()) {
                Button(onClick = {
                    var plan = craftPlan
                    val roles = EmpireProductionCrafts.available(c.completed, craftStage)
                    save.managers.forEach { manager ->
                        val limit = minOf(craftBudget, plan.cost + 30L)
                        val remaining = (limit - plan.cost).coerceIn(0L, 30L).toInt()
                        val report = EmpireManagers.recommend(
                            manager, ManagerPolicy(Delegation.AUTOMATIC, 30),
                            roles.filter { it !in plan.assignments }, remaining,
                        )
                        report.choices.forEach { (role, recommendation) ->
                            val source = if (recommendation == CraftInvestment.PREMIUM) CraftInvestment.OUTSOURCED
                                else CraftInvestment.FREELANCE
                            plan = plan.assign(craftStage, listOf(role), source, limit, craftMarket)
                                ?: plan.assign(craftStage, listOf(role), CraftInvestment.FREELANCE, limit, craftMarket)
                                ?: plan
                        }
                    }
                    if (plan != craftPlan) applyCraftPlan(plan)
                }) { Text("Apply manager recommendations • max ₹30L each") }
            }
            val stageRoleCount = FilmCraft.entries.count { it.stage.ordinal >= craftStage.ordinal }
            val assignedRoleCount = save.crafts.keys.count { it.stage.ordinal >= craftStage.ordinal }
            var showCraftSources by remember(p.seed, stage) { mutableStateOf(false) }
            EmpireGameplayAction("Department sourcing · $assignedRoleCount/$stageRoleCount roles assigned",
                "Compare fees, quality and availability by stage. Available internal resources are assigned when a stage begins. Accept paid alternatives individually or choose the base crew.") {
                showCraftSources = true
            }
            if (showCraftSources) {
                EmpireCraftSourcing(
                    craftStage, craftPlan, craftBudget, p.plan.budget, craftMarket,
                    onAssign = { roles, investment ->
                        val latest = CraftSourcingPlan(save.crafts, save.pending?.craftFees.orEmpty(), save.pending?.craftSuppliers.orEmpty())
                        latest.assign(craftStage, roles, investment ?: CraftInvestment.BASE_CREW, craftBudget, craftMarket)?.let(::applyCraftPlan)
                    },
                    onAutoPlan = {
                        val latest = CraftSourcingPlan(save.crafts, save.pending?.craftFees.orEmpty(), save.pending?.craftSuppliers.orEmpty())
                        applyCraftPlan(latest.autoPlan(craftStage, craftBudget, p.plan.budget, craftMarket))
                    },
                    onDismiss = { showCraftSources = false },
                )
            }
            OutlinedButton(onClick = {
                if(save.ottDeal == null && save.ottOffers.all { it.hasExpired(save.gameDay) }) {
                    val updated = save.copy(ottOffers = OttValuation.openOffers(save))
                    if(store.write(updated)) { save=updated; ottDialogSeed=p.seed } else error="Save failed."
                } else ottDialogSeed=p.seed
            }) { Text(save.ottDeal?.let { "OTT signed: ${it.buyer}" } ?: "Explore OTT offers") }
            if (ottDialogSeed == p.seed) {
                val signed = save.ottDeal
                AlertDialog(onDismissRequest = { ottDialogSeed = null }, title = { Text("Streaming rights") },
                    text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EmpireInfo("OTT exclusivity", "A streaming-only agreement replaces theatrical revenue. A 28-day theatrical window keeps cinemas first and schedules payment after release.")
                        if (signed != null) {
                            Text("${signed.buyer} · Signed guarantee ₹${signed.guaranteedLakh}L")
                            Text(if (signed.directStreaming) "Streaming exclusive · Pays at release"
                                else "Theatrical-first · Pays ${signed.theatricalWindowDays} days after release")
                            if (signed.bonusLakh > 0) {
                                Text("Additional ₹${signed.bonusLakh}L if theatrical gross reaches ₹${signed.grossThresholdLakh}L.")
                            }
                        }
                        else {
                            val offers = save.ottOffers
                            fun persistOffers(next: List<RightsNegotiation>) {
                                val updated = save.copy(ottOffers=next)
                                if(store.write(updated)) save=updated else error="Save failed."
                            }
                            offers.forEachIndexed { index, deal ->
                                StreamingComparisonCard(
                                    deal,
                                    day = save.gameDay,
                                    changeWindow = changeWindow@{ window ->
                                        if (save.ottOffers.getOrNull(index) != deal || !deal.isOpenOn(save.gameDay)) return@changeWindow
                                        val previous = deal.offer.theatricalWindowDays
                                        if (window == previous) return@changeWindow
                                        val revised = deal.offer.copy(
                                            theatricalWindowDays = window,
                                            guaranteedLakh = (deal.offer.guaranteedLakh.toLong() *
                                                (150 - window) / (150 - previous).coerceAtLeast(1))
                                                .coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
                                        )
                                        persistOffers(offers.mapIndexed { i, old -> if (i == index) old.changeTerms(revised) else old })
                                    },
                                    counter = counter@{
                                        if (save.ottOffers.getOrNull(index) != deal || !deal.isOpenOn(save.gameDay)) return@counter
                                        persistOffers(offers.mapIndexed { i, old ->
                                            if (i == index) old.counter(
                                                (old.offer.guaranteedLakh.toLong() * 120 / 100).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                                                streamingCredibility(save.history),
                                            ) else old
                                        })
                                    },
                                    accept = accept@{
                                        if (save.ottDeal != null || save.ottOffers.getOrNull(index) != deal ||
                                            !deal.isOpenOn(save.gameDay)) return@accept
                                        val updated = save.copy(ottDeal = deal.offer)
                                        if (store.write(updated)) { save = updated; ottDialogSeed = null } else error = "Save failed."
                                    },
                                    reject = reject@{
                                        if (save.ottOffers.getOrNull(index) != deal || !deal.isOpenOn(save.gameDay)) return@reject
                                        persistOffers(offers.mapIndexed { i, old ->
                                            if (i == index) old.copy(status = DealStatus.WALKED_AWAY) else old
                                        })
                                    }
                                )
                            }
                        }
                    } }, confirmButton = { TextButton(onClick = { ottDialogSeed=null }) { Text("Close") } })
            }
            val ready = stageIsReady(p)
            if (save.gameDay < save.stageReadyDay) Text("Production in progress • ${save.stageReadyDay-save.gameDay} days remaining. Use the game clock to advance.")
            if (stage == 1 && p.event && save.response == null) {
                if (ready) {
                    AlertDialog(onDismissRequest = {}, title = { Text("Equipment failure") },
                        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text("Choose a response to continue production.")
                            Response.values().forEach { response ->
                                Button(enabled = response.cost == 0 || productionFundsAvailable(productionCash, p.plan.budget, payrollReserve, extra, response.cost) >= 0,
                                    onClick = { advanceStage(p, response) }) {
                                    Text("${response.name} • ₹${response.cost}L • Left ₹${productionFundsAvailable(productionCash,p.plan.budget,payrollReserve,extra,response.cost)}L")
                                }
                            }
                            Text("A no-cost response remains available even when your studio has a funding shortfall. You must still cover committed costs before release.")
                            Text("Your decision is saved and affects the final film.")
                        } }, confirmButton = {})
                }
            } else if (stage == 3) {
                val earliest = maxOf(save.gameDay, save.stageReadyDay)
                val releaseCalendar = remember(earliest / 365) { ReleaseSeasonPlanner.around(earliest, "Telugu", 0) }
                ReleaseDatePicker(
                    releaseCalendar,
                    earliest, "Telugu", p.releaseAppeal(), 100, save.releaseDay, p.plan.genre, ::studioScreensOnDay,
                    directStreaming = save.ottDeal?.directStreaming == true,
                ) { day ->
                    val updated = OttValuation.reprice(save.copy(releaseDay = day))
                    if (store.write(updated)) save=updated else error="Save failed."
                }

            }
            if (stage == 0) TextButton(onClick = {
                val updated = save.copy(pending = null, stage = 0, response = null, crafts = emptyMap(), releaseDay = null, ottDeal = null, ottOffers = emptyList())
                if (store.write(updated)) { save = updated; pending = null } else error = "Save failed."
            }) { Text("Cancel uncommitted production") }
        } else {
            OutlinedTextField(title, { title = it }, label = { Text("Movie title") }, singleLine = true)
            val ownedScripts = save.storyLibrary.owned
            val script = selectedScript?.takeIf { it in ownedScripts && it.genre == genre }
            Text("Story · required", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = originalSelected, onClick = {
                    originalSelected = true
                    selectedScript = null
                }, label = { Text("Original story") })
                ownedScripts.forEach { owned ->
                    FilterChip(selected = owned == script, onClick = { chooseScript(owned) }, label = { Text(owned.title) })
                }
            }
            if (originalSelected) {
                OutlinedTextField(originalPremise, { originalPremise = it.take(240) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Story premise") }, maxLines = 3)
            }
            script?.let { Text(it.premise) }
            OutlinedButton(onClick = { showScripts = true }) { Text("Browse story rights") }
            val premise = originalPremise.trim().takeIf { originalSelected && it.isNotEmpty() }
            val estimateDay = save.gameDay + ProductionEventSchedule.baseDuration + creativeControl.preproductionDaysAdjustment
            Text("Genre • Audience forecast for ${empireCalendarDate(estimateDay)}")
            val genreSignals = MarketIntelligence.genreSignals(save.gameDay, estimateDay, c.rivals)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                genreSignals.forEach { signal ->
                    FilterChip(
                        selected = genre == signal.genre,
                        onClick = {
                            genre = signal.genre
                            if (selectedScript?.genre != genre) selectedScript = null
                        },
                        label = { Text("${signal.genre.name} · ${signal.demandAtPremiere}%") }
                    )
                }
            }
            val signal = genreSignals.first { it.genre == genre }
            Text("Today ${signal.demandToday}% of normal • Rival studios focused: ${signal.rivalsFocused}")
            val primaryGenre = StoryGenre.valueOf(genre.name)
            val blend = genrePlan(primaryGenre, secondaryGenres, c.completed, scale)
            val extras = blend?.genres.orEmpty().drop(1)
            EmpireGameplayAction("Extra genres · " + if (extras.isEmpty()) "None" else extras.joinToString { it.name },
                "Add up to two unlocked genres. A sports comedy can reach sports fans and may need stunt workers.") {
                genrePopup = true
            }
            if (genrePopup) AlertDialog(onDismissRequest = { genrePopup = false }, title = { Text("Mix in other genres") },
                text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text("Release your first film to unlock Sports and College. Other types unlock as you make more films.")
                    StoryGenre.entries.filter { it != primaryGenre }.forEach { option ->
                        val unlocked = c.completed >= option.unlockAfter()
                        val selected = option in extras
                        FilterChip(selected = selected, enabled = unlocked && (selected || extras.size < 2),
                            onClick = { secondaryGenres = if (selected) extras - option else extras + option },
                            label = {
                                val label = option.name.lowercase().replace('_', '-').replaceFirstChar { it.titlecase() }
                                Text(if (unlocked) label else "$label · ${option.unlockAfter()} films")
                            })
                    }
                } }, confirmButton = { TextButton(onClick = { genrePopup = false }) { Text("Done") } })
            if (blend != null && extras.isNotEmpty()) {
                val forecast = ((blend.audienceAdjustment(estimateDay) - 1.0) * 100).toInt()
                Text("Audience forecast change: $forecast%")
                val extraNeeds = extras.flatMap { it.needs }.toSet() - primaryGenre.needs
                if (extraNeeds.isNotEmpty()) Text("Extra crew or gear: ${extraNeeds.sorted().joinToString()}")
            }
            if (c.completed >= 3) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    ProductionScale.values().forEach { s -> FilterChip(scale == s,{ scale = s },{ Text(s.name) }) }
                }
            }
            Text("Lead actor")
            var searchCast by remember { mutableStateOf(false) }
            var searchedRole by remember { mutableStateOf<LeadRole?>(null) }
            EmpireCastingCards(castRoster.filter { it.role == LeadRole.ACTOR }, cast, Talent::profile, ::selectLead,
                Modifier.testTag("lead-cast-roster"), save.slots::bookedProduction) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = cast.profile() }) { Text(cast.displayName) }
                OutlinedButton(onClick = { searchedRole = LeadRole.ACTOR; searchCast = true }) { Text("Find lead talent") }
            }
            Text("Lead actress")
            EmpireCastingCards(castRoster.filter { it.role == LeadRole.ACTRESS }, leadActress, Talent::profile, ::selectLead,
                Modifier.testTag("lead-actress-roster"), save.slots::bookedProduction) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = leadActress.profile() }) { Text(leadActress.displayName) }
                OutlinedButton(onClick = { searchedRole = LeadRole.ACTRESS; searchCast = true }) { Text("Find lead actress") }
            }
            if (searchCast) {
                EmpireRosterPicker(
                    title = searchedRole?.label ?: "Lead talent",
                    entries = Talent.entries.filter { save.talentRoster.canBrowse(it) &&
                        (searchedRole == null || it.role == searchedRole) }.map { talent ->
                        RosterPickerEntry(talent, talent.profile(), talent.requiredFilms, save.slots.bookedProduction(talent)?.production?.plan?.title)
                    },
                    selected = if (searchedRole == LeadRole.ACTRESS) leadActress else cast,
                    completedFilms = c.completed,
                    onSelect = { selectLead(it); searchCast = false },
                    onDismiss = { searchCast = false },
                    scoutingLeads = Talent.entries.count { !save.talentRoster.canBrowse(it) },
                    onProfile = { selectedCelebrity = it; searchCast = false }
                )
            }
            script?.let {
                Text("Lead role: ${it.lead}")
                Text("${cast.displayName} • ${it.suitability(cast).label}")
                Text("${leadActress.displayName} • ${it.suitability(leadActress).label}")
            }
            val activeSupporting = supportingSelection.filterKeys { supportingCharacter(it, genre, script) != null }
            var chemistryTest by remember(cast, leadActress, genre, script) { mutableStateOf(false) }
            val testCost = if (chemistryTest) CHEMISTRY_TEST_COST else 0
            val rivalBid = StudioEvents.rivalBid(c.rivals, cast, save.gameDay, c.seed)
            var negotiation by remember { mutableStateOf(0f) }
            Text("Remuneration negotiation · ${(negotiation * 100).toInt()}% of eligible discount")
            Slider(value = negotiation, onValueChange = { negotiation = it }, valueRange = 0f..1f, steps = 3)
            fun refusesTalent(talent: Talent): Boolean {
                if (save.contracts.any { it.talent == talent.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay }) return false
                return save.relationships.score(talent.name) < 20 && negotiation > 0f
            }
            fun relationshipQuote(talent: Talent, marketFee: Int): Int {
                val contracted = save.contracts.any { it.talent == talent.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay }
                if (contracted) return marketFee
                val score = save.relationships.score(talent.name).toDouble().coerceIn(0.0, 100.0)
                val quote = com.khemanthkota.tollywoodtycoon.ProducerEconomics.talentFee(marketFee.toDouble(), score, negotiation.toDouble())
                return kotlin.math.round(quote).toInt().coerceIn(0, talent.fee * 2)
            }
            val leadFee = relationshipQuote(cast, save.talentRoster.newcomers[cast]?.feeLakh ?: maxOf(cast.fee, rivalBid))
            val actressBid = StudioEvents.rivalBid(c.rivals, leadActress, save.gameDay, c.seed)
            val actressFee = relationshipQuote(leadActress, save.talentRoster.newcomers[leadActress]?.feeLakh ?: maxOf(leadActress.fee, actressBid))
            val baseDirectorFee = creativeControl.directorFee(director)
            val directorScore = save.relationships.score("director:" + director.name).toDouble().coerceIn(0.0, 100.0)
            val directorFee = kotlin.math.round(com.khemanthkota.tollywoodtycoon.ProducerEconomics.talentFee(baseDirectorFee.toDouble(), directorScore, negotiation.toDouble())).toInt()
            val newcomerPromotion = listOf(cast, leadActress).sumOf { talent ->
                save.talentRoster.newcomers[talent]?.let { ((50 - it.popularity).coerceAtLeast(0) + 1) / 2 } ?: 0
            }
            if (newcomerPromotion > 0) Text("Newcomer promotion reserve: ₹${newcomerPromotion}L (included in movie budget)")
            if (script != null || premise != null) {
                val supportingFeePool = (budget.toIntOrNull() ?: 0) - leadFee - actressFee - directorFee - testCost - newcomerPromotion - 60
                EmpireSupportingCastPicker(
                    activeSupporting, setOf(cast, leadActress), genre, script, save.talentRoster, save.slots, c, save.gameDay,
                    director, supportingFeePool
                ) { supportingSelection = it }
                FilterChip(selected = chemistryTest, onClick = { chemistryTest = !chemistryTest },
                    label = { Text("Test lead chemistry · ₹${CHEMISTRY_TEST_COST}L") })
                if (chemistryTest) {
                    val chemistry = castChemistry(cast, leadActress, genre, script)
                    Text("${chemistry.label} · Rehearsal adds 1 quality point")
                }
            }
            Text("Director")
            var searchDirectors by remember { mutableStateOf(false) }
            EmpireCastingCards(directorRoster, director, Director::profile, { director = it },
                booking = save.slots::bookedProduction) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = director.profile() }) { Text(director.displayName) }
                OutlinedButton(onClick = { searchDirectors = true }) { Text("Find a director") }
            }
            if (searchDirectors) {
                EmpireRosterPicker(
                    title = "Directors",
                    entries = Director.entries.map { person ->
                        RosterPickerEntry(person, person.profile(), person.requiredFilms, save.slots.bookedProduction(person)?.production?.plan?.title)
                    },
                    selected = director,
                    completedFilms = c.completed,
                    onSelect = { director = it; searchDirectors = false },
                    onDismiss = { searchDirectors = false },
                    onProfile = { selectedCelebrity = it; searchDirectors = false }
                )
            }
            DirectorCreativeControlPicker(creativeControl, director, genre) { creativeControl = it }
            val supportingCast = activeSupporting.map { (role, talent) ->
                val bid = StudioEvents.rivalBid(c.rivals, talent, save.gameDay, c.seed)
                SupportingCastMember(role, talent, role.feeFor(relationshipQuote(talent, maxOf(talent.fee, bid))))
            }
            val remuneration = leadFee + actressFee + supportingCast.sumOf { it.feeLakh } + directorFee
            val minimum = remuneration + testCost + newcomerPromotion + 60
            val payrollReserve = monthlyPayroll
            val contingency = Response.values().minOf { it.cost }
            EmpireBudgetPlanner(budget, { budget = it }, minimum, remuneration,
                leadFee - cast.fee + actressFee - leadActress.fee, testCost,
                payrollReserve, loanReserve + otherMovieReserve, contingency, script, firstFilm = c.completed == 0)
            val castConflicts = (listOf(cast, leadActress) + activeSupporting.values).mapNotNull { actor ->
                save.slots.bookedProduction(actor)?.let { actor to it }
            }
            val directorConflict = save.slots.bookedProduction(director)
            castConflicts.forEach { (actor, booking) -> Text("${actor.displayName} is assigned to ${booking.production.plan.title}.") }
            directorConflict?.let { Text("${director.displayName} is assigned to ${it.production.plan.title}.") }
            val baseBudget = budget.toIntOrNull() ?: 0
            val hybrid = genrePlan(StoryGenre.valueOf(genre.name), secondaryGenres, c.completed, scale)
            fun newcomerAppeal(talent: Talent): Int {
                val career = save.talentRoster.newcomers[talent] ?: return 0
                val fit = talent.specialty == genre || talent.secondarySpecialty == genre
                val discoveryBonus = if (fit && genre == Genre.ROMANCE) 12 else if (fit) 6 else 0
                return career.popularity + discoveryBonus - talent.appeal
            }
            val newcomerAppealDelta = newcomerAppeal(cast) + newcomerAppeal(leadActress) / 4
            val newcomerSkillDelta = ((save.talentRoster.newcomers[cast]?.let { it.acting - cast.skill } ?: 0) * .65 +
                (save.talentRoster.newcomers[leadActress]?.let { it.acting - leadActress.skill } ?: 0) * .35).toInt()
            val draft = FilmPlan(title.trim(), genre, cast, director, baseBudget.coerceAtLeast(0), hybrid, creativeControl,
                supportingCast, chemistryTest, leadPremiumLakh = leadFee - cast.fee, otherLead = leadActress,
                otherLeadPremiumLakh = actressFee - leadActress.fee, directorAdjustmentLakh = directorFee - baseDirectorFee, newcomerPromotionLakh = newcomerPromotion, newcomerAppealDelta = newcomerAppealDelta.coerceIn(-100, 100), newcomerSkillDelta = newcomerSkillDelta)
            val sourcingBudget = productionFundsAvailable(productionCash, baseBudget, payrollReserve, contingency = contingency)
            val draftMarket = save.resourceMarket(Production(draft, false, c.seed, script = script))
            var sourcing by remember(draft, draftMarket) { mutableStateOf(CraftSourcingPlan(emptyMap())) }
            var showDraftSourcing by remember { mutableStateOf(false) }
            if (save.requiresOwnedCrew) {
                EmpireGameplayAction("Plan film crew · ${sourcing.assignments.size}/${FilmCraft.entries.size}",
                    "Book the people and services your movie needs. You can use your own staff or pay another studio to help.",
                    enabled = sourcingBudget >= 0 && (script != null || premise != null),
                    onClick = {
                        clockSpeed = 0
                        sourcing = CraftStage.entries.fold(sourcing) { plan, stage ->
                            plan.reserveInHouse(stage, sourcingBudget, draftMarket)
                        }
                        showDraftSourcing = true
                    })
                Text("Film estimate ₹${baseBudget.toLong() + sourcing.cost}L · crew quotes ₹${sourcing.cost}L")
                if (!sourcing.completeWithin(sourcingBudget)) Text("Book all crew roles before you start the movie.")
                if (sourcingBudget < 0) Text("There isn't enough cash for this budget and upcoming bills.")
                if (showDraftSourcing) {
                    EmpireCraftSourcing(CraftStage.PRE_PRODUCTION, sourcing, sourcingBudget, baseBudget, draftMarket,
                        onAssign = { roles, source ->
                            sourcing.assign(CraftStage.PRE_PRODUCTION, roles, source, sourcingBudget, draftMarket)?.let { sourcing = it }
                        },
                        onAutoPlan = { sourcing = sourcing.autoPlan(CraftStage.PRE_PRODUCTION, sourcingBudget, baseBudget, draftMarket) },
                        onDismiss = { showDraftSourcing = false })
                }
            }
            val greenlightBlock = when {
                title.isBlank() -> "Give your movie a name."
                script == null && premise == null -> "Pick a story or write one sentence about your movie."
                cast !in castRoster || leadActress !in castRoster || activeSupporting.values.any { it !in castRoster } ->
                    "Choose actors who can work with your studio."
                director !in directorRoster -> "Choose a director who can work with your studio."
                (listOf(cast, leadActress) + activeSupporting.values).any { refusesTalent(it) } || (directorScore < 20 && negotiation > 0f) ->
                    "A poor relationship prevents negotiation. Offer the standard fee or improve trust."
                castConflicts.isNotEmpty() || directorConflict != null ->
                    "Choose people who aren’t booked on another movie."
                baseBudget < minimum -> "Set your movie budget to at least ₹${minimum}L, or pick a less expensive cast."
                sourcingBudget < 0 -> "Lower the movie budget or free up cash to cover upcoming bills."
                save.requiresOwnedCrew && !sourcing.completeWithin(sourcingBudget) ->
                    "Open Plan film crew and fill every required job. Try Auto-plan, then check the prices."
                else -> null
            }
            if (greenlightBlock != null) {
                EmpirePanel(accent = EmpireMint) {
                    Text("Before you start", style = MaterialTheme.typography.titleSmall)
                    Text(greenlightBlock)
                }
            }
            EmpireGameplayAction("Greenlight movie",
                "Say yes to making the movie. This sets aside your budget and books the cast and crew.",
                emphasized = true, enabled = greenlightBlock == null,
                onClick = {
                    val updated = save.greenlight(draft, script, premise, estimateDay, sourcing)
                    if (updated == null) {
                        error = "Review story rights, bookings, and available funds before greenlight."
                    } else if (store.write(updated)) {
                        audio.event("clapper")
                        save = updated
                        pending = updated.pending
                        selectedScript = null
                        originalSelected = false
                        originalPremise = ""
                        supportingSelection = emptyMap()
                        secondaryGenres = emptyList()
                    } else error = "Save failed."
                })
        }
        }
            if (showScripts) AlertDialog(
                onDismissRequest = { showScripts = false },
                title = { Text("Story rights") },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoryScript.entries.forEach { script ->
                        Text("${script.title} • ${script.genre.name}", style = MaterialTheme.typography.titleSmall)
                        Text(script.premise)
                        Text("Lead role: ${script.lead}")
                        if (script in save.storyLibrary.owned) {
                            Text("Rights owned")
                            if (pending == null) TextButton(onClick = { chooseScript(script) }) { Text("Use ${script.title}") }
                        }
                        else OutlinedButton(enabled = studioSpendingCash >= script.fee, onClick = {
                            save.acquireStory(script, studioSpendingCash)?.let { updated ->
                                if (store.write(updated, reason = "Story rights · ${script.title}")) { save = updated; error = "" } else error = "Save failed."
                            }
                        }) { Text("Buy rights • ₹${script.fee}L") }
                        HorizontalDivider()
                    }
                    if (error.isNotEmpty()) Text(error)
                } },
                confirmButton = { TextButton(onClick = { showScripts = false }) { Text("Close") } },
            )
        if (tab == "Market") {
            OutlinedButton(onClick = { showScripts = true }) { Text("Story rights") }
            Text("Talent scouting", style = MaterialTheme.typography.titleLarge)
            val roster = save.talentRoster
            val prospect = roster.prospect(c.seed, save.gameDay, c.completed)
            val scoutingCash = studioSpendingCash
            if (prospect == null) {
                val nextUnlock = roster.nextScoutingUnlock(c.completed)
                Text(if (nextUnlock == null) "All scouting prospects are available for casting."
                    else "More scouting prospects open after $nextUnlock released films.")
            }
            else if (save.gameDay < roster.nextScoutingDay) Text("Next scouting session opens ${empireCalendarDate(roster.nextScoutingDay)}.")
            else {
                Text("${prospect.displayName} • Skill ${prospect.skill} • Audience appeal ${prospect.appeal}")
                Text("Casting fee ₹${prospect.fee}L. Scouting adds this person to your casting roster.")
                Button(enabled = scoutingCash >= TalentRoster.SCOUT_COST, onClick = {
                    val updatedRoster = save.talentRoster.discover(prospect, save.career.seed, save.gameDay, scoutingCash, save.career.completed)
                    if (updatedRoster != null) {
                        val updated = save.copy(
                            career = save.career.copy(cash = save.career.cash - TalentRoster.SCOUT_COST),
                            accounts = save.accounts.record(-TalentRoster.SCOUT_COST.toLong()),
                            talentRoster = updatedRoster,
                        )
                        if (store.write(updated)) { save = updated; error = "" } else error = "Save failed."
                    }
                }) { Text("Scout ${prospect.displayName} • ₹${TalentRoster.SCOUT_COST}L") }
            }
        }
        if (tab == "Market") {
            EmpireSection("Audience demand", "100% means normal demand. A 110% forecast indicates increased interest. Screen supply, competing films and word of mouth still affect receipts.")
            Text("Audience trends • ${empireCalendarDate(save.gameDay)}", style = MaterialTheme.typography.titleLarge)
            val estimateDay = save.gameDay + ProductionEventSchedule.baseDuration
            MarketIntelligence.genreSignals(save.gameDay, estimateDay, c.rivals)
                .sortedByDescending { it.demandToday }
                .forEach { signal ->
                    Text("${signal.genre.name}: ${signal.demandToday}% of normal demand")
                }

            Text("Rival studios", style = MaterialTheme.typography.titleLarge)
            val market = EmpireMarket.round(c.seed, c.rivals)
            c.rivals.sortedByDescending { it.cash }.forEach { s ->
                Text("${s.name} • ₹${s.cash} lakh • ${s.preferredGenre.name}")
                Text("Target release · ${empireCalendarDate(StudioEvents.targetDay(s,save.gameDay))}")
            }
            market.rivals.forEach { release -> Text("Upcoming rival release: ${release.studio} • ${release.genre.name}") }
        }
        if (tab == "Assets" && (pending != null || save.slots.movies.isNotEmpty())) { Text("Finish or cancel all productions before changing assets.") }
        if (tab == "Assets" && pending == null && save.slots.movies.isEmpty()) {
        Text("Theater business", style = MaterialTheme.typography.titleLarge)
        EmpireSection("Theater occupancy", "Occupancy estimates the share of seats filled. At 60%, a 100-seat screening sells about 60 tickets. The studio only receives its contracted share.")
        if (save.theaters.isNotEmpty()) {
            val open = save.theaters.count { it.operating(save.gameDay) }
            val available = StudioExhibition.availableScreens(save.gameDay, save.theaters, save.history, false)
            Text("$available of $open open studio screens available for a premiere")
        }
        save.theaters.forEach { t ->
            Text("${t.id} • ${t.acquisition.name} • ${if(t.operating(save.gameDay)) "Open" else "Opens ${empireCalendarDate(t.openingDay)}"}")
            OutlinedButton(onClick={
                val updated=save.copy(theaters=save.theaters.filterNot { it.id==t.id },career=c.copy(cash=Math.addExact(c.cash,StudioEvents.resale(t))))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("Sell / exit • ₹${StudioEvents.resale(t)}L") }
        }
        TheaterAcquisition.values().forEach { mode ->
            OutlinedButton(enabled=studioSpendingCash >= mode.upfront,onClick={
                val theater=StudioTheater("Cinema ${java.util.UUID.randomUUID().toString().take(8)}",mode,save.gameDay+mode.buildDays)
                val updated=save.copy(theaters=save.theaters+theater,career=c.copy(cash=c.cash-mode.upfront))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("${mode.name} theater • ₹${mode.upfront}L") }
        }
        Text("Celebrity relationships", style = MaterialTheme.typography.titleLarge)
        EmpireRosterPages(castRoster) { talent ->
            TextButton(onClick = { selectedCelebrity = talent.profile() }) { Text(talent.displayName) }
            OutlinedButton(enabled=studioSpendingCash>=5,onClick={
                val updated=save.copy(relationships=save.relationships.gift(talent.name,5),career=c.copy(cash=c.cash-5))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("Gift ${talent.displayName} • ₹5L • Relationship ${com.khemanthkota.tollywoodtycoon.ProducerEconomics.grade(save.relationships.score(talent.name).toDouble().coerceIn(0.0,100.0)).label}") }
        }
        Text("Director relationships", style = MaterialTheme.typography.titleLarge)
        Director.entries.filter { it.requiredFilms <= c.completed }.forEach { director ->
            val key = "director:" + director.name
            val grade = com.khemanthkota.tollywoodtycoon.ProducerEconomics.grade(save.relationships.score(key).toDouble().coerceIn(0.0,100.0))
            OutlinedButton(enabled = studioSpendingCash >= 5, onClick = {
                val updated = save.copy(relationships = save.relationships.gift(key,5), career = c.copy(cash = c.cash - 5))
                if (store.write(updated)) save = updated else error = "Save failed."
            }) { Text("${director.name} • ${grade.label} • Gift ₹5L") }
        }
        Text("Asset marketplace", style = MaterialTheme.typography.titleLarge)
        val year = empireCalendarYear(save.gameDay)
        val discovered = setOf("digital4k","largeformat","ledstage") + save.research +
            EmpireTechnologyRoadmap.variants.filter { it.generation.year == 2026 }.map { it.technology.id }
        val industry = IndustryTechnology(year, discovered)
        Text("Industry year: $year")
        var category by remember { mutableStateOf("camera") }
        var page by remember(category) { mutableStateOf(0) }
        Text("Browse asset categories")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EmpireTechnologyRoadmap.families.forEach { f -> FilterChip(category == f.id, { category = f.id }, { Text(f.id) }) }
        }
        val achievements = buildSet {
            if (c.completed >= 8 && save.history.count { it.quality >= 75 } >= 3) add("cinematography")
            if (c.completed >= 10 && save.history.count { it.quality >= 80 } >= 3) add("technical")
        }
        val eligibility = AssetEligibility(c.completed, achievements)
        val inventory = EmpireAssetCatalog.initialAssets(industry).filter { a -> save.owned.none { it.id == a.id } } + save.owned
        val economy = AssetEconomy(inventory, c.rivals.associate { it.name to it.cash } + ("player" to c.cash)).releaseBookings(save.gameDay)
        fun transact(rental: Boolean = false, action: () -> AssetEconomy) {
            try {
                val result = action()
                val playerCash = result.balances.getValue("player")
                val accounts = if (rental) save.accounts.record(playerCash.toLong() - c.cash) else save.accounts
                val updated = save.copy(accounts = accounts, career = c.copy(cash = playerCash, rivals = c.rivals.map { it.copy(cash = result.balances[it.name] ?: it.cash) }),
                    owned = result.assets.filter { it.owner != null })
                if (store.write(updated, reason = if (rental) "Facility rental" else "Facility transaction")) { save = updated; error = ""; audio.event("purchase") } else error = "Save failed."
            } catch (e: Exception) { error = e.message ?: "Asset transaction failed." }
        }
        Text("Research and development")
        val candidates = EmpireTechnologyRoadmap.variants.filter { v ->
            v.category == category && v.technology.id !in discovered &&
                v.technology.earliestYear <= year && discovered.containsAll(v.technology.prerequisites)
        }
        if (candidates.isEmpty()) Text("No research available in this category yet.")
        candidates.take(5).forEach { v ->
            val cost = v.generation.crewTraining * 20
            val qualified = c.completed >= v.technology.requiredFilms &&
                achievements.containsAll(v.technology.requiredAchievements)
            Text(v.technology.name + " • Research ₹$cost lakh")
            Button(enabled = pending == null && save.slots.movies.isEmpty() && qualified && c.cash >= cost, onClick = {
                val result = EmpireTechnologyRoadmap.discover(industry,v.technology.id,v.generation.crewTraining*100)
                val updated = save.copy(career = c.copy(cash = c.cash-cost), research = save.research + (result.discovered-discovered))
                if (store.write(updated)) { save = updated; error = "" } else error = "Save failed."
            }) { Text("Develop technology") }
        }
        var auctionAsset by remember { mutableStateOf<StudioAsset?>(null) }
        var bidText by remember { mutableStateOf("") }
        auctionAsset?.let { asset ->
            val technology = EmpireAssetCatalog.allTechnologies.first { it.id == asset.technologyId }
            // Prototype rival experience follows industry rounds until individual careers are implemented.
            val bidders = listOf(AssetBidder("player",eligibility,0,emptySet())) +
                c.rivals.map { rival -> AssetBidder(rival.name,AssetEligibility(c.completed,achievements),100,
                    when(rival.preferredGenre) {
                        Genre.ACTION -> setOf("stunt","camera")
                        Genre.DRAMA -> setOf("sets","lighting")
                        Genre.COMEDY -> setOf("sound","studio")
                        Genre.THRILLER -> setOf("camera","post")
                        Genre.ROMANCE -> setOf("music","costume")
                    }) }
            val amount = bidText.toIntOrNull() ?: 0
            AlertDialog(onDismissRequest = { auctionAsset = null },
                title = { Text("Sealed auction • ${technology.name}") },
                text = { Column {
                    Text("Reserve ₹${technology.price} lakh • Rival bids are hidden")
                    OutlinedTextField(bidText,{ bidText = it.filter(Char::isDigit).take(8) },label = { Text("Your bid (lakh)") })
                } },
                confirmButton = { Button(enabled = amount in technology.price..c.cash && pending == null,
                    onClick = {
                        val bids = bidders.drop(1).mapNotNull { EmpireAssetCompetition.rivalBid(economy,asset,it,industry) } + AssetBid("player",amount)
                        val result = EmpireAssetCompetition.settle(economy,asset.id,bidders,bids,industry,technology.price)
                        transact { result.economy }
                        error = result.winner?.let { "Auction winner: ${it.studio} • ₹${it.amount} lakh" } ?: "No qualifying bids"
                        auctionAsset = null
                    }) { Text("Submit bid") } },
                dismissButton = { TextButton(onClick = { auctionAsset = null }) { Text("Cancel") } })
        }
        val listings = EmpireAssetCatalog.listings(category, industry)
        if (listings.isEmpty()) Text("No assets listed in this category yet.")
        if (listings.size > 10) Row {
            TextButton(enabled = page > 0, onClick = { page-- }) { Text("Previous") }
            TextButton(enabled = (page+1)*10 < listings.size, onClick = { page++ }) { Text("Next") }
        }
        listings.drop(page*10).take(10).forEach { t ->
            val available = inventory.filter { it.technologyId == t.id && it.owner == null }
            val eligible = AssetEconomy.eligible(t,eligibility,industry)
            Card { Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text(t.name)
                Text("₹${t.price} lakh • ${available.size} available")
                if (!eligible) {
                    val remaining = (t.requiredFilms - c.completed).coerceAtLeast(0)
                    if (remaining > 0) Text("Release $remaining more ${if (remaining == 1) "film" else "films"} to unlock.")
                    (t.requiredAchievements - achievements).forEach {
                        Text(when (it) {
                            "cinematography" -> "Cinematography: make three films rated 75 or higher."
                            "technical" -> "Technical: make three films rated 80 or higher."
                            else -> "Requires the $it achievement."
                        })
                    }
                }
                Button(enabled = pending == null && save.slots.movies.isEmpty() && eligible && c.cash >= t.price && available.isNotEmpty(),
                    onClick = { transact { economy.buy(available.first().id,"player",t.price,eligibility,industry) } }) { Text("Purchase") }
                Button(enabled = pending == null && save.slots.movies.isEmpty() && eligible && c.cash >= t.price && available.isNotEmpty(), onClick = { auctionAsset = available.first(); bidText = t.price.toString() }) { Text("Enter auction") }
            } }
        }
        Text("Owned assets: ${save.owned.count { it.owner == "player" }}")
        economy.assets.filter { it.owner == "player" }.forEach { a ->
            Text(EmpireAssetCatalog.allTechnologies.first { it.id == a.technologyId }.name + " • ₹${a.value} lakh • Debt ₹${a.debt} lakh")
            DeadlineAnchor(deadlineJump?.takeIf { it.key == "booking:${a.id}" }) { deadlineJump = null }
            if (a.renter != null) { Text("Booked by ${a.renter} until ${empireCalendarDate(a.bookedUntil)}") }
            else if (a.debt == 0) {
                val renter = c.rivals.filter { it.cash >= a.value/10+100 }.maxByOrNull { it.cash }
                if (renter != null) Button(enabled = pending == null && save.slots.movies.isEmpty(), onClick = {
                    transact(rental = true) { economy.rent(a.id,renter.name,save.gameDay,30,(a.value/10).coerceAtLeast(1)) }
                }) { Text("Rent to ${renter.name} • ₹${(a.value/10).coerceAtLeast(1)} lakh") }
                Button(enabled = pending == null && save.slots.movies.isEmpty() && a.value >= 2, onClick = {
                    transact { economy.mortgage(a.id,"player",a.value/2) }
                }) { Text("Borrow ₹${a.value/2} lakh") }
                Button(enabled = pending == null && save.slots.movies.isEmpty(), onClick = {
                    // Dealer buyback at a discount; returned stock is available for repurchase.
                    transact { economy.copy(assets = economy.assets.map { if (it.id == a.id) it.copy(owner = null) else it },
                        balances = economy.balances + ("player" to (c.cash + a.value*70/100))) }
                }) { Text("Sell to dealer ₹${a.value*70/100} lakh") }
            } else {
                Button(enabled = pending == null && save.slots.movies.isEmpty() && c.cash >= a.debt, onClick = {
                    transact { economy.repay(a.id,"player",a.debt) }
                }) { Text("Repay principal ₹${a.debt} lakh") }
            }
        }
        }
        if (tab == "Career") {
            EmpireMovieLibrary(
                history = save.history,
                pendingPayments = save.streamingPayments,
                gameDay = save.gameDay,
                deadline = deadlineJump?.takeIf { it.destination == DeadlineDestination.LIBRARY },
                onDeadlineReached = { deadlineJump = null },
                availableCash = studioSpendingCash,
                onDistribution = { index, action ->
                    save.manageDistribution(index, action, studioSpendingCash)?.let { updated ->
                        val reason = if (action == DistributionAction.PROMOTE) "Theatrical promotion" else "Screen allocation"
                        if (store.write(updated, reason = reason)) save = updated else error = "Save failed."
                    }
                },
            ) { index, film ->
                val openRound = PostReleaseStreaming.openRound(film, save.gameDay)
                if (openRound != null) {
                    val market = PostReleaseStreaming.offers(film, film.actualReleaseDay, save.gameDay, false, save.relationships, streamingCredibility(save.history))
                    val round = openRound
                    val offers = if(market.isEmpty()) emptyList() else if(film.ottRound==round && film.ottNegotiationJson.isNotEmpty()) decodeNegotiations(JSONArray(film.ottNegotiationJson)) else market.map { RightsNegotiation(it) }
                    fun canUseOffer(): Boolean = save.history.getOrNull(index) == film &&
                        PostReleaseStreaming.openRound(film, save.gameDay) == round
                    fun reviseOffer(updatedOffer: RightsNegotiation) {
                        if (!canUseOffer()) return
                        val revised = film.copy(ottRound=round,ottNegotiationJson=encodeNegotiations(offers.map { if(it.offer.buyer==updatedOffer.offer.buyer) updatedOffer else it }).toString())
                        val updated = save.copy(history=save.history.mapIndexed { i,f -> if(i==index) revised else f })
                        if(store.write(updated)) save=updated else error="Save failed."
                    }
                    val openOffers = offers.filter { it.status == DealStatus.OPEN }
                    if (openOffers.isEmpty()) Text("No open offers in the current negotiation round.")
                    openOffers.forEach { negotiation ->
                        val offer = negotiation.offer
                        OutlinedButton(onClick={ reviseOffer(PostReleaseStreaming.counter(negotiation,film,streamingCredibility(save.history),offers.count { it.status==DealStatus.OPEN }-1,save.gameDay-film.actualReleaseDay)) }) { Text("Counter +20%: ${offer.buyer}") }
                        OutlinedButton(onClick={ reviseOffer(negotiation.copy(status=DealStatus.WALKED_AWAY)) }) { Text("Reject: ${offer.buyer}") }
                        OutlinedButton(onClick = {
                            if (canUseOffer()) save.acceptPostReleaseOtt(index, film, offer)?.let { updated ->
                                if (store.write(updated, reason = "OTT rights · ${film.title}")) save = updated else error = "Save failed."
                            }
                        }) { Text("Sell OTT: ${offer.buyer} • ₹${offer.guaranteedLakh}L") }
                    }
                }
            }
            Text("Upcoming streaming payments", style = MaterialTheme.typography.titleMedium)
            if (save.streamingPayments.isEmpty()) Text("No outstanding streaming payments")
            save.streamingPayments.sortedBy { it.dueDay }.forEach {
                Text("${it.film} • ${it.buyer} • ₹${it.amount}L • ${empireCalendarDate(it.dueDay)}")
            }
        }
        if (tab == "Assets" || tab == "Career") {
        OutlinedButton(onClick = ::openCraftStaff) {
            Text("Craft ownership and staff · ${save.craftStaff.specialists.size}/${CraftStaffRole.entries.size}")
        }
        }
        if (showCraftStaff) {
            StudioCraftStaffDialog(save.craftStaff, save.craftSpendingCash(reserves), save.managers.sumOf { it.salary }, save.craftAssets,
                canChange = pending == null && save.slots.movies.isEmpty(),
                onInvest = { role, kind ->
                    val updated = save.investInCraft(role, kind)
                    if (updated == null || !store.write(updated, reason = "${kind.label} investment · ${role.name}")) false
                    else { save = updated; true }
                },
                onSell = { role, kind ->
                    val updated = save.sellCraftAsset(role, kind)
                    if (updated == null || !store.write(updated, reason = "${kind.label} resale · ${role.name}")) false
                    else { save = updated; true }
                },
                gameDay = save.gameDay,
                firstFilmReserve = save.firstFilmReserve,
                onLearnCrafts = { showCraftStaff = false; showCraftLessons = true },
                rentalOffer = save::craftRentalOffer,
                onRent = { role, kind ->
                    val updated = save.rentCraftAsset(role, kind)
                    if (updated == null || !store.write(updated, reason = "${kind.label} rental · ${role.name}")) false
                    else { save = updated; true }
                },
                onSave = { change ->
                    val updated = save.applyStaffChange(change)
                    if (updated == null || !store.write(updated, reason = "Craft staff transaction")) {
                        false
                    } else {
                        save = updated
                        true
                    }
                },
                onDismiss = { showCraftStaff = false }
            )
        }
        if (tab == "Career" && (pending != null || save.slots.movies.isNotEmpty())) { Text("Finish or cancel all productions before changing studio staff or supplier agreements. Financing remains available.") }
        if (tab == "Career" && pending == null && save.slots.movies.isEmpty()) {
        Text("Department managers",style=MaterialTheme.typography.titleLarge)
        if(c.completed<5) Text("Managers unlock after five films.")
        else Department.values().forEach { department ->
            val manager=save.managers.firstOrNull { it.department==department }
            if(manager==null) Button(enabled=pending==null && studioSpendingCash>=20,onClick={
                val updated=save.copy(career=c.copy(cash=c.cash-20),managers=save.managers+StudioManager(department.name,department,75,80,5))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("Hire ${department.name} • ₹20L") }
            else Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Text("${department.name} • Skill ${manager.skill} • ₹${manager.salary}L/month",modifier=Modifier.weight(1f))
                TextButton(enabled=pending==null && studioSpendingCash>=manager.salary*2,onClick={
                    val (trained,cash)=EmpireManagers.train(manager,c.cash)
                    val updated=save.copy(career=c.copy(cash=cash),managers=save.managers.map { if(it.id==manager.id) trained else it })
                    if(store.write(updated)) save=updated else error="Save failed."
                }) { Text("Train") }
                TextButton(enabled=pending==null,onClick={
                    val updated=save.copy(managers=save.managers.filterNot { it.id==manager.id })
                    if(store.write(updated)) save=updated else error="Save failed."
                }) { Text("Dismiss") }
            }
        }
        }
        if (tab == "Career") {
        val financeScore = financialCredibility(c.cash, save.loans.sumOf { it.outstanding.toLong() }, save.overdue, save.history.takeLast(10).map { it.profit })
        Text("Studio reputation", style = MaterialTheme.typography.titleLarge)
        Text("Artistic credibility: ${artisticCredibility(save.history)}/100")
        Text("Commercial credibility: ${commercialCredibility(save.history)}/100")
        Text("Studio financing",style=MaterialTheme.typography.titleLarge)
        Text("Financial credibility: $financeScore/100 • New loan APR: ${c.difficulty.loanRateBps(financeScore)/100.0}%")
        Text("Outstanding: ₹${save.loans.sumOf { it.outstanding }} lakh • Unpaid interest: ₹${save.overdue} lakh")
        save.loans.forEach { loan -> Text("₹${loan.outstanding} lakh • ${loan.annualRateBps/100.0}% APR • ${loan.monthsRemaining} months") }
        if (pending != null) Text("Production financing is available within your existing credit limit.")
        if(c.completed>=3) Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf(50,100,250).forEach { amount ->
                Button(enabled=financeScore>=40 && amount<=c.cash.toLong()*financeScore/100-save.loans.sumOf { it.outstanding.toLong() },onClick={
                    val ledger=FinanceLedger(c.cash,save.loans,save.overdue).borrow(java.util.UUID.randomUUID().toString(),amount,12,financeScore,c.difficulty)
                    val updated=save.copy(career=c.copy(cash=ledger.cash),loans=ledger.loans)
                    if(store.write(updated)) save=updated else error="Save failed."
                }) { Text("₹$amount L") }
            }
        }
        }
        if (tab == "Career" && pending == null && save.slots.movies.isEmpty()) {
        DeadlineAnchor(deadlineJump?.takeIf { it.destination == DeadlineDestination.CONTRACTS }) { deadlineJump = null }
        Text("Supplier agreements", style = MaterialTheme.typography.titleLarge)
        var showSupplierSigning by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { showSupplierSigning = !showSupplierSigning }) { Text("Sign supplier agreement") }
        if (showSupplierSigning) {
            var supplier by remember { mutableStateOf(CraftQuoteMarket.supplierNames().first()) }
            var term by remember { mutableStateOf(SupplierTerm.ONE_YEAR) }
            var minimum by remember { mutableStateOf(100) }
            Text("Supplier: $supplier")
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                CraftQuoteMarket.supplierNames().forEach { name ->
                    TextButton(onClick = { supplier = name }) { Text(name) }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                SupplierTerm.entries.forEach { option ->
                    TextButton(onClick = { term = option }) { Text("${option.days} days") }
                }
            }
            Row {
                listOf(50,100,250).forEach { amount ->
                    TextButton(onClick = { minimum = amount }) { Text("₹${amount}L") }
                }
            }
            val discount = SupplierNegotiation.discountBps(term, save.relationships.score("supplier:" + supplier).coerceIn(0,100), 1.0)
            Text("${term.days} days • ${discount/100.0}% discount • ₹${minimum}L minimum commitment")
            Button(enabled = save.supplierAgreements.none { it.supplier == supplier && !it.cancelled && it.expiryDay > save.gameDay }, onClick = {
                val agreement = SupplierAgreement(java.util.UUID.randomUUID().toString(), supplier, save.gameDay, term, discount, minimum)
                val updated = save.copy(supplierAgreements = save.supplierAgreements + agreement)
                if (store.write(updated, reason = "Supplier agreement")) { save = updated; showSupplierSigning = false } else error = "Save failed."
            }) { Text("Accept agreement") }
        }
        if (save.supplierAgreements.isEmpty()) Text("No supplier agreements yet.")
        save.supplierAgreements.forEach { agreement ->
            Text("${agreement.supplier} • ${agreement.term.days} days • ${agreement.discountBps / 100.0}% discount")
            Text("Expires: ${empireCalendarDate(agreement.expiryDay)} • Remaining commitment: ₹${agreement.remainingCommitment}L")
            Text(if (agreement.cancelled) "Cancelled" else if (agreement.active(save.gameDay)) "Active" else if (save.gameDay < agreement.startDay) "Scheduled" else "Expired")
            val canRenew = !agreement.cancelled && agreement.remainingCommitment == 0 &&
                save.gameDay >= (agreement.expiryDay - 30).coerceAtLeast(agreement.startDay) &&
                save.supplierAgreements.none { it.id != agreement.id && it.supplier == agreement.supplier && !it.cancelled && it.expiryDay > maxOf(save.gameDay, agreement.expiryDay) }
            if (canRenew) OutlinedButton(onClick = {
                val renewed = SupplierNegotiation.renewal(agreement, java.util.UUID.randomUUID().toString(),
                    save.gameDay, agreement.term, save.relationships.score("supplier:" + agreement.supplier).coerceIn(0,100),
                    1.0, agreement.minimumSpend)
                val updated = save.copy(supplierAgreements = save.supplierAgreements + renewed)
                if (store.write(updated, reason = "Supplier renewal")) save = updated else error = "Save failed."
            }) { Text("Renew for ${agreement.term.days} days") }
            if (agreement.active(save.gameDay)) {
                val penalty = agreement.cancellationFee(save.gameDay)
                OutlinedButton(enabled = studioSpendingCash >= penalty, onClick = {
                    val (cancelled, fee) = agreement.cancel(save.gameDay)
                    val updated = save.copy(career = save.career.copy(cash = save.career.cash - fee),
                        supplierAgreements = save.supplierAgreements.map { if (it.id == agreement.id) cancelled else it })
                    if (store.write(updated, reason = "Supplier cancellation")) save = updated else error = "Save failed."
                }) { Text("Cancel contract • ₹${penalty}L penalty") }
            }
        }
        Text("Talent agreements", style = MaterialTheme.typography.titleLarge)
        if (c.completed < 5) Text("Multi-film agreements unlock after five films.")
        else {
            EmpireRosterPages(castRoster) { talent ->
                val existing = save.contracts.firstOrNull { it.talent == talent.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay }
                if (existing != null) Text("${talent.displayName}: ${existing.remainingFilms} films remaining")
                else Button(enabled = pending == null && save.slots.movies.isEmpty() && c.cash >= talent.fee/2, onClick = {
                    val agreement = TalentContract("contract-${c.completed}-${talent.name}",talent.name,"player",ContractType.MULTI_FILM,3,talent.fee*80/100,talent.fee/2,expiresDay=save.gameDay+360)
                    val ledger = ContractLedger(mapOf("player" to c.cash),save.contracts).sign(agreement,save.gameDay)
                    val updated = save.copy(career=c.copy(cash=ledger.cash.getValue("player")),contracts=ledger.contracts)
                    if(store.write(updated)) save=updated else error="Save failed."
                }) { Text("Sign ${talent.displayName} • 3 films • ₹${talent.fee/2} lakh advance") }
            }
        }
        Text("Career mastery tree", style = MaterialTheme.typography.titleLarge)
        Text("Build trust in any genre. Hits require quality 60+ and at least 20% profit on cost.")
        Genre.values().forEach { g ->
            val hits = c.genreHits[g] ?: 0
            val level = EmpireMastery.level(hits)
            val next = EmpireMastery.next(hits)
            Card { Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text("${g.name} • ${level.name} • +${level.trust}% demand")
                Text(Mastery.values().filter { it.hits > 0 }.joinToString(" → ") { m -> (if (hits >= m.hits) "✓ " else "") + m.hits + " hits" })
                LinearProgressIndicator(progress = (hits / (next?.hits ?: 15).toFloat()).coerceIn(0f,1f), modifier = Modifier.fillMaxWidth())
                Text(if (next == null) "Mastery complete" else "$hits / ${next.hits} hits toward ${next.name}")
            } }
        }
        EmpireSection("Genre achievements", "Hits in a genre improve audience demand for later films in that genre. A hit needs both sufficient quality and a profit.")
        }
        }
        }
        if (tab == "Produce") save.pending?.let { movie ->
            if (stageIsReady(movie) && !(save.stage == 1 && movie.event && save.response == null)) {
                val canRelease = save.stage == 3 && save.releaseDay?.let { it <= save.gameDay } == true
                if (save.stage < 3 || canRelease) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        val action = if (canRelease) {
                            if (save.ottDeal?.directStreaming == true) "Release on OTT" else "Premiere movie"
                        } else "Complete ${stages[save.stage]}"
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                            EmpireGameplayAction(action, if (canRelease) {
                                "Settle production costs and start collecting revenue on the selected release path. Signed streaming payments follow their contract dates."
                            } else {
                                "Lock this stage's decisions and begin the next stage. Available studio crews are assigned automatically at no rental cost."
                            }, emphasized = true) {
                                if (canRelease) finish(movie, save.response) else advanceStage(movie)
                            }
                        }
                    }
                }
            }
        }
        EmpireBottomNavigation(tab) { name -> audio.cue(); tab = name }
    }
        SimulationDeadlineOverlay(
            if (incidentPending || !foreground || deadlineSettingsOpen || learningOpen) emptyList() else visibleDeadlines,
            save.gameDay, simulationSpeed, deadlineReducedMotion, ::chooseDeadlineSpeed,
            ::acknowledgeDeadline, ::reviewDeadline
        )
    }
}
}
}

private fun encodeSupplierAgreements(agreements: List<SupplierAgreement>): JSONArray = JSONArray().apply {
    agreements.forEach { a -> put(JSONObject().put("id", a.id).put("supplier", a.supplier)
        .put("startDay", a.startDay).put("term", a.term.name).put("discount", a.discountBps)
        .put("minimum", a.minimumSpend).put("committed", a.committedSpend)
        .put("cancellation", a.cancellationBps).put("cancelled", a.cancelled)) }
}
private fun decodeSupplierAgreements(array: JSONArray?): List<SupplierAgreement> =
    if (array == null) emptyList() else (0 until array.length()).map { i ->
        val a = array.getJSONObject(i)
        SupplierAgreement(a.getString("id"), a.getString("supplier"), a.getInt("startDay"),
            SupplierTerm.valueOf(a.getString("term")), a.getInt("discount"), a.getInt("minimum"),
            a.optInt("committed"), a.optInt("cancellation", 1000), a.optBoolean("cancelled"))
    }
