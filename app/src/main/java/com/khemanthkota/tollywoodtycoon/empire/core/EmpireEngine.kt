package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random
import kotlin.math.roundToInt

// All money is in lakh rupees. Fictional talent and simulated outcomes.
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
    /** Percent off core running costs from the studio's own workspaces, locked at greenlight. */
    val studioSaving: Int = 0,
    /** Percent off cast, director and running costs from advanced equipment, locked at greenlight. */
    val studioRebate: Int = 0,
    /** Album looks the player picked for the poster. Leads that are not listed get the best look for the genre. */
    val posterLooks: Map<Talent, PhotoLook> = emptyMap(),
    val posterStyle: PosterStyle? = null,
) {
    init {
        require(supportingCast.map { it.role }.distinct().size == supportingCast.size) { "Select one performer per role." }
        require(castMembers.toSet().size == castMembers.size) { "A performer can only fill one role." }
        require(leadPremiumLakh in -(cast.fee / 2)..cast.fee)
        require(otherLead?.role != cast.role) { "Choose one lead actor and one lead actress." }
        val otherListFee = otherLead?.fee ?: 0
        require(otherLeadPremiumLakh in -(otherListFee / 2)..otherListFee)
        require(!chemistryTest || screenTestPartner != null)
        require(studioSaving in 0..40)
        require(studioRebate in 0..MAX_STUDIO_REBATE)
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
    private val listedOperationsCost get() = if (!itemizedBudget) 60 else if(pricing==0 && operationsQuote==null) when(originalBudget){in 0..74->8;in 75..199->20;in 200..999->60;else->120} else lock(
        (operationsQuote ?: 12) + 4 * ((hybrid?.scale?.target ?: 1) - 1) + (if (ensemble == null) supportingCast.size * 2 else 0) +
        2 * ((hybrid?.genres?.size ?: 1) - 1) + (if (genre == Genre.ACTION || genre == Genre.THRILLER) 3 else 0))
    val coreOperationsCost get() = listedOperationsCost - listedOperationsCost * studioSaving / 100
    private val listedCost get() = remuneration + chemistryTestCost + coreOperationsCost + (ensemble?.fee ?: 0)
    /** Money the studio's advanced equipment saves on this film. The fees above stay at their agreed amounts. */
    val rebateAmount get() = (listedCost.toLong() * studioRebate / 100).toInt()
    val minimumCost get() = listedCost - rebateAmount
    val chargeableBase get() = if (itemizedBudget) minimumCost else budget
}
enum class Response(val cost: Int, val quality: Int, val delay: Int) {
    REPAIR(15, 0, 3), RENT(30, 2, 1), COMPROMISE(0, -9, 0)
}
data class Production(val plan: FilmPlan, val event: Boolean, val seed: Int, val capability: CapabilityAssessment? = null, val eventLedger: EventLedger = EventLedger(), val script: StoryScript? = null, val originalPremise: String? = null, val craftFees: Map<FilmCraft, Int> = emptyMap(), val craftSuppliers: Map<FilmCraft, String> = emptyMap(), val originalBrief: OriginalStoryBrief? = null) {
    init {
        require(originalBrief == null || (script == null && !originalPremise.isNullOrBlank() && originalBrief.genre == plan.genre))
    }
}
data class FilmResult(val title: String, val quality: Int, val gross: Int,
    val rights: Int, val revenue: Int, val cost: Int, val delay: Int, val actualReleaseDay: Int = -1, val ottSold: Boolean = true, val ottRound: Int = -1, val ottNegotiationJson: String = "", val genre: Genre? = null, val productionDecisions: List<EventDecision> = emptyList(), val studioIdentity: StudioIdentity = StudioIdentity(), val supportingCast: List<SupportingCastMember> = emptyList(), val performance: FilmPerformance? = null, val exhibition: ExhibitionRun? = null, val credits: FilmCredits? = null,
    val posterGenre: StoryGenre? = null, val posterStory: StoryScript? = null, val posterPremise: String? = null,
    val storyGenre: StoryGenre? = null, val posterLooks: Map<Talent, PhotoLook> = emptyMap(), val posterStyle: PosterStyle? = null) {
    val profit get() = revenue - cost
}
object EmpireEngine {
    fun start(career: Career, plan: FilmPlan, economy: AssetEconomy? = null,
              studio: String = "player", startDay: Int = 0, endDay: Int = 30,
              hiredCapabilities: Map<String,Int> = emptyMap(), script: StoryScript? = null, originalPremise: String? = null, originalBrief: OriginalStoryBrief? = null): Production {
        require(plan.title.isNotBlank())
        require(career.completed >= maxOf(plan.castMembers.maxOf { it.requiredFilms }, plan.director.requiredFilms)) {
            "Complete more films to unlock the selected cast or director."
        }
        require(script == null || script.genre == plan.genre)
        require(plan.supportingCast.all { supportingCharacter(it.role, plan.genre, script, originalBrief) != null }) {
            "Select roles that are available for this story."
        }
        require(originalPremise == null || (script == null && originalPremise.isNotBlank() && originalPremise.length <= 240))
        require(originalBrief == null || (originalPremise != null && script == null && originalBrief.genre == plan.genre))
        require(plan.budget >= plan.minimumCost && plan.chargeableBase <= career.cash)
        val random = Random(career.seed)
        val capability = plan.hybrid?.let { film ->
            require(economy != null) { "Hybrid production requires an asset economy" }
            val director = CreativeDirector(plan.director.skill, plan.director.skill,
                plan.director.skill, setOf(film.primary))
            EmpireProductionCapabilities.assess(film,director,economy,studio,startDay,endDay,hiredCapabilities)
        }
        return Production(plan, career.completed >= 2 && random.nextInt(100) < 55, random.nextInt(), capability, script = script, originalPremise = originalPremise, originalBrief = originalBrief)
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
            when (source) {
                CraftInvestment.IN_HOUSE -> craft.weight * craftAssets.bonus(craft) * 2
                // Hired crews also use the studio's equipment, but know it less well than its own staff.
                CraftInvestment.FREELANCE, CraftInvestment.OUTSOURCED -> craft.weight * craftAssets.bonus(craft)
                else -> 0
            }
        } / 2 / FilmCraft.entries.sumOf { it.weight }
        val costs = production.costInvoice(crafts, choice)
        val cost = p.chargeableBase + p.lock(choice?.cost ?: 0) + production.crewCost(crafts) + production.eventLedger.totalCost
        require(cost <= career.cash)
        val rng = Random(production.seed)
        val craft = if (p.itemizedBudget) 5 else ((p.chargeableBase - p.remuneration - p.chemistryTestCost) / 12).coerceIn(0, 20)
        val leadSkill = p.otherLead?.let { p.cast.skill * .65 + it.skill * .35 } ?: p.cast.skill.toDouble()
        val underlyingQuality = FilmSimulationRules.underlyingQuality(leadSkill, p.director.skill, craft,
            rng.nextInt(-12, 13), choice?.quality ?: 0, production.craftQuality(crafts, assessment),
            production.capability?.qualityPotential)
        fun characterFit(talent: Talent): Int =
            production.script?.suitability(talent)?.qualityDelta ?: talent.originalGenreQuality(p.genre)
        val leadFit = characterFit(p.cast) + (p.otherLead?.let(::characterFit) ?: 0) / 2
        val ensembleFit = p.supportingCast.sumOf {
            supportingCharacter(it.role, p.genre, production.script, production.originalBrief)?.qualityAdjustment(it.talent) ?: 0
        }
        val chemistry = p.screenTestPartner?.let {
            val pair = castChemistry(p.cast, it, p.genre, production.script, production.originalBrief)
            if (p.chemistryTest) pair.rehearsedQuality else pair.quality
        } ?: 0
        val scriptQuality = if (p.itemizedBudget) production.script?.productionQualityAdjustment ?: 0 else 0
        val quality = FilmSimulationRules.finalQuality(underlyingQuality, scriptQuality,
            p.creativeControl.qualityAdjustment(p.director, p.genre), production.eventLedger.balancedQualityDelta,
            leadFit, ensembleFit, chemistry, staff.qualityBonus(crafts), equipmentBonus, sandboxOperationQuality, sandboxStageQuality)
        val market = EmpireMarket.round(career.seed, career.rivals)
        val blendDemand = p.hybrid?.audienceAdjustment(forecast?.day ?: 0) ?: 1.0
        val release = FilmSimulationRules.release(career, p.genre, p.castAppeal, quality, production.seed,
            rng, market, blendDemand, rightsBook, forecast)
        val gross = release.gross
        val rights = release.rights
        val revenue = release.revenue
        val demand = release.demand
        val surprise = release.surprise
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
            storyGenre = p.hybrid?.primary,
            posterLooks = p.posterLooks,
            posterStyle = p.posterStyle,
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
        val next = FilmSimulationRules.settleCareer(career, p.genre, quality, result.cost, result.profit, rng.nextInt(), market)
        return next to result
    }
}
