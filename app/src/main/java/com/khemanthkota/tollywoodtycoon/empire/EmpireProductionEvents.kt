package com.khemanthkota.tollywoodtycoon.empire

enum class EventStage { PREPRODUCTION, SHOOTING, POSTPRODUCTION, MARKETING, DISTRIBUTION }
data class EventChoice(val id: String, val label: String, val cost: Int, val quality: Int, val delay: Int)
data class ProductionEvent(val id: String, val stage: EventStage, val title: String, val choices: List<EventChoice>)
data class EventDecision(val eventId: String, val choiceId: String, val day: Int, val cost: Int, val quality: Int, val delay: Int)
data class EventLedger(val pendingId: String? = null, val decisions: List<EventDecision> = emptyList()) {
    fun queue(event: ProductionEvent): EventLedger {
        require(pendingId == null)
        require(decisions.none { it.eventId == event.id })
        return copy(pendingId = event.id)
    }
    fun resolve(event: ProductionEvent, choiceId: String, day: Int, availableCash: Int): EventLedger {
        require(pendingId == event.id)
        require(decisions.none { it.eventId == event.id })
        val choice = event.choices.single { it.id == choiceId }
        require(choice.cost <= availableCash)
        require(day >= 0)
        return EventLedger(null, decisions + EventDecision(event.id, choice.id, day, choice.cost, choice.quality, choice.delay))
    }
    val totalCost get() = decisions.sumOf { it.cost }
    val qualityDelta get() = decisions.sumOf { it.quality }
    val delayDays get() = decisions.sumOf { it.delay }

    internal val balancedQualityDelta: Int
        get() {
            val gains = decisions.sumOf { it.quality.coerceAtLeast(0).toLong() }
            val penalties = decisions.sumOf { it.quality.coerceAtMost(0).toLong() }
            // The first ten gains count in full. Later gains approach fifteen extra points.
            val extraGains = (gains - 10).coerceAtLeast(0)
            val bonus = gains.coerceAtMost(10) + 15 * extraGains / (15 + extraGains)
            return (bonus + penalties).coerceAtLeast(Int.MIN_VALUE.toLong()).toInt()
        }
}

object EmpireEventCatalog {
    val all: List<ProductionEvent> = EmpirePreproductionEvents.catalog +
        EmpireShootingEvents.catalog + EmpirePostproductionEvents.catalog +
        EmpireMarketingEvents.catalog + EmpireDistributionEvents.catalog
    private val byId = all.associateBy { it.id }
    init { require(byId.size == all.size) }
    fun find(id: String): ProductionEvent? = byId[id]
    fun next(stage: EventStage, ledger: EventLedger, seed: Int, day: Int): ProductionEvent? {
        if (ledger.pendingId != null) return null
        val resolved = ledger.decisions.map { it.eventId }.toSet()
        val candidates = all.filter { it.stage == stage && it.id !in resolved }
        if (candidates.isEmpty()) return null
        return candidates[kotlin.random.Random(seed xor day).nextInt(candidates.size)]
    }
}

object EmpireEventFrequency {
    fun target(stage: EventStage, budget: Int, seed: Int): Int {
        val tier = when { budget < 300 -> 0; budget < 700 -> 1; else -> 2 }
        val ranges = when (stage) {
            EventStage.PREPRODUCTION, EventStage.POSTPRODUCTION -> listOf(1..2, 2..4, 3..6)
            EventStage.SHOOTING -> listOf(2..4, 4..7, 6..12)
            EventStage.MARKETING, EventStage.DISTRIBUTION -> listOf(1..2, 2..3, 3..5)
        }
        val rng = kotlin.random.Random(seed xor (stage.ordinal * 7919))
        val range = ranges[tier]
        return rng.nextInt(range.first, range.last + 1)
    }
    fun remaining(stage: EventStage, ledger: EventLedger, budget: Int, seed: Int): Int =
        (target(stage, budget, seed) - ledger.decisions.count {
            EmpireEventCatalog.find(it.eventId)?.stage == stage
        }).coerceAtLeast(0)
}

internal object ProductionEventSchedule {
    fun stageDuration(stage: Int): Int = when (stage) {
        0 -> 15
        1 -> 45
        2 -> 20
        else -> 0
    }

    val baseDuration = (0..2).sumOf(::stageDuration)

    fun plannedStageDuration(stage: Int, control: DirectorCreativeControl): Int =
        stageDuration(stage) + if (stage == 0) control.preproductionDaysAdjustment else 0

    fun stages(stage: Int): List<EventStage> = when (stage) {
        0 -> listOf(EventStage.PREPRODUCTION)
        1 -> listOf(EventStage.SHOOTING)
        2 -> listOf(EventStage.POSTPRODUCTION)
        3 -> listOf(EventStage.MARKETING, EventStage.DISTRIBUTION)
        else -> emptyList()
    }

    fun complete(stage: Int, production: Production): Boolean =
        stages(stage).all { remaining(it, production) == 0 }

