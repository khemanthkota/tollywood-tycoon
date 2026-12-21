package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import com.khemanthkota.tollywoodtycoon.content.PackArtworkPreview
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.launch
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.core.content.edit
import org.json.JSONObject
import org.json.JSONArray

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
            itemizedBudget = p.optBoolean("itemizedBudget"), pricing = p.optInt("priceBasis"), indexTerms = p.optBoolean("indexTerms"), ensemble = p.optJSONObject("ensemble")?.readEnsemble(), operationsQuote = p.optInt("operationsQuote").takeIf { it>0 },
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
        craftSuppliers = CraftQuotePersistence.decodeSuppliers(p.optJSONObject("craftSuppliers"))
    )

private fun encodeProduction(p: Production): JSONObject = JSONObject().put("title", p.plan.title).put("genre", p.plan.genre.name)
            .put("cast", p.plan.cast.name).put("director", p.plan.director.name).put("budget", p.plan.budget)
            .put("originalBudget", p.plan.originalBudget)
            .put("creativeControl", p.plan.creativeControl.name).put("itemizedBudget", p.plan.itemizedBudget).put("priceBasis", p.plan.pricing).put("indexTerms", p.plan.indexTerms).put("operationsQuote", p.plan.operationsQuote).put("ensemble", p.plan.ensemble?.encode())
            .put("supportingCast", EnsembleCastingPersistence.encode(p.plan.supportingCast))
            .put("leadPremiumLakh", p.plan.leadPremiumLakh).put("chemistryTest", p.plan.chemistryTest)
            .put("otherLead", p.plan.otherLead?.name).put("otherLeadPremiumLakh", p.plan.otherLeadPremiumLakh)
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
    return TalentRoster(discovered, json.optInt("nextScoutingDay").coerceAtLeast(0))
}

private fun encodeTalentRoster(roster: TalentRoster) = JSONObject()
    .put("discovered", JSONArray(roster.discovered.map { it.name }))
    .put("nextScoutingDay", roster.nextScoutingDay)

private data class PremiereResult(
    val film: FilmResult,
    val pendingOttPayment: StreamingPayment?,
)

internal data class Save(val career: Career = Career(seed = kotlin.random.Random.nextInt()), val history: List<FilmResult> = emptyList(), val pending: Production? = null, val owned: List<StudioAsset> = emptyList(), val research: Set<String> = emptySet(), val stage: Int = 0, val response: Response? = null, val crafts: Map<FilmCraft,CraftInvestment> = emptyMap(), val contracts: List<TalentContract> = emptyList(), val loans: List<StudioLoan> = emptyList(), val overdue: Int = 0, val managers: List<StudioManager> = emptyList(), val slots: ProductionSlots = ProductionSlots(), val releaseDay: Int? = null, val gameDay: Int = 0, val stageReadyDay: Int = 0, val ottDeal: RightsOffer? = null, val ottOffers: List<RightsNegotiation> = emptyList(), val streamingPayments: List<StreamingPayment> = emptyList(), val accounts: BusinessAccounts = BusinessAccounts(), val theaters: List<StudioTheater> = emptyList(), val relationships: StudioRelationships = StudioRelationships(), val talentRoster: TalentRoster = TalentRoster(), val studioIdentity: StudioIdentity = StudioIdentity(), val storyLibrary: StoryLibrary = StoryLibrary(), val craftStaff: CraftStaff = CraftStaff(), val requiresOwnedCrew: Boolean = false, val craftAssets: CraftAssets = CraftAssets(), val rivalFilmCredits: List<RivalFilmCredit> = emptyList(), val rosterSeed: Int = career.seed, val marketEconomy: Boolean = false)
internal fun newStudioSave(seed: Int, difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD): Save =
    Save(career = Career.newStudio(seed, difficulty), requiresOwnedCrew = true)

internal class CareerStore(context: Context, slot: String = "legacy") {
    private val prefs = empireCareerPreferences(context, slot)
    // Cash, the in-game date and the journal share a single committed snapshot.
    private var observedSnapshot = prefs.getString("career", null)
    private var lastSaved: Save? = null
    var journal by mutableStateOf(CashJournal())
        private set
    private var lastCash: Int? = null
    var notice by mutableStateOf("")
        private set

    fun load(): Save {
        val raw = prefs.getString("career", null)
        observedSnapshot = raw
        lastSaved = null
        if (raw == null) {
            lastCash = null
            journal = CashJournal()
            return newMarketStudio(kotlin.random.Random.nextInt()).also { lastSaved = it }
        }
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
                posterPremise = f.optString("posterPremise").takeIf(String::isNotBlank))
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
        return Save(career, history, pending, j.optJSONArray("owned")?.let { arr -> (0 until arr.length()).map { i -> val x = arr.getJSONObject(i); StudioAsset(x.getString("id"), x.getString("technology"), x.optString("owner","player"), x.getInt("value"), x.optInt("debt",0), x.optString("renter","").takeIf { it.isNotEmpty() }, x.optInt("bookedUntil",0), x.optBoolean("auction",false), x.optBoolean("autoRental",true)) } } ?: emptyList(), j.optJSONArray("research")?.let { arr -> (0 until arr.length()).map { arr.getString(it) }.toSet() } ?: emptySet(), j.optInt("stage",0), j.optString("response","").takeIf { it.isNotEmpty() }?.let { Response.valueOf(it) }, FilmCraft.values().mapNotNull { craft -> j.optJSONObject("crafts")?.optString(craft.name)?.takeIf { it.isNotEmpty() }?.let { craft to CraftInvestment.valueOf(it) } }.toMap(), j.optJSONArray("contracts")?.let { arr -> (0 until arr.length()).map { i -> val t = arr.getJSONObject(i); TalentContract(t.getString("id"),t.getString("talent"),"player",ContractType.valueOf(t.getString("type")),t.getInt("remaining"),t.getInt("fee"),t.getInt("advance"),t.getInt("share"),t.getInt("expires")) } } ?: emptyList(), j.optJSONArray("loans")?.let { arr -> (0 until arr.length()).map { i -> val l=arr.getJSONObject(i); StudioLoan(l.getString("id"),l.getInt("principal"),l.getInt("outstanding"),l.getInt("rate"),l.getInt("months")) } } ?: emptyList(), j.optInt("overdue",0), j.optJSONArray("managers")?.let { arr -> (0 until arr.length()).map { i -> val m=arr.getJSONObject(i); StudioManager(m.getString("id"),Department.valueOf(m.getString("department")),m.getInt("skill"),m.getInt("reliability"),m.getInt("salary"),m.optInt("experience")) } } ?: emptyList(), decodeSlots(j), j.optInt("releaseDay",-1).takeIf { it >= 0 }, j.optInt("gameDay", j.getInt("completed")*30), j.optInt("stageReadyDay",0), decodeOtt(j.optJSONObject("ottDeal")), decodeNegotiations(j.optJSONArray("ottOffers")), j.optJSONArray("streamingPayments")?.let { arr -> (0 until arr.length()).map { i -> val t=arr.getJSONObject(i); StreamingPayment(t.getString("film"),t.getString("buyer"),t.getInt("day"),t.getInt("amount")) } } ?: emptyList(), BusinessAccounts(j.optLong("taxableProfit"),j.optLong("businessArrears"),j.optLong("lastTax")), j.optJSONArray("theaters")?.let { a -> (0 until a.length()).map { i -> val t=a.getJSONObject(i); StudioTheater(t.getString("id"),TheaterAcquisition.valueOf(t.getString("type")),t.getInt("opening")) } } ?: emptyList(), StudioRelationships(j.optJSONObject("relationships")?.let { o -> o.keys().asSequence().associateWith { o.getInt(it) } } ?: emptyMap()), decodeTalentRoster(j.optJSONObject("talentRoster")), studioIdentity = StudioIdentityPersistence.decode(j.optJSONObject("studioIdentity")),
            storyLibrary = StoryLibraryPersistence.decode(j.optJSONArray("storyLibrary")),
            craftStaff = StudioCraftStaffPersistence.decode(j.optJSONObject("craftStaff")),
            marketEconomy = j.optBoolean("marketEconomy"), requiresOwnedCrew = j.optBoolean("requiresOwnedCrew"), craftAssets = CraftAssets.decode(j.optJSONObject("craftAssets")),
            rivalFilmCredits = RivalFilmCredit.decode(j.optJSONArray("rivalFilmCredits")),
            rosterSeed = j.optInt("rosterSeed", career.seed)).also { lastSaved = it }
    }
    fun writeFinancialTransition(
        before: Save,
        after: Save,
        known: List<Pair<String, Long>>,
        reason: String = "Studio transaction",
    ): Boolean = synchronized(prefs) {
        if (lastSaved != before || after.career.cash.toLong() - before.career.cash != known.sumOf { it.second }) {
            return@synchronized false
        }
        write(after, reason, known)
    }

    fun write(
        s: Save,
        reason: String = "Studio transaction",
        known: List<Pair<String, Long>> = emptyList(),
    ): Boolean = synchronized(prefs) {
        if (observedSnapshot != prefs.getString("career", null)) return@synchronized false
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
                .put("posterStory", f.posterStory?.name)
                .put("posterPremise", f.posterPremise))
        }
        val rivals = JSONArray()
        c.rivals.forEach { s -> rivals.put(JSONObject().put("name", s.name).put("cash", s.cash).put("genre", s.preferredGenre.name).put("ambition", s.ambition)) }
        val pending = s.pending?.let { encodeProduction(it) }
        val owned = JSONArray()
        s.owned.forEach { x -> owned.put(JSONObject().put("id",x.id).put("technology",x.technologyId).put("value",x.value).put("debt",x.debt).put("owner",x.owner).put("renter",x.renter ?: "").put("bookedUntil",x.bookedUntil).put("auction",x.auction).put("autoRental",x.autoRental)) }
        val encoded = JSONObject().put("talentRoster", encodeTalentRoster(s.talentRoster)).put("theaters",JSONArray().apply { s.theaters.forEach { t -> put(JSONObject().put("id",t.id).put("type",t.acquisition.name).put("opening",t.openingDay)) } }).put("relationships",JSONObject().apply { s.relationships.scores.forEach { (k,v) -> put(k,v) } }).put("taxableProfit",s.accounts.taxableProfit).put("businessArrears",s.accounts.arrears).put("lastTax",s.accounts.lastTax).put("streamingPayments",JSONArray().apply { s.streamingPayments.forEach { t -> put(JSONObject().put("film",t.film).put("buyer",t.buyer).put("day",t.dueDay).put("amount",t.amount)) } }).put("ottOffers",encodeNegotiations(s.ottOffers)).put("ottDeal",encodeOtt(s.ottDeal)).put("stageReadyDay",s.stageReadyDay).put("gameDay",s.gameDay).put("releaseDay",s.releaseDay ?: -1).put("movieSlots",encodeSlots(s.slots)).put("selectedMovie",s.slots.selectedId ?: "").put("managers",JSONArray().apply { s.managers.forEach { m -> put(JSONObject().put("id",m.id).put("department",m.department.name).put("skill",m.skill).put("reliability",m.reliability).put("salary",m.salary).put("experience",m.experience)) } }).put("overdue",s.overdue).put("loans",JSONArray().apply { s.loans.forEach { l -> put(JSONObject().put("id",l.id).put("principal",l.principal).put("outstanding",l.outstanding).put("rate",l.annualRateBps).put("months",l.monthsRemaining)) } }).put("contracts",JSONArray().apply { s.contracts.forEach { t -> put(JSONObject().put("id",t.id).put("talent",t.talent).put("type",t.type.name).put("remaining",t.remainingFilms).put("fee",t.fee).put("advance",t.advance).put("share",t.profitShare).put("expires",t.expiresDay)) } }).put("crafts",JSONObject().apply { s.crafts.forEach { (k,v) -> put(k.name,v.name) } }).put("stage",s.stage).put("response",s.response?.name ?: "").put("research",JSONArray(s.research.toList())).put("owned",owned).put("genreHits", JSONObject().apply { c.genreHits.forEach { (g, hits) -> put(g.name, hits) } }).put("pending", pending ?: JSONObject.NULL).put("rivals", rivals).put("version", 1).put("cash", c.cash)
            .put("completed", c.completed).put("credibility", c.credibility).put("audience", c.audience)
            .put("seed", c.seed).put("economicDifficulty", c.difficulty.name).put("history", a)
            .put("studioIdentity", StudioIdentityPersistence.encode(s.studioIdentity))
            .put("storyLibrary", StoryLibraryPersistence.encode(s.storyLibrary))
            .put("marketEconomy", s.marketEconomy).put("requiresOwnedCrew", s.requiresOwnedCrew)
            .put("craftAssets", s.craftAssets.encode())
            .put("craftStaff", StudioCraftStaffPersistence.encode(s.craftStaff))
            .put("rivalFilmCredits", JSONArray().apply { s.rivalFilmCredits.forEach { put(it.encode()) } })
            .put("rosterSeed", s.rosterSeed)
            .put("cashJournal", nextJournal.encode()).toString()
        val committed = prefs.edit().putString("career", encoded).commit()
        if (committed) {
            observedSnapshot = encoded
            lastSaved = s
            val change = s.career.cash.toLong() - startingCash
            val keyItems = known.filter { (label, amount) ->
                amount != 0L && (label.startsWith("Streaming") || label.startsWith("Salaries") || label.startsWith("Annual tax"))
            }
            if (keyItems.isNotEmpty()) {
                notice = keyItems.joinToString(" · ") { (label, amount) -> "$label ${CineCredits.lakh(kotlin.math.abs(amount))}" }
            } else if (restarting) {
                notice = ""
            } else if (kotlin.math.abs(change) >= 25 && known.none { it.first == "Theater operations" }) {
                notice = "$reason · ${if (change > 0) "+" else "−"}${CineCredits.lakh(kotlin.math.abs(change))}"
            }
            lastCash = s.career.cash
            journal = nextJournal
        }
        committed
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmpireScreen(onBack: () -> Unit, modifier: Modifier = Modifier) = EmpireCareerGame(onBack, modifier)

