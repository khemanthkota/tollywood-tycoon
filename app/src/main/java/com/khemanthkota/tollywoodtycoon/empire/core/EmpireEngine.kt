package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random
import kotlin.math.roundToInt

// All money is in lakh rupees. Fictional talent and simulated outcomes.
enum class Genre { ACTION, COMEDY, ROMANCE, THRILLER, DRAMA }
data class FilmPlan(val title: String, val genre: Genre, val cast: Talent,
    val director: Director, val budget: Int, val hybrid: HybridFilm? = null,
    val creativeControl: DirectorCreativeControl = DirectorCreativeControl.SHARED,
    val supportingCast: List<SupportingCastMember> = emptyList(),
    val chemistryTest: Boolean = false,
    val leadPremiumLakh: Int = 0,
    val otherLead: Talent? = null,
    val otherLeadPremiumLakh: Int = 0,
    val itemizedBudget: Boolean = false,
    val originalBudget: Int = budget,
    val pricing:Int=0,
    val operationsQuote:Int?=null,
    val ensemble: EnsembleQuote? = null,
    val indexTerms: Boolean = false,
) {
    init {
        require(supportingCast.map { it.role }.distinct().size == supportingCast.size) { "Select one performer per role." }
        require(castMembers.toSet().size == castMembers.size) { "A performer can only fill one role." }
        require(leadPremiumLakh in -(cast.fee / 2)..cast.fee)
        require(otherLead?.role != cast.role) { "Choose one lead actor and one lead actress." }
        val otherListFee = otherLead?.fee ?: 0
        require(otherLeadPremiumLakh in -(otherListFee / 2)..otherListFee)
        require(!chemistryTest || screenTestPartner != null)
    }

    val leads get() = listOfNotNull(cast, otherLead)
    val castMembers get() = leads + supportingCast.map { it.talent }
    val leadActor get() = leads.firstOrNull { it.role == LeadRole.ACTOR }
    val leadActress get() = leads.firstOrNull { it.role == LeadRole.ACTRESS }
    val primaryLeadFee get() = if (indexTerms) lock(cast.fee + leadPremiumLakh) else lock(cast.fee) + leadPremiumLakh
    val otherLeadFee get() = if (indexTerms) lock((otherLead?.fee ?: 0) + otherLeadPremiumLakh) else lock(otherLead?.fee ?: 0) + otherLeadPremiumLakh
    val screenTestPartner get() = otherLead ?: supportingCast.firstOrNull { it.role == SupportingRole.CO_LEAD }?.talent
    val supportingFees get() = supportingCast.sumOf { it.feeLakh }
    val castAppeal get() = (cast.appeal + (otherLead?.appeal ?: 0) / 4 + supportingCast.sumOf { it.role.audienceAppeal(it.talent) }).coerceAtMost(100)
    val directorFee get() = lock(creativeControl.directorFee(director))
    val chemistryTestCost get() = if (chemistryTest) lock(CHEMISTRY_TEST_COST) else 0
    val remuneration get() = primaryLeadFee + otherLeadFee + supportingFees + directorFee
    val coreOperationsCost get() = if (!itemizedBudget) 60 else if(pricing==0) when(originalBudget){in 0..74->8;in 75..199->20;in 200..999->60;else->120} else lock(
        (operationsQuote ?: 12) + 4 * ((hybrid?.scale?.target ?: 1) - 1) + (if (ensemble == null) supportingCast.size * 2 else 0) +
        2 * ((hybrid?.genres?.size ?: 1) - 1) + (if (genre == Genre.ACTION || genre == Genre.THRILLER) 3 else 0))
    val minimumCost get() = remuneration + chemistryTestCost + coreOperationsCost + (ensemble?.fee ?: 0)
    val chargeableBase get() = if (itemizedBudget) minimumCost else budget
}
enum class EconomicDifficulty(
    val label: String,
    val openingCash: Int,
    val boxOfficeSharePercent: Int,
    val loanRateAdjustmentBps: Int
) {
    ACCESSIBLE("Accessible", 1250, 50, -250),
    STANDARD("Standard", 1000, 45, 0),
    EXPERT("Expert", 800, 40, 300);

    val newStudioCash get() = openingCash + 500

    fun loanRateBps(credibility: Int): Int = 1800 - credibility * 10 + loanRateAdjustmentBps

    companion object {
        fun fromSave(value: String): EconomicDifficulty = entries.firstOrNull { it.name == value } ?: STANDARD
    }
}
data class Career(val cash: Int = EconomicDifficulty.STANDARD.openingCash, val completed: Int = 0,
    val credibility: Int = 50, val audience: Int = 20, val seed: Int = 1, val rivals: List<RivalStudio> = EmpireMarket.initialRivals, val genreHits: Map<Genre, Int> = emptyMap(),
    val difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD) {
    companion object {
        fun newStudio(seed: Int, difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD): Career =
            Career(cash = difficulty.newStudioCash, seed = seed, difficulty = difficulty)
    }

    val unlocked get() = when {
        completed < 2 -> 1
        completed < 5 -> 2
        completed < 10 -> 3
        completed < 15 -> 4
        else -> 5
    }
}
enum class Response(val cost: Int, val quality: Int, val delay: Int) {
    REPAIR(15, 0, 3), RENT(30, 2, 1), COMPROMISE(0, -9, 0)
}
data class Production(val plan: FilmPlan, val event: Boolean, val seed: Int, val capability: CapabilityAssessment? = null, val eventLedger: EventLedger = EventLedger(), val script: StoryScript? = null, val originalPremise: String? = null, val craftFees: Map<FilmCraft, Int> = emptyMap(), val craftSuppliers: Map<FilmCraft, String> = emptyMap())
data class FilmResult(val title: String, val quality: Int, val gross: Int,
    val rights: Int, val revenue: Int, val cost: Int, val delay: Int, val actualReleaseDay: Int = -1, val ottSold: Boolean = true, val ottRound: Int = -1, val ottNegotiationJson: String = "", val genre: Genre? = null, val productionDecisions: List<EventDecision> = emptyList(), val studioIdentity: StudioIdentity = StudioIdentity(), val supportingCast: List<SupportingCastMember> = emptyList(), val performance: FilmPerformance? = null, val exhibition: ExhibitionRun? = null, val credits: FilmCredits? = null,
    val posterGenre: StoryGenre? = null, val posterStory: StoryScript? = null, val posterPremise: String? = null) {
    val profit get() = revenue - cost
}
object EmpireEngine {
    fun start(career: Career, plan: FilmPlan, economy: AssetEconomy? = null,
              studio: String = "player", startDay: Int = 0, endDay: Int = 30,
              hiredCapabilities: Map<String,Int> = emptyMap(), script: StoryScript? = null, originalPremise: String? = null): Production {
        require(plan.title.isNotBlank())
        require(career.completed >= maxOf(plan.castMembers.maxOf { it.requiredFilms }, plan.director.requiredFilms)) {
            "Complete more films to unlock the selected cast or director."
        }
        require(script == null || script.genre == plan.genre)
        require(plan.supportingCast.all { supportingCharacter(it.role, plan.genre, script) != null }) {
            "Select roles that are available for this story."
        }
        require(originalPremise == null || (script == null && originalPremise.isNotBlank() && originalPremise.length <= 240))
        require(plan.budget >= plan.minimumCost && plan.chargeableBase <= career.cash)
        val random = Random(career.seed)
        val capability = plan.hybrid?.let { film ->
            require(economy != null) { "Hybrid production requires an asset economy" }
            val director = CreativeDirector(plan.director.skill, plan.director.skill,
                plan.director.skill, setOf(film.primary))
            EmpireProductionCapabilities.assess(film,director,economy,studio,startDay,endDay,hiredCapabilities)
        }
        return Production(plan, career.completed >= 2 && random.nextInt(100) < 55, random.nextInt(), capability, script = script, originalPremise = originalPremise)
    }
    fun finish(career: Career, production: Production, response: Response? = null, crafts: Map<FilmCraft,CraftInvestment> = emptyMap()): Pair<Career, FilmResult> = finishWithRights(career, production, response, crafts, null)
    internal fun finishWithRights(career: Career, production: Production, response: Response?, crafts: Map<FilmCraft,CraftInvestment>, rightsBook: RightsBook?, forecast: ReleaseForecast? = null,
        staff: CraftStaff = CraftStaff(), craftAssets: CraftAssets = CraftAssets(), sandboxOperationQuality: Int = 0, sandboxStageQuality: Int = 0
    ): Pair<Career, FilmResult> {
        val p = production.plan
        require(p.budget >= p.minimumCost && p.chargeableBase <= career.cash)
        require(!production.event || response != null)
        require(sandboxOperationQuality in -5..5 && sandboxStageQuality in -6..6)
        val choice = if (production.event) response else null
        val assessment = EmpireProductionCrafts.assess(crafts, production.craftFees)
        val equipmentBonus = crafts.entries.sumOf { (craft, source) ->
            if (source == CraftInvestment.IN_HOUSE) craft.weight * craftAssets.bonus(craft) else 0
        } / FilmCraft.entries.sumOf { it.weight }
        val costs = production.costInvoice(crafts, choice)
        val cost = p.chargeableBase + p.lock(choice?.cost ?: 0) + production.crewCost(crafts) + production.eventLedger.totalCost
        require(cost <= career.cash)
        val rng = Random(production.seed)
        val craft = if (p.itemizedBudget) 5 else ((p.chargeableBase - p.remuneration - p.chemistryTestCost) / 12).coerceIn(0, 20)
        val leadSkill = p.otherLead?.let { p.cast.skill * .65 + it.skill * .35 } ?: p.cast.skill.toDouble()
        val baseQuality = (leadSkill * .25 + p.director.skill * .45 + craft + rng.nextInt(-12, 13) + (choice?.quality ?: 0)).roundToInt().coerceIn(0, 100)
        val adjustedQuality = (baseQuality + (production.craftQuality(crafts, assessment) - 70) * .5).roundToInt().coerceIn(0,100)
        val underlyingQuality = production.capability?.let {
            (adjustedQuality * .65 + it.qualityPotential * .35).roundToInt().coerceIn(0,100)
        } ?: adjustedQuality
        fun characterFit(talent: Talent): Int =
            production.script?.suitability(talent)?.qualityDelta ?: talent.originalGenreQuality(p.genre)
        val leadFit = characterFit(p.cast) + (p.otherLead?.let(::characterFit) ?: 0) / 2
        val ensembleFit = p.supportingCast.sumOf {
            supportingCharacter(it.role, p.genre, production.script)?.qualityAdjustment(it.talent) ?: 0
        }
        val chemistry = p.screenTestPartner?.let {
            val pair = castChemistry(p.cast, it, p.genre, production.script)
            if (p.chemistryTest) pair.rehearsedQuality else pair.quality
        } ?: 0
        val scriptQuality = if (p.itemizedBudget) production.script?.productionQualityAdjustment ?: 0 else 0
        val quality = (underlyingQuality + scriptQuality + p.creativeControl.qualityAdjustment(p.director, p.genre) +
            production.eventLedger.balancedQualityDelta + leadFit + ensembleFit + chemistry + staff.qualityBonus(crafts) + equipmentBonus + sandboxOperationQuality + sandboxStageQuality).coerceIn(0, 100)
        val genreDemand = when (p.genre) {
            Genre.ACTION -> 1.15
            Genre.COMEDY -> 1.05
            Genre.ROMANCE -> 1.0
            Genre.THRILLER -> 0.95
            Genre.DRAMA -> 0.85
        }
        val market = EmpireMarket.round(career.seed, career.rivals)
        val demand = rng.nextInt(65, 136) / 100.0 * genreDemand * market.multiplier(p.genre) * EmpireMastery.multiplier(career.genreHits[p.genre] ?: 0)
        val blendDemand = p.hybrid?.audienceAdjustment(forecast?.day ?: 0) ?: 1.0
        val opening = (30 + p.castAppeal * 2 + career.audience) * demand * blendDemand
        val surprise = ReleaseSurprises.outcome(production.seed xor 0x5A17, quality)
        val releaseFactor = forecast?.let {
            val publicScreens = (it.availableScreens - it.studioScreens).coerceIn(0, 100)
            val screenCapacity = (publicScreens.toLong() + it.studioScreens) / 100.0
            it.occupancy / (.15 + p.castAppeal * .006) * screenCapacity
        } ?: 1.0
        val gross = if (rightsBook?.directStreaming == true) 0 else (opening * (0.8 + 5 * (quality / 100.0) * (quality / 100.0)) * surprise.multiplier * releaseFactor).roundToInt()
        val rights = rightsBook?.totalRevenue(gross)?.let { Math.toIntExact(it) } ?: (p.castAppeal * 1.2 + quality * .8).roundToInt()
        val revenue = (gross * (career.difficulty.boxOfficeSharePercent / 100.0)).roundToInt() + rights
        val result = FilmResult(p.title, quality, gross, rights, revenue, cost,
            (choice?.delay ?: 0) + production.eventLedger.delayDays, genre = p.genre,
            productionDecisions = production.eventLedger.decisions,
            supportingCast = p.supportingCast,
            credits = FilmCredits(p.leadActor, p.leadActress, p.director,
                if (p.leadActor == p.cast) p.primaryLeadFee else p.leadActor?.let { p.otherLeadFee },
                if (p.leadActress == p.cast) p.primaryLeadFee else p.leadActress?.let { p.otherLeadFee },p.pricing),
            posterGenre = p.hybrid?.genres?.firstOrNull { it == StoryGenre.SCI_FI || it == StoryGenre.HISTORICAL },
            posterStory = production.script,
            posterPremise = production.originalPremise,
            performance = FilmPerformance(
                approvedBudget = p.budget,
                originalApprovedBudget = p.originalBudget,
                leadAppeal = p.cast.appeal,
                storyFit = production.script?.suitability(p.cast)?.name,
                audienceResponse = surprise.name.takeUnless { rightsBook?.directStreaming == true },
                demandPercent = (demand * 100).roundToInt().takeUnless { rightsBook?.directStreaming == true },
                screenCount = forecast?.availableScreens?.takeUnless { rightsBook?.directStreaming == true },
                occupancyPercent = forecast?.occupancy?.let { (it * 100).roundToInt() }?.takeUnless { rightsBook?.directStreaming == true },
                competingReleases = forecast?.rivals?.size?.takeUnless { rightsBook?.directStreaming == true },
                directStreaming = rightsBook?.directStreaming == true,
                studioSharePercent = career.difficulty.boxOfficeSharePercent,
                costItems = costs,
            ))
        val next = career.copy(cash = career.cash + result.profit, completed = career.completed + 1,
            credibility = (career.credibility + if (result.profit >= 0) 4 else -5).coerceIn(0, 100),
            audience = (career.audience + (quality - 60) / 5).coerceIn(0, 100), seed = rng.nextInt(), rivals = EmpireMarket.settle(career.rivals, market), genreHits = if (EmpireMastery.isHit(result)) career.genreHits + (p.genre to ((career.genreHits[p.genre] ?: 0) + 1)) else career.genreHits)
        return next to result
    }
}