    fun due(stage: Int, production: Production, day: Int, readyDay: Int, releaseDay: Int? = null): ProductionEvent? {
        val eventStage = stages(stage).firstOrNull { remaining(it, production) > 0 } ?: return null
        if (eventStage == EventStage.DISTRIBUTION && (releaseDay == null || day < releaseDay)) return null
        val target = EmpireEventFrequency.target(eventStage, production.plan.budget, production.seed)
        val duration = plannedStageDuration(stage, production.plan.creativeControl)
        val dueDay = readyDay - duration * remaining(eventStage, production) / (target + 1)
        if (day < dueDay) return null
        return EmpireEventCatalog.next(eventStage, production.eventLedger, production.seed, day)?.forGenre(production.plan.genre, production.script)
    }

    private fun remaining(stage: EventStage, production: Production): Int =
        EmpireEventFrequency.remaining(stage, production.eventLedger, production.plan.budget, production.seed)
}

internal fun EventLedger.ottQualityFactor(): Int = (100L + balancedQualityDelta * 2L).coerceIn(50, 150).toInt()

internal fun Production.releaseAppeal(): Int = (plan.castAppeal + eventLedger.balancedQualityDelta).coerceIn(0, 100)

internal fun Production.crisisReserve(response: Response?): Int =
    response?.cost ?: if (event) Response.values().minOf { it.cost } else 0

internal fun ProductionEvent.managerChoice(managers: List<StudioManager>, available: Int): EventChoice? {
    val departments = when (stage) {
        EventStage.PREPRODUCTION -> setOf(Department.CREATIVE, Department.TALENT, Department.PRODUCTION)
        EventStage.SHOOTING -> setOf(Department.PRODUCTION)
        EventStage.POSTPRODUCTION -> setOf(Department.TECHNICAL, Department.CREATIVE)
        EventStage.MARKETING -> setOf(Department.MARKETING)
        EventStage.DISTRIBUTION -> setOf(Department.MARKETING, Department.FINANCE)
    }
    val manager = managers.filter { it.department in departments }
        .maxByOrNull { it.skill + it.reliability } ?: return null
    val limit = minOf(available, (manager.skill + manager.reliability) * 30 / 200)
    return choices.filter { it.cost <= limit }
        .maxByOrNull { it.quality * 4 - it.delay * 2 - it.cost }
}

internal fun Save.resolveProductionEvent(event: ProductionEvent, choice: EventChoice, available: Int): Save {
    val movie = requireNotNull(pending)
    val ledger = movie.eventLedger.resolve(event.forGenre(movie.plan.genre, movie.script), choice.id, gameDay, available)
    val decision = ledger.decisions.last()
    val offers = if (ottDeal != null) ottOffers else ottOffers.map { deal ->
        if (deal.basis != null || !deal.isOpenOn(gameDay)) deal else deal.copy(offer = deal.offer.copy(
            guaranteedLakh = (deal.offer.guaranteedLakh.toLong() * ledger.ottQualityFactor() /
                movie.eventLedger.ottQualityFactor()).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        ))
    }
    return OttValuation.reprice(copy(
        pending = movie.copy(eventLedger = ledger),
        ottOffers = offers,
        stageReadyDay = if (decision.delay == 0) stageReadyDay else maxOf(stageReadyDay, gameDay) + decision.delay,
        releaseDay = releaseDay?.let { if (decision.delay == 0) it else maxOf(it, gameDay) + decision.delay }
    ))
}

// Initial genre defaults; scene-specific requirements will override these in a later step.
internal fun ProductionEvent.forGenre(genre: Genre, script: StoryScript? = null): ProductionEvent {
    val importance = when (id) {
        "post_6", "post_15" -> when (genre) {
            Genre.ACTION -> 4
            Genre.THRILLER -> 3
            else -> 1
        }
        "shoot_4", "shoot_18" -> when (genre) {
            Genre.ACTION -> 5
            Genre.THRILLER -> 3
            else -> 1
        }
        "shoot_21" -> when (genre) {
            Genre.ROMANCE -> 4
            Genre.COMEDY -> 3
            Genre.THRILLER -> 1
            else -> 2
        }
        else -> return this
    }
    val craft = when (id) {
        "post_6", "post_15" -> FilmCraft.VISUAL_EFFECTS
        "shoot_4", "shoot_18" -> FilmCraft.STUNTS
        else -> FilmCraft.CHOREOGRAPHY
    }
    val storyImportance = script?.craftImportance(craft)?.let { (it + 10) / 20 }?.coerceIn(1, 5) ?: importance
    return copy(choices = choices.map { choice ->
        when {
            storyImportance == 1 && id == "post_6" && choice.id == "continue" ->
                choice.copy(label = "Remove optional background effects", quality = 0, delay = 0)
            storyImportance == 1 -> choice.copy(quality = if (choice.quality > 0) 1 else 0)
            storyImportance >= 4 && id == "post_15" && choice.id == "continue" -> choice.copy(quality = -5)
            else -> choice
        }
    })
}