@Composable
internal fun EmpireCareerGame(onBack: () -> Unit, modifier: Modifier, slot: String = "legacy", showSetup: Boolean = false, onGames: () -> Unit = onBack) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store = remember(context, slot) { CareerStore(context, slot) }
    val audio = remember { EmpireAudio() }
    val audioPrefs = remember { context.getSharedPreferences("empire_audio", Context.MODE_PRIVATE) }
    var musicVolume by remember { mutableFloatStateOf(audioPrefs.getFloat("music", .25f)) }
    var effectsVolume by remember { mutableFloatStateOf(audioPrefs.getFloat("effects", .45f)) }
    var ambienceVolume by remember { mutableFloatStateOf(audioPrefs.getFloat("ambience", .18f)) }
    var audioSettings by remember { mutableStateOf(false) }
    var visualTheme by remember { mutableStateOf(EmpireVisualTheme.entries.firstOrNull {
        it.name == audioPrefs.getString("visualTheme", "")
    } ?: EmpireVisualTheme.CINEMATIC) }
    var foreground by remember { mutableStateOf(true) }
    var confirmationHaptics by remember { mutableStateOf(audioPrefs.getBoolean("confirmationHaptics", false)) }
    var cinematicCue by remember { mutableStateOf<EmpireCueEvent?>(null) }
    val haptic = LocalHapticFeedback.current
    fun showCinematicCue(cue: EmpireCinematicCue, withSound: Boolean = true) {
        if (!foreground) return
        cinematicCue = EmpireCueEvent(cue)
        if (confirmationHaptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!withSound || effectsVolume <= 0f) return
        when (cue) {
            EmpireCinematicCue.GREENLIGHT -> audio.event("clapper")
            EmpireCinematicCue.BLOCKBUSTER, EmpireCinematicCue.AWARD -> audio.event("applause")
            EmpireCinematicCue.OTT, EmpireCinematicCue.LOAN -> audio.event("purchase")
            else -> audio.cue()
        }
    }
    DisposableEffect(audio, context) {
        val owner = context as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when(event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> { foreground = false; cinematicCue = null; audio.pause() }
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
        audioPrefs.edit {
            putFloat("music", musicVolume)
            putFloat("effects", effectsVolume)
            putFloat("ambience", ambienceVolume)
        }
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
        if (talent == cast || talent == leadActress) return
        when (talent.role) {
            LeadRole.ACTOR -> cast = talent
            LeadRole.ACTRESS -> leadActress = talent
        }
        supportingSelection = supportingSelection.filterValues { it != talent }
        showCinematicCue(EmpireCinematicCue.CASTING)
    }
    var director by remember { mutableStateOf(Director.DEBUT) }
    var creativeControl by remember { mutableStateOf(DirectorCreativeControl.SHARED) }
    var budget by remember { mutableStateOf("200") }
    var pending by remember { mutableStateOf<Production?>(save.pending) }
    var error by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Studio") }
    val guidancePrefs = remember { context.getSharedPreferences("empire_guidance", Context.MODE_PRIVATE) }
    var guidedMode by remember(slot) { mutableStateOf(guidancePrefs.getBoolean(slot, save.career.difficulty != EconomicDifficulty.EXPERT)) }

    var showCraftStaff by remember { mutableStateOf(false) }
    var campusBuilding by remember { mutableStateOf<EmpireCampusBuilding?>(null) }
    var campusCraft by remember { mutableStateOf<FilmCraft?>(null) }
    var showCraftLessons by remember { mutableStateOf(false) }
    fun chooseScript(script: StoryScript) {
        if (save.activeAdaptation(script) != null) return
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
    var clockSpeed by remember { mutableIntStateOf(0) }
    fun openCraftStaff() {
        clockSpeed = 0
        campusBuilding = null
        campusCraft = null
        showCraftStaff = true
    }
    fun openCampusBuilding(building: EmpireCampusBuilding) {
        clockSpeed = 0
        campusBuilding = building
        campusCraft = null
        showCraftStaff = true
    }
    var showStudioPrototype by remember { mutableStateOf(false) }
    fun openCampusCraft(craft: FilmCraft) {
        clockSpeed = 0
        campusBuilding = EmpireCampusBuilding.entries.firstOrNull { craft in it.crafts }
        campusCraft = craft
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
    val pausedDeadline = visibleDeadlines.firstOrNull { deadline ->
        guard == DeadlineGuard.PAUSE && deadline.urgency(save.gameDay) == DeadlineUrgency.CRITICAL &&
            deadline.token(save.gameDay) !in overriddenDeadlines
    }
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

    val queuedEvent = save.pending?.let { movie -> movie.eventLedger.pendingId?.let(EmpireEventCatalog::find)?.quotedFor(movie.plan) }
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
            if (effectiveSpeed(save) != simulationSpeed) break
            val daily = save.settleStudioDay(save.gameDay + 1) ?: break
            val before = save
            if (store.writeFinancialTransition(before, daily.save, daily.cashMovements)) {
                save = daily.save
                val rentalIncome = daily.cashMovements.filter { it.first == "Automatic asset rentals" }.sumOf { it.second }
                if (rentalIncome > 0) android.widget.Toast.makeText(context, "Studio rental income: +${CineCredits.lakh(rentalIncome)}", android.widget.Toast.LENGTH_SHORT).show()
                val completedRuns = before.history.indices.mapNotNull { index ->
                    save.history[index].takeIf {
                        before.history[index].exhibition?.complete == false && it.exhibition?.complete == true
                    }
                }
                if (completedRuns.any { it.isBlockbuster() }) showCinematicCue(EmpireCinematicCue.BLOCKBUSTER)
                if (guidedMode && resultPopup == null && !save.hasBlockingProductionEvent()) {
                    completedRuns.firstOrNull()?.let { resultPopup = PremiereResult(it, null) }
                }
            } else { clockSpeed = 0; error = "Clock save failed." }
        }
    }
    val stages = listOf("Pre-production", "Principal photography", "Post-production", "Premiere")
    val c = save.career
    val generation = remember(save.gameDay, save.rosterSeed) { save.generationalRoster() }
    val castRoster = generation.performers.filter { save.talentRoster.isAvailable(it, c.completed) }
    val directorRoster = generation.directors.filter { it.requiredFilms <= c.completed }
    val reserves = save.productionReserves()
    val monthlyPayroll = reserves.payroll
    val otherMovieReserve = reserves.parkedFilms
    val productionCash = reserves.cash
    val studioSpendingCash = productionCash.toLong() - monthlyPayroll - save.activeCommitment()
    val productionDecisionCash = (c.cash.toLong() - save.activeCommitment() - otherMovieReserve)
        .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()

    val incidentCost = queuedEvent?.choices?.minOf { it.cost } ?: 0
    val blockedIncident = incidentCost > productionDecisionCash
    val fundingRecovery = save.productionFundingGap() > 0 || blockedIncident
    val productionBooked = save.pending != null || save.slots.movies.isNotEmpty()

    @Composable
    fun ProductionBridge(additionalCost: Long = 0) {
        val quote = save.bridgeLoan("preview", additionalCost)?.loans?.last() ?: return
        OutlinedButton(onClick = {
            val ledger = save.bridgeLoan(java.util.UUID.randomUUID().toString(), additionalCost)
            if (ledger != null) {
                val updated = save.copy(career = save.career.copy(cash = ledger.cash), loans = ledger.loans)
                if (store.write(updated, reason = "Production bridge loan")) {
                    save = updated
                    error = ""
                    showCinematicCue(EmpireCinematicCue.LOAN)
                } else error = "Loan save failed. Please retry."
            }
        }) { Text("Borrow ${CineCredits.lakh(quote.principal)} · 12 months · ${quote.annualRateBps / 100.0}% APR") }
    }
    if (queuedEvent != null && tab == "Produce") {
        val movie = save.pending
        if (movie != null) {
            val available = maxOf(studioSpendingCash, minOf(incidentCost, productionDecisionCash).toLong())
                .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
            val managerChoice = queuedEvent.managerChoice(save.managers, available)
                .takeUnless { save.career.difficulty == EconomicDifficulty.EXPERT }
            val firstFilmChoice = if (save.career.difficulty == EconomicDifficulty.ACCESSIBLE &&
                save.career.completed == 0 && movie.plan.itemizedBudget
            ) queuedEvent.affordableFirstFilmChoice(available) else null
            val recommended = managerChoice ?: firstFilmChoice ?: queuedEvent.practicalResponse(available)
            fun resolveEvent(choice: EventChoice) {
                val snapshot = save
                val current = snapshot.pending ?: return
                if (current != movie || current.eventLedger.pendingId != queuedEvent.id ||
                    current.eventLedger.decisions.any { it.eventId == queuedEvent.id }) return
                val liveEvent = EmpireEventCatalog.find(queuedEvent.id)?.quotedFor(current.plan) ?: return
                val liveChoice = liveEvent.choices.singleOrNull { it.id == choice.id } ?: return
                val liveReserves = snapshot.productionReserves()
                val liveSpendingCash = liveReserves.cash.toLong() - liveReserves.payroll - snapshot.activeCommitment()
                val liveDecisionCash = (snapshot.career.cash.toLong() - snapshot.activeCommitment() - liveReserves.parkedFilms)
                    .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
                val liveAvailable = maxOf(liveSpendingCash, minOf(liveEvent.choices.minOf { it.cost }, liveDecisionCash).toLong())
                    .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
                if (liveChoice != choice || liveChoice.cost > liveAvailable || snapshot.gameDay < 0) {
                    error = "Decision no longer available. Review your options and funds."
                    return
                }
                val updated = snapshot.resolveProductionEvent(liveEvent, liveChoice, liveAvailable)
                if (store.write(updated)) { save = updated; pending = updated.pending; error = "" }
                else error = "Decision save failed."
            }
            AlertDialog(onDismissRequest = {}, title = {
                EmpireSection(queuedEvent.title, "Cost reduces the remaining film budget. Quality changes affect audience appeal and offer valuations. Delays push the stage schedule and may change your release date. The clock stays paused until you decide.")
            },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(60.dp)) {
                        EmpireStageScene(queuedEvent.stage.ordinal.coerceAtMost(3), reducedMotion = deadlineReducedMotion)
                    }
                    EmpireProductionEventBrief(movie, queuedEvent)
                    Text("Clock paused · ${CineCredits.lakh(available)} available")
                    if (blockedIncident) {
                        ProductionBridge(incidentCost.toLong())
                        TextButton(onClick = { tab = "Studio" }) { Text("Open studio recovery options") }
                    }
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                    queuedEvent.choices.forEach { choice ->
                        val enabled = choice.cost <= available
                        val content: @Composable RowScope.() -> Unit = {
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(choice.label)
                                Text(
                                    listOfNotNull("${CineCredits.lakh(choice.cost)}", save.career.difficulty.eventQuality(choice.quality),
                                        "${choice.delay} days").joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (choice == recommended) {
                                    Text(if (managerChoice != null) "Manager recommends" else "Suggested for your first film",
                                        style = MaterialTheme.typography.labelSmall)
                                }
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
    fun stageIsReady(movie: Production): Boolean = save.productionStageReady(movie)
    fun advanceStage(movie: Production, response: Response? = save.response) {
        val updated = save.completeProductionStage(movie, response) ?: return
        if (store.write(updated)) {
            save = updated
            error = ""
            showCinematicCue(when (updated.stage) {
                1 -> EmpireCinematicCue.RECORDING
                2 -> EmpireCinematicCue.EDITING
                else -> EmpireCinematicCue.PREMIERE
            })
        } else error = "Save failed."
    }
    var ticketPlan by remember(pending?.seed) { mutableStateOf<Rollout?>(null) }
    fun finish(p: Production, response: Response? = null) {
        try {
            val settlement = save.premiereAt(p, response, ticketPlan) ?: return
            val film = settlement.film
            if (!store.writeFinancialTransition(save, settlement.save, settlement.cashMovements, "${film.title} release settlement")) {
                error = "Save failed. Please retry."
                return
            }
            save = settlement.save
            pending = null
            title = ""
            resultPopup = PremiereResult(film, settlement.payment)
            when {
                film.isBlockbuster() -> showCinematicCue(EmpireCinematicCue.BLOCKBUSTER)
                careerMilestones.containsKey(save.career.completed) -> showCinematicCue(EmpireCinematicCue.AWARD)
                else -> {
                    showCinematicCue(EmpireCinematicCue.PREMIERE, withSound = false)
                    audio.event(if (film.exhibition != null || film.profit > 0) "applause" else "crisis")
                }
            }
            tab = "Studio"
            error = ""
        } catch (e: Exception) { error = e.message ?: "Cannot complete film." }
    }
    com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme {
    CompositionLocalProvider(LocalEmpireReducedMotion provides deadlineReducedMotion, LocalEmpireVisualTheme provides visualTheme) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(Modifier.fillMaxSize()) {
    val scene = when (tab) {
        "Produce" -> if (pending == null) 0 else save.stage
        "Market", "Career" -> 3
        "Assets" -> 2
        else -> 1
    }
    EmpireStageScene(scene, reducedMotion = deadlineReducedMotion)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        var showFinances by remember { mutableStateOf(false) }
        var showHelp by remember { mutableStateOf(false) }
        var setupGuide by rememberSaveable { mutableStateOf(showSetup) }
        val displayedSpeed = if (incidentPending) 0 else simulationSpeed
        EmpireToolbar(save.gameDay, displayedSpeed, studioSpendingCash, { if (loaded.isSuccess) chooseDeadlineSpeed(it) }, onGames,
            { showFinances = true }, { audio.cue(); audioSettings = true }, { deadlineSettingsOpen = true }, { learningOpen = true }, { showHelp = true },
            showSpeedHelp = c.difficulty == EconomicDifficulty.ACCESSIBLE && c.completed == 0)
        if (showCraftLessons) EmpireCraftLessons { showCraftLessons = false }
        if (showHelp) EmpireBeginnerHelp(
            tab, save, displayedSpeed, pausedDeadline,
            onSetup = { showHelp = false; clockSpeed = 0; setupGuide = true },
            onLearn = { showHelp = false; learningOpen = true },
            onClose = { showHelp = false },
        )
        if (setupGuide) StudioSetupGuide(
            onOpenCrafts = { setupGuide = false; tab = "Studio"; openCraftStaff() },
            onClose = { setupGuide = false },
        )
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
            { guard = it; deadlinePrefs.edit { putString("guard", it.name) } },
            { deadlineSound = it; deadlinePrefs.edit { putBoolean("sound", it) } },
            { deadlineVibration = it; deadlinePrefs.edit { putBoolean("vibration", it) } },
            { deadlineReducedMotion = it; deadlinePrefs.edit { putBoolean("reducedMotion", it) } },
            { deadlineSettingsOpen = false }
        )
        if (showFinances) StudioFinanceDashboard(save, studioSpendingCash, store.journal, monthlyPayroll) {
            showFinances = false
        }
        if (audioSettings) AlertDialog(
            onDismissRequest = { audioSettings = false },
            title = { Text("Studio settings") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text("Visual theme", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmpireVisualTheme.entries.forEach { theme ->
                        FilterChip(selected = visualTheme == theme, onClick = {
                            visualTheme = theme
                            audioPrefs.edit { putString("visualTheme", theme.name) }
                        }, label = { Text(theme.label) })
                    }
                }
                HorizontalDivider()
                Text("Audio", style = MaterialTheme.typography.titleSmall)
                Text("Music • ${(musicVolume*100).toInt()}%")
                Slider(value = musicVolume, onValueChange = { musicVolume = it })
                Text("Sound effects • ${(effectsVolume*100).toInt()}%")
                Slider(value = effectsVolume, onValueChange = { effectsVolume = it }, onValueChangeFinished = { audio.cue() })
                Text("Studio ambience • ${(ambienceVolume*100).toInt()}%")
                Slider(value = ambienceVolume, onValueChange = { ambienceVolume = it })
                TextButton(onClick = {
                    confirmationHaptics = !confirmationHaptics
                    audioPrefs.edit { putBoolean("confirmationHaptics", confirmationHaptics) }
                }) { Text("Confirmation vibration · ${if (confirmationHaptics) "On" else "Off"}") }
                TextButton(onClick = {
                    deadlineReducedMotion = !deadlineReducedMotion
                    deadlinePrefs.edit { putBoolean("reducedMotion", deadlineReducedMotion) }
                }) { Text("Reduced motion · ${if (deadlineReducedMotion) "On" else "Off"}") }
                TextButton(onClick = { musicVolume = 0f; effectsVolume = 0f; ambienceVolume = 0f }) { Text("Mute all") }
            } },
            confirmButton = { TextButton(onClick = { audioSettings = false }) { Text("Done") } }
        )
        if (loaded.isFailure) {
            Text("Career save could not be read. Existing data has not been overwritten.")
            return@Column
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        resultPopup?.takeIf { !incidentPending }?.let { (film, payment) ->
            val run = film.exhibition
            val closedRun = run?.complete == true
            val pendingCollections = run != null && run.daysCollected == 0
            val openingDay = run?.recordedDailyGross?.firstOrNull()
                ?: film.gross.takeIf { run?.daysCollected == 1 }
            val reportedGross = if (!closedRun && run != null) openingDay ?: film.gross else film.gross
            val animatedGross = if (deadlineReducedMotion) reportedGross else {
                animateIntAsState(targetValue = reportedGross, animationSpec = tween(1200)).value
            }
            AlertDialog(onDismissRequest = { resultPopup = null }, title = { Text(if (closedRun) "Theatrical run complete" else "Premiere") },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpirePremierePoster(film)
                    Text(if (closedRun) "Final theatrical report" else "Opening report", style = MaterialTheme.typography.titleSmall)
                    if (run != null || film.gross > 0) {
                        EmpirePanel(Modifier.fillMaxWidth(), accent = MaterialTheme.colorScheme.primary) {
                            Text(when {
                                closedRun -> "Final theatrical gross"
                                pendingCollections || openingDay != null -> "Opening day box office"
                                run != null -> "Collections to date"
                                else -> "Box office"
                            }, style = MaterialTheme.typography.labelMedium)
                            Text(if(pendingCollections) "Awaiting collections" else "${CineCredits.lakh(animatedGross)}",
                                style = MaterialTheme.typography.headlineMedium,color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (run?.complete == false) {
                        Text("Day ${run.daysCollected}/${ExhibitionRun.DURATION} · ${if(pendingCollections) "Opening report after settlement" else "Live collections in movie library"}",
                            style=MaterialTheme.typography.bodySmall)
                    }
                    val pendingAmount = payment?.amount ?: 0
                    val allIn = film.revenue.toLong() - film.fullMovieCost
                    val displayedResult = if (closedRun) allIn else allIn - pendingAmount
                    val resultColor = if (displayedResult < 0) EmpireCoral else EmpireMint
                    EmpirePanel(Modifier.fillMaxWidth(), accent = resultColor) {
                        Text(if (closedRun) "Movie result after costs" else "Cash result to date",
                            style = MaterialTheme.typography.labelMedium)
                        Text("${if (displayedResult < 0) "−" else "+"}${CineCredits.lakh(kotlin.math.abs(displayedResult))}",
                            style = MaterialTheme.typography.headlineMedium, color = resultColor)
                        if (closedRun) {
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                EmpireMetric("Studio revenue","${CineCredits.lakh(film.revenue)}",EmpireMint,Modifier.weight(1f))
                                EmpireMetric("Movie costs","${CineCredits.lakh(film.fullMovieCost)}",EmpireCoral,Modifier.weight(1f))
                            }
                            Text(when {
                                allIn > 0 -> "Movie costs recovered"
                                allIn < 0 -> "Movie costs not fully recovered"
                                else -> "Break-even"
                            }, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
                        Text("Streaming rights", style = MaterialTheme.typography.titleSmall)
                        if (payment != null && payment.amount > 0) {
                            Text(payment.buyer, style = MaterialTheme.typography.titleMedium)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EmpireMetric("Payment due", "${CineCredits.lakh(payment.amount)}", EmpireLilac, Modifier.weight(1f))
                                EmpireMetric("Recognized result", "${CineCredits.lakh(film.profit)}", if (film.profit < 0) EmpireCoral else EmpireMint, Modifier.weight(1f))
                            }
                            Text("Due ${empireCalendarDate(payment.dueDay)}", style = MaterialTheme.typography.labelMedium)
                        } else if (!film.ottSold) {
                            Text("OTT rights available to sell after release")
                        } else if (film.rights > 0) {
                            Text("${CineCredits.lakh(film.rights)}", style = MaterialTheme.typography.headlineSmall, color = EmpireMint)
                            Text("Recognized rights revenue", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Text("Rights sold", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    film.commercialOutcome?.let { outcome ->
                        if (film.exhibition?.complete != false) {
                            val hit = outcome.isHit
                            EmpirePanel(Modifier.fillMaxWidth(), accent = if (hit) MaterialTheme.colorScheme.primary else EmpireLilac) {
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(Brush.radialGradient(listOf(if(hit) Color(0xFF6F4A28) else Color(0xFF30364C),Color(0xFF171B2C))))
                                    .padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    if (hit) EmpireCueIcon(EmpireCinematicCue.AWARD, Color(0xFFFFD18A), Modifier.size(48.dp))
                                    Text("Commercial verdict",color=Color.White,style=MaterialTheme.typography.labelMedium)
                                    Text(outcome.label,style=MaterialTheme.typography.headlineLarge,
                                        color=if(hit) Color(0xFFFFD18A) else Color.White)
                                }
                            }
                        }
                    }
                    save.career.difficulty.planningRating(film.quality)?.let { Text(it) }
                    film.performance?.takeIf { !it.directStreaming && closedRun }?.audienceResponse?.let {
                        Text("Audience word of mouth · ${performanceLabel(it)}")
                    }
                } },
                confirmButton = { Button(onClick = { resultPopup = null }) { Text("Continue") } },
                dismissButton = { TextButton(onClick = { resultPopup = null; tab = "Career" }) { Text("Open movie library") } })
        }
        key(tab) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (tab == "Studio") {
            if (showStudioPrototype) {
                EmpireStudioPrototype(save.craftAssets,
                    FilmCraft.entries.filter { pending != null && it.stage.ordinal == save.stage &&
                        save.crafts[it] == CraftInvestment.IN_HOUSE }.toSet(),
                    deadlineReducedMotion, onClose = { showStudioPrototype = false },
                    onManage = { craft -> showStudioPrototype = false; openCampusCraft(craft) },
                    onProduction = { showStudioPrototype = false; tab = "Produce" })
            }
            EmpireFilmCityCampus(save.studioIdentity.name, "Tap a district", onBuilding = ::openCampusBuilding,
                assets = save.craftAssets,
                activeCrafts = if (pending == null) emptySet() else FilmCraft.entries.filter {
                    it.stage.ordinal == save.stage && save.craftAssets.level(it, CraftAssetKind.FACILITY) != null &&
                        save.crafts[it] == CraftInvestment.IN_HOUSE
                }.toSet(),
                animateActivity = simulationSpeed > 0 && !deadlineReducedMotion,
                onCraft = ::openCampusCraft)
            Button(onClick = { tab = "Produce" }, modifier = Modifier.fillMaxWidth().testTag("studio-plan-movie"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF177D42), contentColor = Color.White)) {
                EmpireCueIcon(EmpireCinematicCue.GREENLIGHT, EmpireCinematicCue.GREENLIGHT.color, Modifier.size(24.dp))
                Text(if (pending == null && save.slots.movies.isEmpty()) "Plan new movie" else "Start / resume production",
                    modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(onClick = { showStudioPrototype = true },
                modifier = Modifier.fillMaxWidth().testTag("studio3d-open")) {
                Text("Explore 3D studio · Preview")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = ::openCraftStaff, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("All crafts & assets") }
                TextButton(onClick = { showFinances = true }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Finances") }
            }
            EmpireStudioOverview(save, visibleDeadlines, ::reviewDeadline, { showFinances = true },
                { tab = "Assets" }, { tab = "Market" })
        }
        if (guidedMode && tab != "Studio" && (tab != "Produce" || pending != null)) {
            EmpirePanel(accent = EmpireMint) {
                Text("Next step", color = EmpireMint, style = MaterialTheme.typography.titleSmall)
                Text(beginnerNextAction(tab, save, displayedSpeed, pausedDeadline))
                if (pausedDeadline != null && !incidentPending) {
                    TextButton(onClick = { reviewDeadline(pausedDeadline) }) { Text("Review deadline") }
                } else if (tab != "Produce" && (pending != null || save.slots.movies.isNotEmpty())) {
                    TextButton(onClick = { tab = "Produce" }) { Text("Open production") }
                } else if (tab == "Produce" && pending != null && !incidentPending && displayedSpeed == 0 &&
                    nextProductionClockDay(save.stage, save.gameDay, save.stageReadyDay, save.releaseDay) != null) {
                    TextButton(onClick = { chooseDeadlineSpeed(1) }) { Text("Resume Production · 1×") }
                } else if (tab == "Studio" && save.history.any { it.exhibition?.complete == false }) {
                    TextButton(onClick = { tab = "Career" }) { Text("See box office and payments") }
                } else if (tab == "Studio") {
                    TextButton(onClick = { tab = "Produce" }) { Text("Plan a movie") }
                }
                if (tab == "Studio" && c.completed == 0) {
                    TextButton(onClick = { clockSpeed = 0; showCraftLessons = true }) { Text("Meet the movie crew") }
                }
            }
        }
        if (tab == "Studio") {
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
        EmpirePanel(Modifier.fillMaxWidth(), accent = Color(0xFFFFD18A)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmpireCueIcon(EmpireCinematicCue.AWARD, EmpireCinematicCue.AWARD.color, Modifier.size(42.dp))
                Column(Modifier.weight(1f)) {
                    Text("Awards & reputation", style = MaterialTheme.typography.titleMedium)
                    Text("Studio milestones · ${careerMilestones.count { c.completed >= it.key }}/${careerMilestones.size}",
                        style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireMetric("Credibility", "${c.credibility}", EmpireLilac, Modifier.weight(1f))
                EmpireMetric("Films released", "${c.completed}", EmpireMint, Modifier.weight(1f))
            }
            careerMilestones.entries.sortedBy { it.key }.firstOrNull { c.completed < it.key }?.let { next ->
                Text("Next: ${next.value} · ${c.completed}/${next.key}", style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(progress = { (c.completed.toFloat() / next.key).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(), color = Color(0xFFFFD18A))
            }
            OutlinedButton(onClick={showMilestones=true}, modifier = Modifier.fillMaxWidth()) { Text("Career achievements") }
        }
        if(showMilestones) AlertDialog(onDismissRequest={showMilestones=false},title={Text("Studio milestones")},text={
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                careerMilestones.entries.sortedBy { it.key }.forEach { (goal, label) ->
                    val earned = c.completed >= goal
                    EmpirePanel(Modifier.fillMaxWidth(), accent = if (earned) Color(0xFFFFD18A) else EmpireLilac) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (earned) EmpireCueIcon(EmpireCinematicCue.AWARD, EmpireCinematicCue.AWARD.color, Modifier.size(28.dp))
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                Text(if (earned) "Unlocked · $goal films" else "${minOf(c.completed, goal)}/$goal films",
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        LinearProgressIndicator(progress = { (c.completed.toFloat() / goal).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(), color = if (earned) EmpireMint else EmpireLilac)
                    }
                }
                EmpireGenreMastery(c.genreHits)
            }
        },confirmButton={TextButton(onClick={showMilestones=false}) { Text("Close") }})
        StudioEvents.birthdays(save.gameDay).filter { it in castRoster }.forEach { Text("Birthday today: ${it.displayName}") }
        Text("Business arrears: ${CineCredits.lakh(save.accounts.arrears)} • Last annual tax: ${CineCredits.lakh(save.accounts.lastTax)}")
        fun openingFunds(difficulty: EconomicDifficulty) = if (save.requiresOwnedCrew) difficulty.newStudioCash else difficulty.openingCash
        val canSelectDifficulty = save.gameDay == 0 && c.completed == 0 &&
            c.cash == openingFunds(c.difficulty) && save.pending == null && save.slots.movies.isEmpty() &&
            save.loans.isEmpty() && save.owned.isEmpty() && save.theaters.isEmpty() &&
            save.contracts.isEmpty() && save.managers.isEmpty() && save.craftStaff.specialists.isEmpty() && save.craftAssets.levels.isEmpty() && save.research.isEmpty()
        Text("Difficulty · ${c.difficulty.playerLabel}")
        EmpireHelpIcon("Economic difficulty", c.difficulty.informationSummary)
        if (save.requiresOwnedCrew) {
            EmpireGameplayAction("Studio setup guide", "Learn which jobs to fund, how to save money for the movie, and how to start your first film.",
                onClick = { clockSpeed = 0; setupGuide = true })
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
                                }) { Text(difficulty.playerLabel) }
                                Text(difficulty.informationSummary, style = MaterialTheme.typography.bodySmall)
                                Text("${CineCredits.lakh(openingFunds(difficulty))} starting cash • ${difficulty.boxOfficeSharePercent}% of box office")
                                Text("Yearly loan rate at current credibility • ${difficulty.loanRateBps(c.credibility) / 100.0}%")
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { chooseDifficulty = false }) { Text("Close") } }
                )
            }
        }
        if (StudioEvents.distressed(c.cash, save.accounts.arrears + save.overdue.toLong()) ||
            c.cash < 0 || fundingRecovery) {
            EmpirePanel {
                Text("Financial recovery", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                Text("Save your studio before closing it. Your films and career history remain intact while you recover.")
                Text("Cash ${CineCredits.lakh(c.cash)} · Overdue bills ${CineCredits.lakh(save.accounts.arrears + save.overdue.toLong())}")
                Text("Production funding gap ${CineCredits.lakh(save.productionFundingGap())}")
                Button(onClick = { tab = "Assets" }) { Text("Sell or mortgage assets") }
                OutlinedButton(onClick = { tab = "Studio"; openCraftStaff() }) { Text("Review staffing and operating costs") }
                OutlinedButton(onClick = { showFinances = true }) { Text("Review debts and upcoming bills") }
                Text("Existing bookings and production commitments still apply.", style = MaterialTheme.typography.bodySmall)
            }
            ProductionBridge(incidentCost.toLong())
            var confirmBankruptcy by remember { mutableStateOf(false) }
            OutlinedButton(onClick={confirmBankruptcy=true}) { Text("Close studio — last resort") }
            if(confirmBankruptcy) AlertDialog(onDismissRequest={confirmBankruptcy=false},title={Text("Close studio and restart?")},text={Text("This ends your current career, cancels productions and removes assets, debts and film history. Start a new studio.")},confirmButton={TextButton(onClick={
                val updated = newMarketStudio(kotlin.random.Random.nextInt(), c.difficulty).copy(studioIdentity = save.studioIdentity)
                if(store.write(updated, reason = "New studio")) { clockSpeed=0; save=updated; pending=null; cast=Talent.NEWCOMER; leadActress=Talent.SRAVYA_GUMMADI; director=Director.DEBUT; confirmBankruptcy=false; error="" } else error="Save failed."
            }) { Text("Restart career") }},dismissButton={TextButton(onClick={confirmBankruptcy=false}) { Text("Cancel") }})
        }
        if(save.managers.isNotEmpty()) Text("Managers send affordable birthday gifts to studio contacts.")
        EmpireIndustryNews(save.gameDay, c, save.history)
        val last = save.history.lastOrNull()
        if (last != null) {
            EmpirePanel {
                EmpirePremierePoster(last)
                val liveRun = last.exhibition?.takeUnless { it.complete }
                if (liveRun != null) {
                    liveRun.track?.let { track ->
                        val price = track.plan.price(track.age)
                        Button(onClick = {
                            save.changePrice(save.history.indexOf(last),price.nextPrice())?.let { updated ->
                                if(store.write(updated)) save=updated else error="Save failed."
                            }
                        }) { Text("Remaining shows · $price → "+price.nextPrice()) }
                    }
                    Text("Theatrical run · Day ${liveRun.daysCollected}/${ExhibitionRun.DURATION} · Box office to date ${CineCredits.lakh(last.gross)}")
                } else {
                    Text("Box office ${CineCredits.lakh(last.gross)} · Studio profit ${CineCredits.lakh(last.profit)}",
                        color = if (last.profit >= 0) EmpireMint else EmpireCoral)
                }
            }
        }
        }
        if (tab == "Produce") {
            EmpireSection("Movies · ${save.slots.movies.size + if (pending != null) 1 else 0} in production", "Greenlight commits cash and principal cast. Park an active project to start another. Parked films continue to reserve their budgets and talent.")
            if (pending != null) {
                EmpireGameplayAction("Park & start new",
                    "Switch away from this film and open a new draft. Its budget, crew bookings and signed agreements stay committed.",
                    onClick = {
                    val current = pending ?: return@EmpireGameplayAction
                    val slot = ProductionSlot(java.util.UUID.randomUUID().toString(), current, save.stage, save.response, save.crafts, save.releaseDay, save.stageReadyDay, save.ottDeal, save.ottOffers)
                    val parked = ProductionSlots(save.slots.movies + slot)
                    val updated = save.copy(slots = parked, pending = null, stage = 0, response = null, crafts = emptyMap(), releaseDay = null, ottDeal = null, ottOffers = emptyList())
                    if (store.write(updated)) { save = updated; pending = null; title = ""; error = "" } else error = "Save failed."
                })
            }
            if (save.slots.movies.isNotEmpty()) {
                Text("Parked movies · ${save.slots.movies.size} · Swipe to browse",
                    style = MaterialTheme.typography.labelMedium)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    save.slots.movies.forEach { slot ->
                        EmpirePanel(Modifier.width(200.dp)) {
                            Text(slot.production.plan.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            Text(stages[slot.stage.coerceIn(0, 3)], style = MaterialTheme.typography.bodySmall)
                            Text("Budget ${CineCredits.lakh(slot.production.plan.budget)}", style = MaterialTheme.typography.labelMedium)
                            slot.releaseDay?.let { Text("Release ${empireCalendarDate(it)}", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(onClick = { activateSlot(slot) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Resume")
                            }
                        }
                    }
                }
            }

        val p = pending
        if (p != null) {
            val stage = save.stage.coerceIn(0,3)
            val plannedDays = (0..3).map { p.duration(it) }
            val earliestRelease = maxOf(save.gameDay, save.stageReadyDay) + plannedDays.drop(stage + 1).sum()
            val forecastRelease = maxOf(earliestRelease, save.releaseDay ?: earliestRelease)
            val baseDuration = plannedDays[stage]
            val stageEvents = ProductionEventSchedule.stages(stage)
            val addedDays = p.eventLedger.decisions.sumOf { decision ->
                if (EmpireEventCatalog.find(decision.eventId)?.stage in stageEvents) decision.delay else 0
            }
            val duration = baseDuration + addedDays
            val remaining = (save.stageReadyDay - save.gameDay).coerceAtLeast(0)
            val elapsed = (duration - remaining).coerceIn(0, duration)
            val fraction = if (duration == 0) 1f else elapsed.toFloat() / duration
            val overall = ((plannedDays.take(stage).sum() + baseDuration * fraction) / plannedDays.sum().coerceAtLeast(1)).coerceIn(0f, 1f)
            var expandedLiveSet by remember(p.seed,stage) { mutableStateOf(false) }
            var showFilmDetails by remember(p.seed) { mutableStateOf(false) }
            LaunchedEffect(incidentPending, queuedEvent, pausedDeadline) {
                if(incidentPending || queuedEvent != null || pausedDeadline != null) expandedLiveSet=false
            }
            if(expandedLiveSet) Dialog(onDismissRequest={expandedLiveSet=false},
                properties=DialogProperties(usePlatformDefaultWidth=false)) {
                Surface(Modifier.fillMaxSize(),color=Color(0xFF151E2C)) {
                    Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.plan.title,color=Color.White,style=MaterialTheme.typography.titleLarge,maxLines=2)
                                Text(stages[stage],color=Color(0xFFFFD18A),style=MaterialTheme.typography.labelLarge)
                            }
                            TextButton(onClick={expandedLiveSet=false},modifier=Modifier.testTag("live-scene-close")) {
                                Text("Close",color=Color(0xFFFFD18A))
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp))) {
                            EmpireLiveProductionScene(stage,p.plan.genre,fraction,
                                running=displayedSpeed>0 && !incidentPending && remaining>0,
                                reducedMotion=deadlineReducedMotion,interactive=true,
                                craftStatus={ craft ->
                                    val source=save.crafts[craft]
                                    val equipment=save.craftAssets.level(craft,CraftAssetKind.EQUIPMENT)
                                    val facility=save.craftAssets.level(craft,CraftAssetKind.FACILITY)
                                    buildString {
                                        append(source?.sourceLabel ?: "Not assigned")
                                        if(source!=null)append(" · ${CineCredits.lakh(p.payableCraftFee(craft,source))} booked")
                                        append("\nEquipment: ${equipment?.label ?: "Not owned"} · Facility: ${facility?.label ?: "Not owned"}")
                                    }
                                },
                                onInspectCraft={ craft -> expandedLiveSet=false;openCampusCraft(craft) })
                        }
                        Text(if(remaining>0) "$remaining game days remaining" else "Stage ready",color=Color.White)
                        LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth(),color=EmpireMint)
                        Text("Tap a station · Drag to rotate · Pinch to zoom",color=Color(0xFFD0D4DD),style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
            EmpirePanel(Modifier.fillMaxWidth(), accent = Color(0xFFFFD18A)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpireMetric("Production", "${(overall * 100).toInt()}%", EmpireMint, Modifier.weight(1f))
                    EmpireMetric("Stage days left", "$remaining", if (remaining == 0) EmpireMint else MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
                Text("Estimated release · ${empireCalendarDate(forecastRelease)}", style = MaterialTheme.typography.labelLarge)
                Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp))) {
                    if(!expandedLiveSet) EmpireLiveProductionScene(stage,p.plan.genre,fraction,
                        running=displayedSpeed>0 && !incidentPending && remaining>0,
                        reducedMotion=deadlineReducedMotion,interactive=false)

                    TextButton(onClick={expandedLiveSet=true},modifier=Modifier.align(androidx.compose.ui.Alignment.TopEnd)
                        .testTag("live-scene-expand")) {
                        Text("⛶ View set",color=Color(0xFFFFD891))
                    }
                }
                Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(p.plan.title,style=MaterialTheme.typography.titleLarge,color=Color.White,maxLines=2)
                    Text(stages[stage],color=Color(0xFFFFD18A),style=MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Plan", "Shoot", "Edit", "Release").forEachIndexed { index, label ->
                            Column(Modifier.weight(1f), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (index < stage) EmpireMint else if (index == stage) Color(0xFFFFD18A) else Color.White.copy(alpha = .22f)))
                                Text(label, color = if (index == stage) Color(0xFFFFD18A) else Color.White,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (addedDays > 0) Text("Stage delays · +$addedDays days", color = EmpireCoral, style = MaterialTheme.typography.labelMedium)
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
                    if (c.difficulty == EconomicDifficulty.EXPERT && displayedSpeed == 0 && !incidentPending &&
                        nextProductionClockDay(stage, save.gameDay, save.stageReadyDay, save.releaseDay) != null) {
                        if (pausedDeadline != null) {
                            Text("The clock is paused for an urgent deadline.", color = Color.White)
                            Button(onClick = { reviewDeadline(pausedDeadline) }) { Text("Review deadline") }
                        } else {
                            Button(onClick = { chooseDeadlineSpeed(1) }) { Text("Resume Production · 1×") }
                        }
                    }
                    Text("Overall production · ${(overall*100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    LinearProgressIndicator(progress = { overall }, modifier = Modifier.fillMaxWidth(), color = EmpireMint)
                    Text("Current stage · ${(fraction*100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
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
            TextButton(onClick={showFilmDetails=!showFilmDetails},modifier=Modifier.fillMaxWidth()) {
                Text(if(showFilmDetails) "Hide film details" else "Film details & agreements ▾")
            }
            if(showFilmDetails) {
                EmpirePanel(Modifier.fillMaxWidth()) {
                    Text("Approved budget: ${CineCredits.lakh(p.plan.budget)}")
                    Text("Cast and director fees · ${CineCredits.lakh(p.plan.remuneration)}")
                    if(p.plan.chemistryTest) Text("Screen test and rehearsal · ${CineCredits.lakh(p.plan.chemistryTestCost)}")
                    Text("${p.plan.creativeControl.label} · Director fee ${CineCredits.lakh(p.plan.directorFee)}")
                    p.script?.let { Text("Story · ${it.title}") }
                    p.script?.detail?.let { Text(it.brief) }
                    p.originalPremise?.let { Text("Original story · $it") }
                }
            }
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
                productionCash, p.plan.chargeableBase, payrollReserve, p.eventLedger.totalCost, responseReserve,
            )
            val craftMarket = save.resourceMarket(p)
            val craftPlan = p.sourcingPlan(save.crafts)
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

            val estimate = MovieBudgetEstimate(p.plan.chargeableBase, craftPlan.cost,
                p.eventLedger.totalCost, responseReserve, save.unattributedStoryRights(p.script), if(save.response==null) p.plan.bufferFor(stage) else 0)
            val extra = estimate.crew + estimate.decisions
            val financingRoom = craftBudget - craftPlan.cost
            var showCraftSources by remember(p.seed, stage) { mutableStateOf(false) }
            var sourcingResumeSpeed by remember(p.seed, stage) { mutableIntStateOf(0) }
            fun openCraftSources() {
                sourcingResumeSpeed = clockSpeed
                clockSpeed = 0
                showCraftSources = true
            }
            EmpireBudgetPlanner(estimate, p.plan, financingRoom, releaseCrewCost(save.crafts, p.craftFees),
                onOptimize = ::openCraftSources,
                compact = true,
                onAdoptEstimate = if (stage == 0 && p.plan.itemizedBudget && estimate.total <= Int.MAX_VALUE) {
                    {
                        val updated = OttValuation.reprice(save.copy(
                            pending = p.copy(plan = p.plan.copy(budget = estimate.total.toInt())),
                        ))
                        if (store.write(updated)) { save = updated; pending = updated.pending; error = "" }
                        else error = "Save failed."
                    }
                } else null,
            )
            EmpireProductionEventReaction(p, c.difficulty)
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
                }) { Text("Apply manager recommendations • max 30K CC each") }
            }
            val stageRoleCount = FilmCraft.entries.count { it.stage.ordinal >= craftStage.ordinal }
            val assignedRoleCount = save.crafts.keys.count { it.stage.ordinal >= craftStage.ordinal }
            EmpireGameplayAction("Department sourcing · $assignedRoleCount/$stageRoleCount roles assigned",
                "Compare fees, quality and availability by stage. Available internal resources are assigned when a stage begins. Review quotes before booking.",
                onClick = ::openCraftSources)
            if (showCraftSources) {
                EmpireCraftSourcing(
                    craftStage, craftPlan, craftBudget, p.plan.budget, craftMarket,
                    difficulty = c.difficulty, production = p,
                    onAssign = { roles, investment ->
                        val latest = CraftSourcingPlan(save.crafts, save.pending?.craftFees.orEmpty(), save.pending?.craftSuppliers.orEmpty())
                        latest.assign(craftStage, roles, investment ?: CraftInvestment.BASE_CREW, craftBudget, craftMarket)?.let(::applyCraftPlan)
                    },
                    onApplyPlan = ::applyCraftPlan,
                    onDismiss = { showCraftSources = false; clockSpeed = sourcingResumeSpeed },
                    planningBudget = estimate.crewLimit(p.plan.budget, craftBudget),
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
                            Text("${signed.buyer} · Signed guarantee ${CineCredits.lakh(signed.guaranteedLakh)}")
                            Text(if (signed.directStreaming) "Streaming exclusive · Pays at release"
                                else "Theatrical-first · Pays ${signed.theatricalWindowDays} days after release")
                            if (signed.bonusLakh > 0) {
                                Text("Additional ${CineCredits.lakh(signed.bonusLakh)} if theatrical gross reaches ${CineCredits.lakh(signed.grossThresholdLakh)}.")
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
                                                c.credibility,
                                            ) else old
                                        })
                                    },
                                    accept = accept@{
                                        if (save.ottDeal != null || save.ottOffers.getOrNull(index) != deal ||
                                            !deal.isOpenOn(save.gameDay)) return@accept
                                        val updated = save.copy(ottDeal = deal.offer)
                                        if (store.write(updated)) {
                                            save = updated
                                            ottDialogSeed = null
                                            showCinematicCue(EmpireCinematicCue.OTT)
                                        } else error = "Save failed."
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
            val blockedCrew = save.blockedCrewRoles()
            if (blockedCrew.isNotEmpty()) {
                Text("Resolve these crew bookings to continue: " +
                    blockedCrew.joinToString { it.name.lowercase().replace('_', ' ') } + ".")
            }
            if (save.gameDay < save.stageReadyDay) Text("Production in progress • ${save.stageReadyDay-save.gameDay} days remaining. Use the game clock to advance.")
            if (stage == 1 && p.event && save.response == null) {
                if (ready) {
                    AlertDialog(onDismissRequest = {}, title = { Text("Equipment failure") },
                        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text("Choose a response to continue production.")
                            val committedCash = c.cash.toLong() - otherMovieReserve - p.plan.chargeableBase - extra
                            val responseCash = maxOf(
                                productionFundsAvailable(productionCash, p.plan.chargeableBase, payrollReserve, extra),
                                minOf(committedCash, responseReserve.toLong()),
                            )
                            if (responseCash < responseReserve) {
                                ProductionBridge()
                                TextButton(onClick = { tab = "Studio" }) { Text("Open studio recovery options") }
                            }
                            Response.entries.forEach { response ->
                                Button(enabled = responseCash >= p.plan.lock(response.cost), onClick = { advanceStage(p, response) }) {
                                    Text("${response.name} • ${CineCredits.lakh(p.plan.lock(response.cost))} • Left ${CineCredits.lakh(responseCash - p.plan.lock(response.cost))}")
                                }
                            }
                            Text("Your decision is saved and affects the final film.")
                        } }, confirmButton = {})
                }
            } else if (stage == 3) {
                if (p.plan.pricing > 0) {
                    val offer = ticketPlan ?: Rollout(Price.Standard,Price.Standard,3,Reach.Wide)
                    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
                        Text("Theatrical release strategy", style = MaterialTheme.typography.titleMedium)
                        Text(if (ticketPlan == null) "Automatic theatrical pricing and reach" else "Custom release",
                            style = MaterialTheme.typography.labelMedium)
                        Text("Tap a setting to change it.", style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(opening=offer.opening.nextPrice()) }) {
                                Column { Text("Opening price", style = MaterialTheme.typography.labelSmall); Text(offer.opening.toString(), style = MaterialTheme.typography.titleSmall) }
                            }
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(later=offer.later.nextPrice()) }) {
                                Column { Text("Later price", style = MaterialTheme.typography.labelSmall); Text(offer.later.toString(), style = MaterialTheme.typography.titleSmall) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(window=10-offer.window) }) {
                                Column { Text("Opening days", style = MaterialTheme.typography.labelSmall); Text("${offer.window} days", style = MaterialTheme.typography.titleSmall) }
                            }
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = { ticketPlan = offer.copy(reach=Reach.entries[(offer.reach.ordinal+1)%3]) }) {
                                Column { Text("Reach", style = MaterialTheme.typography.labelSmall); Text(offer.reach.toString(), style = MaterialTheme.typography.titleSmall) }
                            }
                        }
                        if(ticketPlan!=null) TextButton(onClick={ticketPlan=null}) { Text("Restore automatic") }
                    }
                }
                val gap = save.productionFundingGap()
                save.releaseDay?.takeIf { it > save.gameDay }?.let { day ->
                    val projected = save.projectedCashAtPremiere(day, save.activeCommitment())
                    Text("Projected cash after commitments and scheduled bills · ${CineCredits.lakh(projected)}")
                    if (projected < 0) Text("Some bills may go unpaid by this date. Check the finance dashboard.")
                }
                if (gap > 0) {
                    Text("Premiere funding shortfall · ${CineCredits.lakh(gap)}", color = MaterialTheme.colorScheme.error)
                    ProductionBridge()
                    TextButton(onClick = { tab = "Assets" }) { Text("Sell or mortgage a facility") }
                    TextButton(onClick = { tab = "Studio" }) { Text("Open studio recovery options") }
                }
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
            val ownedScripts = save.storyLibrary.owned
            val script = selectedScript?.takeIf { it in ownedScripts && it.genre == genre }
            val premise = originalPremise.trim().takeIf { originalSelected && it.isNotEmpty() }
            val estimateDay = save.gameDay + (script?.detail?.days?.sum() ?: ProductionEventSchedule.baseDuration) + creativeControl.preproductionDaysAdjustment
            var searchCast by remember { mutableStateOf(false) }
            var searchedRole by remember { mutableStateOf<LeadRole?>(null) }
            val activeSupporting = supportingSelection.filterKeys { supportingCharacter(it, genre, script) != null }
            var chemistryTest by remember(cast, leadActress, genre, script) { mutableStateOf(false) }
            val testCost = if (chemistryTest) save.marketCost(CHEMISTRY_TEST_COST,save.gameDay) else 0
            val leadQuote = save.leadRemuneration(cast)
            val actressQuote = save.leadRemuneration(leadActress)
            val leadFee = save.marketCost(leadQuote.total, save.gameDay)
            val actressFee = save.marketCost(actressQuote.total, save.gameDay)
            val directorFee = save.marketCost(creativeControl.directorFee(director), save.gameDay)
            var searchDirectors by remember { mutableStateOf(false) }
            val supportingCast = activeSupporting.map { (role, talent) -> save.quoteSupportingCast(role, talent) }
            val payrollReserve = monthlyPayroll
            val contingency = Response.entries.minOf { it.cost }
            val castConflicts = (listOf(cast, leadActress) + activeSupporting.values).mapNotNull { actor ->
                save.slots.bookedProduction(actor)?.let { actor to it }
            }
            val directorConflict = save.slots.bookedProduction(director)
            val baseBudget = budget.toIntOrNull() ?: 0
            val hybrid = genrePlan(StoryGenre.valueOf(genre.name), secondaryGenres, c.completed, scale)
            val draft = FilmPlan(title.trim(), genre, cast, director, baseBudget.coerceAtLeast(0), hybrid, creativeControl,
                supportingCast, chemistryTest, leadPremiumLakh = leadQuote.total - cast.fee, otherLead = leadActress,
                otherLeadPremiumLakh = actressQuote.total - leadActress.fee, itemizedBudget = true, indexTerms = save.marketEconomy, pricing = if(save.marketEconomy) Prices.basis(save.gameDay) else 0).scoped(script)
            val sourcingBudget = productionFundsAvailable(productionCash, draft.chargeableBase, payrollReserve, contingency = contingency)
            val draftMarket = remember(save,draft,script) { save.resourceMarket(Production(draft, false, c.seed, script = script)) }
            var sourcing by remember(draftMarket.copy(day = (draftMarket.day / 7) * 7, stageStarts = emptyMap())) { mutableStateOf(if (draft.ensemble!=null && save.requiresOwnedCrew)
                CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,Long.MAX_VALUE,baseBudget,draftMarket)
                else CraftSourcingPlan(emptyMap())) }
            var showDraftSourcing by remember { mutableStateOf(false) }
            val estimate = MovieBudgetEstimate(draft.chargeableBase, sourcing.cost, 0, contingency, save.unattributedStoryRights(script), draft.bufferFor(0))
            val financingRoom = sourcingBudget - sourcing.cost
            val planningBudget = estimate.crewLimit(baseBudget, sourcingBudget)
            fun openDraftSourcing() {
                clockSpeed = 0
                sourcing = contractedTalentCrafts.fold(sourcing) { plan, role ->
                    plan.assign(CraftStage.PRE_PRODUCTION, listOf(role), CraftInvestment.CONTRACTED_TALENT,
                        sourcingBudget, draftMarket) ?: plan
                }
                sourcing = CraftStage.entries.fold(sourcing) { plan, stage ->
                    plan.reserveInHouse(stage, sourcingBudget, draftMarket)
                }
                showDraftSourcing = true
            }
            val hasStory = script != null || premise != null
            val missingCrew = FilmCraft.entries.filterNot { it in sourcing.assignments }
            val leadsAvailable = cast in castRoster && leadActress in castRoster &&
                castConflicts.isEmpty() && activeSupporting.all { (role, talent) ->
                    generation.canCastSupporting(role, talent) && save.talentRoster.isAvailable(talent, c.completed)
                }
            val directorAvailable = director in directorRoster && directorConflict == null
            val guide = DraftGuidance.from(title.isNotBlank(), hasStory, leadsAvailable, directorAvailable,
                baseBudget >= draft.minimumCost && financingRoom >= 0,
                if (save.requiresOwnedCrew) missingCrew.size else 0, FilmCraft.entries.size, estimate.total > baseBudget)
            val scope = rememberCoroutineScope()
            val titleFocus = remember { FocusRequester() }
            var planningSection by rememberSaveable { mutableStateOf<String?>(null) }
            val startAnchor = remember { BringIntoViewRequester() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Film planning", style = MaterialTheme.typography.titleMedium)
                FilterChip(selected = guidedMode, onClick = {
                    guidedMode = !guidedMode
                    guidancePrefs.edit { putBoolean(slot, guidedMode) }
                }, label = { Text("Guided") })
            }
            if (guidedMode) EmpireGuidanceCard(guide) {
                when (guide.next) {
                    DraftStep.TITLE -> titleFocus.requestFocus()
                    DraftStep.STORY -> planningSection = "Story"
                    DraftStep.LEADS -> {
                        planningSection = "Cast"
                    }
                    DraftStep.DIRECTOR -> planningSection = "Director"
                    DraftStep.BUDGET -> planningSection = "Budget"
                    DraftStep.CREW -> openDraftSourcing()
                    DraftStep.START -> scope.launch { startAnchor.bringIntoView() }
                }
            }
            OutlinedTextField(title, { title = it }, label = { Text("Movie title") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus))
            val planningTiles = listOf(
                Triple("Story", script?.title ?: if (hasStory) "Original story" else "Choose story", hasStory),
                Triple("Cast", "${cast.displayName} / ${leadActress.displayName}", leadsAvailable),
                Triple("Director", director.displayName, directorAvailable),
                Triple("Budget", CineCredits.lakh(baseBudget), baseBudget >= draft.minimumCost && financingRoom >= 0),
                Triple("Film crew", if (save.requiresOwnedCrew) "${sourcing.assignments.size}/${FilmCraft.entries.size} assigned" else "Included", !save.requiresOwnedCrew || missingCrew.isEmpty()),
                Triple("Release forecast", empireCalendarDate(estimateDay), hasStory)
            )
            val readyTiles = planningTiles.count { it.third }
            EmpirePanel(Modifier.fillMaxWidth(), accent = if (readyTiles == planningTiles.size) EmpireMint else MaterialTheme.colorScheme.primary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Planning checklist", style = MaterialTheme.typography.titleSmall)
                    Text("$readyTiles / ${planningTiles.size}", style = MaterialTheme.typography.labelLarge)
                }
                LinearProgressIndicator(progress = { readyTiles.toFloat() / planningTiles.size },
                    modifier = Modifier.fillMaxWidth().height(6.dp), color = EmpireMint)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpireMetric("Estimated cost", CineCredits.lakh(estimate.total), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    EmpireMetric("Remaining to fund", CineCredits.lakh(estimate.remaining), EmpireLilac, Modifier.weight(1f))
                }
                Text("Release forecast · ${empireCalendarDate(estimateDay)}", style = MaterialTheme.typography.labelMedium)
                if (readyTiles < planningTiles.size) Text("Review: " + planningTiles.filterNot { it.third }.joinToString { it.first },
                    style = MaterialTheme.typography.bodySmall)
            }
            planningTiles.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (label, summary, ready) ->
                        Button(
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 1.dp),
                            onClick = {
                                if (label == "Film crew" && save.requiresOwnedCrew && hasStory) openDraftSourcing()
                                else planningSection = label
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 76.dp).testTag("planning-tile-$label"),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                Text(summary, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                                Text(if (ready) "Ready" else "Review", color = if (ready) EmpireMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            if (planningSection == "Story") EmpirePlanningWindow("Story and genre", { planningSection = null }) {
            Text("Story · required", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = originalSelected, onClick = {
                    originalSelected = true
                    selectedScript = null
                }, label = { Text("Write your own premise") })
                (listOfNotNull(script) + ownedScripts.filterNot { it == script }.take(4)).forEach { owned ->
                    FilterChip(selected = owned == script, onClick = { chooseScript(owned) },
                        enabled = save.activeAdaptation(owned) == null, label = { Text(owned.title) })
                }
            }
            if (originalSelected) {
                Text("Enter your own movie idea. No story rights purchase is needed. This option does not hire a writer or develop a separate script.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(originalPremise, { originalPremise = it.take(240) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Story premise") }, maxLines = 3)
            }
            script?.let {
                Text(it.premise)
                c.difficulty.planningRating(it.scriptQuality)?.let { rating -> Text("Script · $rating") }
            }
            Button(onClick = { showScripts = true }, elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)) { Text("Buy existing script") }
            Text("Genre · ${empireCalendarDate(estimateDay)} forecast", style = MaterialTheme.typography.titleSmall)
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmpireMetric("Demand today", "${signal.demandToday}%", EmpireMint, Modifier.weight(1f).testTag("genre-demand-today"))
                EmpireMetric("Rival studios", "${signal.rivalsFocused}", EmpireLilac, Modifier.weight(1f).testTag("genre-rival-count"))
            }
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
            }
            val leadQuoteFor: (Talent) -> Int = { save.marketCost(save.leadRemuneration(it).total,save.gameDay) }
            if (planningSection == "Cast") EmpirePlanningWindow("Cast", { planningSection = null }) {
            Text("Lead actor", style = MaterialTheme.typography.titleMedium)
            EmpireCastingCards(castRoster.filter { it.role == LeadRole.ACTOR }, cast, Talent::profile, ::selectLead,
                Modifier.testTag("lead-cast-roster"), save.slots::bookedProduction, save.gameDay, leadQuoteFor) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = cast.profile() }) { Text(cast.displayName) }
                OutlinedButton(onClick = { searchedRole = LeadRole.ACTOR; searchCast = true }) { Text("Find lead talent") }
            }
            Text("Lead actress")
            EmpireCastingCards(castRoster.filter { it.role == LeadRole.ACTRESS }, leadActress, Talent::profile, ::selectLead,
                Modifier.testTag("lead-actress-roster"), save.slots::bookedProduction, save.gameDay, leadQuoteFor) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = leadActress.profile() }) { Text(leadActress.displayName) }
                OutlinedButton(onClick = { searchedRole = LeadRole.ACTRESS; searchCast = true }) { Text("Find lead actress") }
            }
            if (searchCast) {
                EmpireRosterPicker(
                    title = searchedRole?.label ?: "Lead talent",
                    entries = generation.performers.filter { save.talentRoster.canBrowse(it) &&
                        (searchedRole == null || it.role == searchedRole) }.map { talent ->
                        RosterPickerEntry(talent, talent.profile(), talent.requiredFilms,
                            save.slots.bookedProduction(talent)?.production?.plan?.title)
                    },
                    selected = if (searchedRole == LeadRole.ACTRESS) leadActress else cast,
                    completedFilms = c.completed,
                    onSelect = { selectLead(it); searchCast = false },
                    onDismiss = { searchCast = false },
                    scoutingLeads = generation.performers.count { !save.talentRoster.canBrowse(it) },
                    difficulty = c.difficulty,
                    quoteFor = leadQuoteFor,
                    visible = selectedCelebrity == null,
                    onProfile = { selectedCelebrity = it }
                )
            }
            script?.let {
                Text("Lead role: ${it.lead}")
                listOf(cast, leadActress).forEach { lead ->
                    c.difficulty.castingFit(it.suitability(lead))?.let { fit -> Text("${lead.displayName} · $fit") }
                }
            }
            if (script != null || premise != null) {
                script?.detail?.let { Text(it.brief) }
                val supportingFeePool = (budget.toIntOrNull() ?: 0) - leadFee - actressFee - directorFee - testCost - 60
                EmpireSupportingCastPicker(
                    activeSupporting, setOf(cast, leadActress), genre, script, save.talentRoster, generation, save.slots, c,
                    director, supportingFeePool, onProfile = { selectedCelebrity = it }, quote = save::quoteSupportingCast, profileOpen = selectedCelebrity != null
                ) { supportingSelection = it }
                FilterChip(selected = chemistryTest, onClick = { chemistryTest = !chemistryTest },
                    label = { Text("Test lead chemistry · ${CineCredits.lakh(CHEMISTRY_TEST_COST)}") })
                if (chemistryTest) {
                    val chemistry = castChemistry(cast, leadActress, genre, script)
                    if (c.difficulty != EconomicDifficulty.EXPERT) Text(
                        if (c.difficulty == EconomicDifficulty.ACCESSIBLE) "${chemistry.label} · Rehearsal adds 1 quality point"
                        else "${chemistry.label} · Rehearsal may help"
                    ) else Text("Screen test and rehearsal booked in the estimate.")
                }
            }
            }
            if (planningSection == "Director") EmpirePlanningWindow("Director", { planningSection = null }) {
            Text("Director", style = MaterialTheme.typography.titleMedium)
            EmpireCastingCards(directorRoster, director, Director::profile, { director = it },
                booking = save.slots::bookedProduction, gameDay = save.gameDay,
                quoteFor = creativeControl::directorFee) { selectedCelebrity = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectedCelebrity = director.profile() }) { Text(director.displayName) }
                OutlinedButton(onClick = { searchDirectors = true }) { Text("Find a director") }
            }
            if (searchDirectors) {
                EmpireRosterPicker(
                    title = "Directors",
                    entries = generation.directors.map { person ->
                        RosterPickerEntry(person, person.profile(), person.requiredFilms,
                            save.slots.bookedProduction(person)?.production?.plan?.title)
                    },
                    selected = director,
                    completedFilms = c.completed,
                    onSelect = { director = it; searchDirectors = false },
                    onDismiss = { searchDirectors = false },
                    difficulty = c.difficulty,
                    quoteFor = creativeControl::directorFee,
                    visible = selectedCelebrity == null,
                    onProfile = { selectedCelebrity = it }
                )
            }
            DirectorCreativeControlPicker(creativeControl, director, genre, c.difficulty) { creativeControl = it }
            }
            castConflicts.forEach { (actor, booking) -> Text("${actor.displayName} is assigned to ${booking.production.plan.title}.") }
            directorConflict?.let { Text("${director.displayName} is assigned to ${it.production.plan.title}.") }
            if (planningSection == "Budget") EmpirePlanningWindow("Budget", { planningSection = null }) {
            EmpireBudgetPlanner(estimate, draft, financingRoom, releaseCrewCost(sourcing.assignments, sourcing.fees),
                onBudget = { budget = it }, draftBudget = budget,
                completeQuote = !save.requiresOwnedCrew || missingCrew.isEmpty(),
                onOptimize = if (save.requiresOwnedCrew && hasStory) ::openDraftSourcing else null,
                onAdoptEstimate = if (estimate.total <= Int.MAX_VALUE) { { budget = estimate.total.toString() } } else null,
                forecast = if (hasStory && (missingCrew.isEmpty() || !save.requiresOwnedCrew)) {
                    remember(save, draft, script, sourcing, estimateDay) {
                        save.previewTheatricalRevenue(
                            Production(draft, false, 0, script = script, craftFees = sourcing.fees), sourcing.assignments, estimateDay)
                    }
                } else null,
            )
            }
            if (planningSection == "Film crew") EmpirePlanningWindow("Film crew", { planningSection = null }) {
                Text(if (!save.requiresOwnedCrew) "Crew is included in this career mode." else "Choose a story before planning the crew.")
            }
            if (planningSection == "Release forecast") EmpirePlanningWindow("Release forecast", { planningSection = null }) {
                Text("Estimated premiere: ${empireCalendarDate(estimateDay)}")
                Text("The release date is booked during production. This forecast may change with delays.")
            }
            if (save.requiresOwnedCrew) {
                if (showDraftSourcing) {
                    EmpireCraftSourcing(CraftStage.PRE_PRODUCTION, sourcing, sourcingBudget, baseBudget, draftMarket,
                        difficulty = c.difficulty,
                        production = Production(draft, false, c.seed, script = script, originalPremise = premise),
                        onAssign = { roles, source ->
                            sourcing.assign(CraftStage.PRE_PRODUCTION, roles, source, sourcingBudget, draftMarket)?.let { sourcing = it }
                        },
                        onApplyPlan = { sourcing = it },
                        onDismiss = { showDraftSourcing = false },
                        planningBudget = planningBudget)
                }
            }
            val greenlightBlock = when {
                save.rentalBlockedUntil() != null -> "Studio assets are rented until ${empireCalendarDate(save.rentalBlockedUntil()!!)}. Prepare your movie now and start after the booking ends."
                title.isBlank() -> "Give your movie a name."
                script == null && premise == null -> "Pick a story or write one sentence about your movie."
                cast !in castRoster || leadActress !in castRoster ->
                    "Choose lead actors who are available for this production."
                activeSupporting.any { (role, talent) ->
                    !generation.canCastSupporting(role, talent) || !save.talentRoster.isAvailable(talent, c.completed)
                } -> "Choose available supporting cast. Retired performers can only take eligible special appearances."
                director !in directorRoster -> "Choose a director who can work with your studio."
                castConflicts.isNotEmpty() || directorConflict != null ->
                    "Choose people who aren’t booked on another movie."
                baseBudget < draft.minimumCost -> "Set a target of at least ${CineCredits.lakh(draft.minimumCost)} for the booked cast and core operations."
                save.requiresOwnedCrew && missingCrew.isNotEmpty() ->
                    "${missingCrew.size} crew assignments are missing. Open Plan film crew to see which jobs need people."
                financingRoom < 0 -> "The studio cannot fund the remaining payments after other commitments. Review crew savings or change the cast."
                else -> null
            }
            if (greenlightBlock != null) {
                EmpirePanel(accent = EmpireMint) {
                    Text("Before you start", style = MaterialTheme.typography.titleSmall)
                    Text(greenlightBlock)
                }
            }
            val remaining = baseBudget.toLong() - estimate.total
            val projected = save.projectedCashAtPremiere(estimateDay, estimate.remaining)
            if (projected < 0) Text("Projected cash after premiere and scheduled bills: ${CineCredits.lakh(projected)}. Review crew or cast costs.")
            var confirmOverrun by remember(draft, sourcing) { mutableStateOf(false) }
            fun startProduction(approved: FilmPlan = draft) {
                val updated = save.greenlight(approved, script, premise, estimateDay, sourcing)
                if (updated == null) {
                    error = "Review story rights, bookings, and available funds before greenlight."
                } else if (store.write(updated)) {
                    save = updated
                    pending = updated.pending
                    clockSpeed = 1
                    error = ""
                    showCinematicCue(EmpireCinematicCue.GREENLIGHT)
                    selectedScript = null
                    originalSelected = false
                    originalPremise = ""
                    supportingSelection = emptyMap()
                    secondaryGenres = emptyList()
                } else error = "Save failed."
            }
            Box(Modifier.bringIntoViewRequester(startAnchor)) {
                EmpireGreenlightAction(enabled = greenlightBlock == null,
                    onClick = { if (remaining < 0) confirmOverrun = true else startProduction() })
            }
            if (confirmOverrun) AlertDialog(
                onDismissRequest = { confirmOverrun = false },
                title = { Text("Start over budget?") },
                text = { Text("Estimated total ${CineCredits.lakh(estimate.total)}. ${CineCredits.lakh(estimate.remaining)} remains to fund, and ${CineCredits.lakh(estimate.paidRights)} was paid. Starting approves this total as the revised target. You can review crew savings first.") },
                confirmButton = {
                    Button(enabled = estimate.total <= Int.MAX_VALUE, onClick = {
                        confirmOverrun = false
                        startProduction(draft.copy(budget = estimate.total.toInt()))
                    }) { Text("Start anyway") }
                },
                dismissButton = { TextButton(onClick = { confirmOverrun = false }) { Text("Review budget") } },
            )

        }
        }
            if (showScripts) StoryMarketplaceDialog(
                day = save.gameDay, marketEconomy = save.marketEconomy,
                difficulty = c.difficulty,
                library = save.storyLibrary,
                activeAdaptation = save::activeAdaptation,
                adaptations = save.adaptationCounts(),
                spendableCash = studioSpendingCash,
                error = error,
                onBuy = { script ->
                    val updated = save.acquireStory(script, studioSpendingCash)
                    if (updated != null) {
                        if (store.write(updated, reason = "Story rights · ${script.title}")) {
                            save = updated
                            error = ""
                        } else error = "Save failed."
                    }
                },
                onSell = { script ->
                    val updated = save.sellStory(script)
                    if (updated != null) {
                        if (store.write(updated, reason = "Story resale · ${script.title}")) {
                            if (selectedScript == script) selectedScript = null
                            save = updated
                            error = ""
                        } else error = "Save failed."
                    }
                },
                onUse = if (pending == null) ::chooseScript else null,
                onDismiss = { showScripts = false },
            )
        if (tab == "Market") {
            EmpireMarketDashboard(save.gameDay, c, save.history, save.releaseDay) { tab = "Produce" }
            OutlinedButton(onClick = { showScripts = true }) { Text("Story rights") }
            var archive by remember { mutableStateOf<String?>(null) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { archive = "Performers" }) { Text("Past actors and actresses") }
                OutlinedButton(onClick = { archive = "Directors" }) { Text("Past directors") }
            }
            fun openArchiveProfile(profile: CelebrityProfile) {
                archive = null
                selectedCelebrity = profile
            }
            val year = careerYear(save.gameDay)
            if (archive == "Performers") {
                EmpireRosterPicker(
                    title = "Past actors and actresses",
                    entries = Talent.entries.filter { it.debutYear <= year && it !in generation.performers }.map {
                        val status = save.careerStatus(it)
                        RosterPickerEntry(it, it.profile(), 0, details = if (status == TalentCareerStage.RETIRED)
                            "Retired · View career" else "Outside active roster · View career")
                    },
                    selected = null, completedFilms = c.completed,
                    onSelect = { openArchiveProfile(it.profile()) }, onDismiss = { archive = null },
                )
            } else if (archive == "Directors") {
                EmpireRosterPicker(
                    title = "Past directors",
                    entries = Director.entries.filter { it.debutYear <= year && it !in generation.directors }.map {
                        val status = save.careerStatus(it)
                        RosterPickerEntry(it, it.profile(), 0, details = if (status == TalentCareerStage.RETIRED)
                            "Retired · View career" else "Outside active roster · View career")
                    },
                    selected = null, completedFilms = c.completed,
                    onSelect = { openArchiveProfile(it.profile()) }, onDismiss = { archive = null },
                )
            }
            Text("Talent scouting", style = MaterialTheme.typography.titleLarge)
            val roster = save.talentRoster
            val prospect = roster.prospect(save.rosterSeed, save.gameDay, c.completed)
            val scoutingCash = studioSpendingCash
            if (prospect == null) {
                val nextUnlock = roster.nextScoutingUnlock(c.completed)
                Text(if (nextUnlock == null) "All scouting prospects are available for casting."
                    else "More scouting prospects open after $nextUnlock released films.")
            }
            else if (save.gameDay < roster.nextScoutingDay) Text("Next scouting session opens ${empireCalendarDate(roster.nextScoutingDay)}.")
            else {
                Text("${prospect.displayName} • Skill ${prospect.skill} • Audience appeal ${prospect.appeal}")
                Text("Casting fee ${CineCredits.lakh(prospect.fee)}. Scouting adds this person to your casting roster.")
                Button(enabled = scoutingCash >= TalentRoster.SCOUT_COST, onClick = {
                    val updatedRoster = save.talentRoster.discover(prospect, save.rosterSeed, save.gameDay, scoutingCash, save.career.completed)
                    if (updatedRoster != null) {
                        val updated = save.copy(
                            career = save.career.copy(cash = save.career.cash - TalentRoster.SCOUT_COST),
                            accounts = save.accounts.record(-TalentRoster.SCOUT_COST.toLong()),
                            talentRoster = updatedRoster,
                        )
                        if (store.write(updated)) { save = updated; error = "" } else error = "Save failed."
                    }
                }) { Text("Scout ${prospect.displayName} • ${CineCredits.lakh(TalentRoster.SCOUT_COST)}") }
            }
        }
        if (tab == "Assets" && productionBooked) {
            Text(if (fundingRecovery) "Sell an eligible asset or borrow against a facility to fund production."
                else "Finish current productions to change studio assets.")
        }
        if (tab == "Assets" && (!productionBooked || fundingRecovery)) {
        Text("Theater business", style = MaterialTheme.typography.titleLarge)
        EmpireSection("Theater occupancy", "Occupancy estimates the share of seats filled. At 60%, a 100-seat screening sells about 60 tickets. The studio only receives its contracted share.")
        if (save.theaters.isNotEmpty()) {
            val open = save.theaters.count { it.operating(save.gameDay) }
            val available = StudioExhibition.availableScreens(save.gameDay, save.theaters, save.history, false)
            EmpirePanel(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth()) {
                    EmpireMetric("Open screens", "$open", EmpireLilac, Modifier.weight(1f))
                    EmpireMetric("Available for premiere", "$available", EmpireMint, Modifier.weight(1f))
                }
                LinearProgressIndicator(progress = { if (open == 0) 0f else (available.toFloat() / open).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(), color = EmpireMint)
            }
        }
        save.theaters.forEach { t ->
            EmpirePanel(Modifier.fillMaxWidth()) {
            Text(t.id, style = MaterialTheme.typography.titleMedium)
            Text(performanceLabel(t.acquisition.name), style = MaterialTheme.typography.labelMedium)
            Text(if (t.operating(save.gameDay)) "Open" else "Opens ${empireCalendarDate(t.openingDay)}",
                color = if (t.operating(save.gameDay)) EmpireMint else MaterialTheme.colorScheme.primary)
            Text("Exit value · ${CineCredits.lakh(save.marketCost(StudioEvents.resale(t),save.gameDay))}", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick={
                val updated=save.copy(theaters=save.theaters.filterNot { it.id==t.id },career=c.copy(cash=Math.addExact(c.cash,save.marketCost(StudioEvents.resale(t),save.gameDay))))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("Sell / exit • ${CineCredits.lakh(save.marketCost(StudioEvents.resale(t),save.gameDay))}") }
            }
        }
        TheaterAcquisition.values().forEach { mode ->
            OutlinedButton(enabled = !productionBooked && studioSpendingCash >= save.marketCost(mode.upfront,save.gameDay),onClick={
                val theater=StudioTheater("Cinema ${java.util.UUID.randomUUID().toString().take(8)}",mode,save.gameDay+mode.buildDays)
                val updated=save.copy(theaters=save.theaters+theater,career=c.copy(cash=c.cash-save.marketCost(mode.upfront,save.gameDay)))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("${mode.name} theater • ${CineCredits.lakh(save.marketCost(mode.upfront,save.gameDay))}") }
        }
        Text("Celebrity relationships", style = MaterialTheme.typography.titleLarge)
        EmpireRosterPages(castRoster) { talent ->
            TextButton(onClick = { selectedCelebrity = talent.profile() }) { Text(talent.displayName) }
            OutlinedButton(enabled=studioSpendingCash>=5,onClick={
                val updated=save.copy(relationships=save.relationships.gift(talent.name,5),career=c.copy(cash=c.cash-5))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("Gift ${talent.displayName} • 5K CC • Trust ${save.relationships.score(talent.name)}") }
        }
        Text("Asset marketplace", style = MaterialTheme.typography.titleLarge)
        val year = empireCalendarYear(save.gameDay)
        val discovered = setOf("digital4k","largeformat","ledstage") + save.research +
            EmpireTechnologyRoadmap.variants.filter { it.generation.year == 2026 }.map { it.technology.id }
        val industry = IndustryTechnology(year, discovered)
        Text("Industry year: $year")
        var category by remember { mutableStateOf("camera") }
        var page by remember(category) { mutableIntStateOf(0) }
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
        var rentalsOpen by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { clockSpeed = 0; rentalsOpen = true }) { Text("Rental business") }
        if (rentalsOpen) {
            var selectedId by remember { mutableStateOf<String?>(null) }
            var rentalDays by remember { mutableIntStateOf(30) }
            val assets = economy.assets.filter { it.owner == "player" }
            val selected = assets.firstOrNull { it.id == selectedId }
            val quotedState = save
            val quote = selected?.let { economy.rentalQuote(it, quotedState.gameDay, rentalDays) }
            val idle = pending == null && save.slots.movies.isEmpty()
            AlertDialog(onDismissRequest = { rentalsOpen = false }, title = { Text("Rental business") },
                text = {
                    Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Business manager · Review equipment bookings")
                        if (assets.isEmpty()) Text("Buy a studio asset to receive rental offers.")
                        assets.forEach { asset ->
                            val name = EmpireAssetCatalog.allTechnologies.first { it.id == asset.technologyId }.name
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Switch(checked = asset.autoRental, onCheckedChange = { enabled ->
                                    transact { economy.copy(assets = economy.assets.map { if (it.id == asset.id) it.copy(autoRental = enabled) else it }) }
                                })
                                Text("Auto-rent $name")
                            }
                            if (asset.renter != null) {
                                Text("$name · ${asset.renter} until ${empireCalendarDate(asset.bookedUntil)}")
                            } else if (asset.debt == 0) {
                                FilterChip(selected = selectedId == asset.id, onClick = { selectedId = asset.id },
                                    label = { Text("$name · available") })
                            } else Text("$name · used as loan security")
                        }
                        if (selected != null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(10, 20, 30).forEach { days ->
                                    FilterChip(selected = days == rentalDays, onClick = { rentalDays = days },
                                        label = { Text("$days days") })
                                }
                            }
                            if (quote == null) Text("No rival can fund these terms today.")
                            else {
                                Text("${quote.renter} offers ${CineCredits.lakh(quote.fee)} up front.")
                                Text("${empireCalendarDate(quote.startDay)} to ${empireCalendarDate(quote.endDay)}")
                                Text("Regular maintenance continues while the asset is booked.")
                            }
                        }
                        if (!idle) Text("Finish or cancel your productions before making a new rental booking.")
                    }
                }, confirmButton = {
                    Button(enabled = quote != null && idle, onClick = {
                        if (quote != null && idle && selectedId == selected.id && save === quotedState) {
                            selectedId = null
                            transact(rental = true) {
                                economy.rent(selected.id, quote.renter, quote.startDay, quote.days, quote.fee)
                            }
                        }
                    }) { Text("Accept booking") }
                }, dismissButton = { TextButton(onClick = { rentalsOpen = false }) { Text("Close") } })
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
            Text(v.technology.name + " • Research ${CineCredits.lakh(cost)}")
            Button(enabled = !productionBooked && qualified && c.cash >= cost, onClick = {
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
                    Text("Reserve ${CineCredits.lakh(technology.price)} • Rival bids are hidden")
                    OutlinedTextField(bidText,{ bidText = it.filter(Char::isDigit).take(8) },label = { Text("Your bid (K CC)") })
                } },
                confirmButton = { Button(enabled = amount in technology.price..c.cash && !productionBooked,
                    onClick = {
                        val bids = bidders.drop(1).mapNotNull { EmpireAssetCompetition.rivalBid(economy,asset,it,industry) } + AssetBid("player",amount)
                        val result = EmpireAssetCompetition.settle(economy,asset.id,bidders,bids,industry,technology.price)
                        transact { result.economy }
                        error = result.winner?.let { "Auction winner: ${it.studio} • ${CineCredits.lakh(it.amount)}" } ?: "No qualifying bids"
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
                Text(t.name, style = MaterialTheme.typography.titleMedium)
                PackArtworkPreview("asset:" + t.id, t.name)
                Text("${CineCredits.lakh(t.price)}", style = MaterialTheme.typography.headlineSmall)
                Text(when {
                    !eligible -> "Locked · Requirements below"
                    available.isEmpty() -> "Out of stock"
                    else -> "${available.size} available"
                }, color = if (eligible && available.isNotEmpty()) EmpireMint else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium)
                Text("Annual maintenance ${t.maintenancePercent}% · Depreciation ${t.annualDepreciationPercent}%",
                    style = MaterialTheme.typography.bodySmall)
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
        var recoveryAsset by remember { mutableStateOf<String?>(null) }
        val recoveryIdle = pending == null && save.slots.movies.isEmpty()
        val recoveryBidders = c.rivals.associate { it.name to eligibility }
        economy.assets.filter { it.owner == "player" && it.bookedUntil <= save.gameDay && !it.auction }.forEach { asset ->
            val name = EmpireAssetCatalog.allTechnologies.first { it.id == asset.technologyId }.name
            OutlinedButton(enabled = recoveryIdle, onClick = { clockSpeed = 0; recoveryAsset = asset.id }) {
                Text("Recovery auction · $name")
            }
        }
        recoveryAsset?.let { id ->
            val quotedState = save
            val result = if (recoveryIdle) economy.recoveryAuction(id, "player", save.gameDay,
                recoveryBidders, industry, emptySet(), c.seed) else null
            val asset = result?.assets?.firstOrNull { it.id == id }
            AlertDialog(onDismissRequest = { recoveryAsset = null }, title = { Text("Emergency asset sale") },
                text = { Column {
                    if (asset == null) Text("No eligible funded bid, or the asset is needed for production.")
                    else {
                        Text("Winning offer: ${asset.owner} · ${CineCredits.lakh(asset.value)}")
                        Text("Secured debt settled: ${CineCredits.lakh(economy.assets.first { it.id == id }.debt)}")
                        Text("Cash received: ${CineCredits.lakh(result.balances.getValue("player").toLong() - c.cash)}")
                        Text("You permanently transfer ownership if you accept.")
                    }
                } }, confirmButton = {
                    Button(enabled = result != null, onClick = {
                        if (result != null && save === quotedState) { transact { result }; recoveryAsset = null }
                    }) { Text("Accept sale") }
                }, dismissButton = { TextButton(onClick = { recoveryAsset = null }) { Text("Cancel") } })
        }
        Text("Owned assets: ${save.owned.count { it.owner == "player" }}")
        economy.assets.filter { it.owner == "player" }.forEach { a ->
            EmpirePanel(Modifier.fillMaxWidth(), accent = if (a.debt > 0) EmpireCoral else EmpireMint) {
            Text(EmpireAssetCatalog.allTechnologies.first { it.id == a.technologyId }.name, style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmpireMetric("Asset value", "${CineCredits.lakh(a.value)}", EmpireLilac, Modifier.weight(1f))
                EmpireMetric("Secured debt", "${CineCredits.lakh(a.debt)}", if (a.debt > 0) EmpireCoral else EmpireMint, Modifier.weight(1f))
            }
            Text(when {
                a.auction -> "In auction"
                a.renter != null -> "Rented out"
                a.debt > 0 -> "Used as loan security"
                else -> "No active rental"
            }, color = if (a.debt > 0 || a.auction) EmpireCoral else EmpireMint, style = MaterialTheme.typography.labelMedium)
            Text("Auto-rental · ${if (a.autoRental) "On" else "Off"}", style = MaterialTheme.typography.bodySmall)
            DeadlineAnchor(deadlineJump?.takeIf { it.key == "booking:${a.id}" }) { deadlineJump = null }
            if (a.renter != null) { Text("Booked by ${a.renter} until ${empireCalendarDate(a.bookedUntil)}") }
            else if (a.debt == 0) {
                OutlinedButton(onClick = { clockSpeed = 0; rentalsOpen = true }) { Text("Review rental terms") }
                Button(enabled = a.value >= 2, onClick = {
                    transact { economy.mortgage(a.id,"player",a.value/2) }
                }) { Text("Borrow ${CineCredits.lakh(a.value/2)}") }
                Button(onClick = {
                    // Dealer buyback at a discount; returned stock is available for repurchase.
                    transact { economy.copy(assets = economy.assets.map { if (it.id == a.id) it.copy(owner = null) else it },
                        balances = economy.balances + ("player" to (c.cash + a.value*70/100))) }
                }) { Text("Sell to dealer ${CineCredits.lakh(a.value*70/100)}") }
            } else {
                Button(enabled = pending == null && save.slots.movies.isEmpty() && c.cash >= a.debt, onClick = {
                    transact { economy.repay(a.id,"player",a.debt) }
                }) { Text("Repay principal ${CineCredits.lakh(a.debt)}") }
            }
            }
        }
        }
        if (tab == "Career") {
            EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
                Text("Movie portfolio", style = MaterialTheme.typography.headlineSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmpireMetric("In production", "${save.slots.movies.size + if (pending != null) 1 else 0}", EmpireLilac, Modifier.weight(1f))
                    EmpireMetric("Released", "${save.history.size}", EmpireMint, Modifier.weight(1f))
                }
                var showProjects by remember { mutableStateOf(false) }
                if (pending != null || save.slots.movies.isNotEmpty()) {
                    OutlinedButton(onClick = { showProjects = !showProjects }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showProjects) "Hide active projects" else "Show active projects")
                    }
                    if (showProjects) {
                        pending?.let { movie ->
                            EmpirePortfolioProject(movie, save.stage, save.stageReadyDay, save.releaseDay, save.gameDay, false)
                        }
                        save.slots.movies.forEach { slot ->
                            EmpirePortfolioProject(slot.production, slot.stage, slot.stageReadyDay, slot.releaseDay, save.gameDay, true)
                        }
                    }
                }
                Button(onClick = { tab = "Produce" }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (pending != null || save.slots.movies.isNotEmpty()) "Manage productions" else "Plan new movie")
                }
            }
            EmpireMovieLibrary(
                history = save.history,
                pendingPayments = save.streamingPayments,
                gameDay = save.gameDay,
                deadline = deadlineJump?.takeIf { it.destination == DeadlineDestination.LIBRARY },
                onDeadlineReached = { deadlineJump = null },
                availableCash = studioSpendingCash,
                difficulty = c.difficulty,
                onDistribution = { index, action ->
                    save.manageDistribution(index, action, studioSpendingCash)?.let { updated ->
                        val reason = if (action == DistributionAction.PROMOTE) "Theatrical promotion" else "Screen allocation"
                        if (store.write(updated, reason = reason)) save = updated else error = "Save failed."
                    }
                },
            ) { index, film ->
                val openRound = PostReleaseStreaming.openRound(film, save.gameDay)
                if (openRound != null) {
                    val market = PostReleaseStreaming.offers(film, film.actualReleaseDay, save.gameDay, false, save.relationships, save.career.credibility)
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
                        EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireMint) {
                        Text(offer.buyer, style = MaterialTheme.typography.titleMedium)
                        Text("${CineCredits.lakh(offer.guaranteedLakh)}", color = EmpireMint, style = MaterialTheme.typography.headlineSmall)
                        Text("Guaranteed offer", style = MaterialTheme.typography.labelMedium)
                        negotiation.expiresDay?.let { Text("Expires ${empireCalendarDate(it)}", style = MaterialTheme.typography.labelSmall) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick={ reviseOffer(PostReleaseStreaming.counter(negotiation,film,save.career.credibility,offers.count { it.status==DealStatus.OPEN }-1,save.gameDay-film.actualReleaseDay)) }) { Text("Counter +20%") }
                            TextButton(onClick={ reviseOffer(negotiation.copy(status=DealStatus.WALKED_AWAY)) }) { Text("Reject") }
                        }
                        Button(modifier = Modifier.fillMaxWidth(), onClick = {
                            if (canUseOffer()) save.acceptPostReleaseOtt(index, film, offer)?.let { updated ->
                                if (store.write(updated, reason = "OTT rights · ${film.title}")) {
                                    save = updated
                                    showCinematicCue(EmpireCinematicCue.OTT)
                                } else error = "Save failed."
                            }
                        }) { Text("Sell OTT: ${offer.buyer} • ${CineCredits.lakh(offer.guaranteedLakh)}") }
                        }
                    }
                }
            }
            Text("Upcoming streaming payments", style = MaterialTheme.typography.titleMedium)
            if (save.streamingPayments.isEmpty()) Text("No outstanding streaming payments")
            save.streamingPayments.sortedBy { it.dueDay }.forEach {
                Text("${it.film} • ${it.buyer} • ${CineCredits.lakh(it.amount)} • ${empireCalendarDate(it.dueDay)}")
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
                canInvest = save::canInvestInCraft,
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
                onAutoRental = { role, kind, enabled ->
                    val updated = save.copy(craftAssets = save.craftAssets.withAutoRental(role, kind, enabled))
                    if (!store.write(updated, reason = "Craft rental preference")) false
                    else { save = updated; true }
                },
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
                onDismiss = { showCraftStaff = false; campusBuilding = null; campusCraft = null },
                initialBuilding = campusBuilding,
                initialCraft = campusCraft,
                activeCrafts = if (pending == null) emptySet() else FilmCraft.entries.filter {
                    it.stage.ordinal == save.stage && save.craftAssets.level(it, CraftAssetKind.FACILITY) != null &&
                        save.crafts[it] == CraftInvestment.IN_HOUSE
                }.toSet(),
            )
        }
        if (tab == "Career" && (pending != null || save.slots.movies.isNotEmpty())) { Text("Finish or cancel all productions before changing studio finances or staff.") }
        if (tab == "Career" && pending == null && save.slots.movies.isEmpty()) {
        Text("Department managers",style=MaterialTheme.typography.titleLarge)
        if(c.completed<5) Text("Managers unlock after five films.")
        else Department.values().forEach { department ->
            val manager=save.managers.firstOrNull { it.department==department }
            if(manager==null) Button(enabled=pending==null && studioSpendingCash>=20,onClick={
                val updated=save.copy(career=c.copy(cash=c.cash-20),managers=save.managers+StudioManager(department.name,department,75,80,5))
                if(store.write(updated)) save=updated else error="Save failed."
            }) { Text("Hire ${department.name} • 20K CC") }
            else Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Text("${department.name} • Skill ${manager.skill} • ${CineCredits.lakh(manager.salary)}/month",modifier=Modifier.weight(1f))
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
        Text("Studio financing",style=MaterialTheme.typography.titleLarge)
        Text("Outstanding: ${CineCredits.lakh(save.loans.sumOf { it.outstanding })} • Unpaid interest: ${CineCredits.lakh(save.overdue)}")
        save.loans.forEach { loan ->
            Text("${CineCredits.lakh(loan.outstanding)} • ${loan.annualRateBps/100.0}% APR • ${loan.monthsRemaining} months")
            val ledger = FinanceLedger(c.cash, save.loans, save.overdue)
            var extensionOpen by remember(loan.id) { mutableStateOf(false) }
            val offers = listOf(6, 12, 24).mapNotNull { months ->
                ledger.restructure(loan.id, months)?.let { months to it }
            }
            OutlinedButton(enabled = offers.isNotEmpty(), onClick = { extensionOpen = true }) { Text("Reduce monthly payment") }
            if (extensionOpen) AlertDialog(
                onDismissRequest = { extensionOpen = false },
                title = { Text("Extend bank loan") },
                text = { Column {
                    Text("Current next bank bill: ${CineCredits.lakh(ledger.nextPaymentDue())}")
                    Text("Interest rises by 2 percentage points. Total interest may increase. Existing overdue bills remain due.")
                    offers.forEach { (months, revised) ->
                        TextButton(onClick = {
                            val updated = save.copy(loans = revised.loans)
                            if (store.write(updated, reason = "Loan restructuring")) {
                                save = updated
                                extensionOpen = false
                            } else error = "Save failed."
                        }) { Text("+$months months · Next bank bill ${CineCredits.lakh(revised.nextPaymentDue())}") }
                    }
                } },
                confirmButton = { TextButton(onClick = { extensionOpen = false }) { Text("Cancel") } }
            )
        }
        if(c.completed>=3) Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf(50,100,250).forEach { amount ->
                Button(enabled=pending==null && c.credibility>=40 && amount<=c.cash.toLong()*c.credibility/100-save.loans.sumOf { it.outstanding.toLong() },onClick={
                    val ledger=FinanceLedger(c.cash,save.loans,save.overdue).borrow(java.util.UUID.randomUUID().toString(),amount,12,c.credibility,c.difficulty)
                    val updated=save.copy(career=c.copy(cash=ledger.cash),loans=ledger.loans)
                    if (store.write(updated, reason = "Bank loan")) {
                        save = updated
                        showCinematicCue(EmpireCinematicCue.LOAN)
                    } else error = "Save failed."
                }) { Text("${CineCredits.lakh(amount)}") }
            }
        }
        DeadlineAnchor(deadlineJump?.takeIf { it.destination == DeadlineDestination.CONTRACTS }) { deadlineJump = null }
        Text("Talent agreements", style = MaterialTheme.typography.titleLarge)
        if (c.completed < 5) Text("Multi-film agreements unlock after five films.")
        else {
            EmpireRosterPages(castRoster) { talent ->
                val existing = save.contracts.firstOrNull { it.talent == talent.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay }
                if (existing != null) {
                    Text("${talent.displayName} · ${existing.remainingFilms} films left · ${CineCredits.lakh(existing.fee)} per film")
                } else {
                    val signingFee = talent.fee / 2
                    val feePerFilm = talent.fee * 80 / 100
                    Button(enabled = studioSpendingCash >= signingFee, onClick = {
                        val before = save
                        val updated = before.signMultiFilmAgreement(talent, java.util.UUID.randomUUID().toString())
                        if (updated == null) error = "Check studio bills and talent availability before signing."
                        else if (store.writeFinancialTransition(before, updated,
                            listOf("Talent signing fee · ${talent.displayName}" to -signingFee.toLong()))) {
                            save = updated
                            error = ""
                        } else error = "Save failed."
                    }) { Text("Sign ${talent.displayName} · ${CineCredits.lakh(signingFee)} now · ${CineCredits.lakh(feePerFilm)} per film") }
                }
            }
        }
        }
        if (tab == "Career") {
            EmpireGenreMastery(c.genreHits)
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
        // Compose the profile after its planning/picker dialogs so it is the topmost modal.
        selectedCelebrity?.let { profile ->
            val talent = profile.talent
            val agreement = talent?.let { actor ->
                save.contracts.firstOrNull { it.talent == actor.name && it.remainingFilms > 0 && it.expiresDay > save.gameDay }
            }
            val roleFees = if (talent == null) emptyList() else buildList {
                if (talent in generation.performers) {
                    val quote = save.leadRemuneration(talent)
                    add("${if (quote.comeback) "Comeback lead" else "Lead"} estimate · ${CineCredits.lakh(save.marketCost(quote.total,save.gameDay))}")
                }
                if (talent in generation.supportingPerformers) {
                    val quote = save.quoteSupportingCast(SupportingRole.SUPPORTING, talent)
                    add("${if (talent in generation.specialAppearances) "Special appearance" else "Supporting"} estimate · ${CineCredits.lakh(quote.feeLakh)}")
                }
            }
            val trust = (talent?.name ?: profile.director?.name)?.let(save.relationships::score)
            EmpireCelebrityProfile(profile, trust, agreement,
                studioFilms = profile.studioFilmography(save.history).size,
                filmography = profile.careerCredits(save.history, save.rivalFilmCredits),
                availability = save.celebrityAvailability(profile, generation), gameDay = save.gameDay,
                difficulty = save.career.difficulty,
                roleFees = roleFees,
                careerStage = talent?.let { save.careerStatus(it) }
                    ?: profile.director?.let { save.careerStatus(it) }) {
                selectedCelebrity = null
            }
        }
    }
        if (foreground) EmpireCinematicFeedback(cinematicCue, deadlineReducedMotion) {
            if (cinematicCue === it) cinematicCue = null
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
}

@Composable
private fun EmpirePlanningWindow(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(12.dp).heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClose, modifier = Modifier.testTag("planning-window-done")) { Text("Done") }
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            }
        }
    }
}
