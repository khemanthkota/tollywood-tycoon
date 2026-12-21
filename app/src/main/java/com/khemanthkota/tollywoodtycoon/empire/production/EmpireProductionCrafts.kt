package com.khemanthkota.tollywoodtycoon.empire

enum class CraftStage { PRE_PRODUCTION, SHOOTING, POST_PRODUCTION, RELEASE }
enum class FilmCraft(val stage: CraftStage, val weight: Int, val requiresAssignment: Boolean = false) {
    WRITING(CraftStage.PRE_PRODUCTION, 10),
    DIRECTION(CraftStage.PRE_PRODUCTION, 10),
    CASTING(CraftStage.PRE_PRODUCTION, 6),
    PRODUCTION_MANAGEMENT(CraftStage.PRE_PRODUCTION, 6),
    ART_DIRECTION(CraftStage.PRE_PRODUCTION, 5),
    COSTUME(CraftStage.PRE_PRODUCTION, 3),
    LOCATION(CraftStage.PRE_PRODUCTION, 3),
    CINEMATOGRAPHY(CraftStage.SHOOTING, 8),
    LIGHTING(CraftStage.SHOOTING, 4),
    ACTING(CraftStage.SHOOTING, 8),
    MAKEUP(CraftStage.SHOOTING, 3),
    STUNTS(CraftStage.SHOOTING, 3),
    CHOREOGRAPHY(CraftStage.SHOOTING, 3),
    PRODUCTION_SOUND(CraftStage.SHOOTING, 4),
    SET_CONSTRUCTION(CraftStage.SHOOTING, 4),
    PROPS(CraftStage.SHOOTING, 2),
    EDITING(CraftStage.POST_PRODUCTION, 7),
    VISUAL_EFFECTS(CraftStage.POST_PRODUCTION, 5),
    MUSIC(CraftStage.POST_PRODUCTION, 5),
    SOUND_DESIGN(CraftStage.POST_PRODUCTION, 4),
    DUBBING(CraftStage.POST_PRODUCTION, 2),
    COLOR_GRADING(CraftStage.POST_PRODUCTION, 3),
    PUBLICITY(CraftStage.RELEASE, 4),
    DISTRIBUTION(CraftStage.RELEASE, 4),
    CAMERA_OPERATIONS(CraftStage.SHOOTING, 4, requiresAssignment = true),
    HAIR_STYLING(CraftStage.SHOOTING, 2, requiresAssignment = true),
    SINGING(CraftStage.POST_PRODUCTION, 3, requiresAssignment = true),
    PRACTICAL_EFFECTS(CraftStage.SHOOTING, 3, requiresAssignment = true),
    TRANSPORTATION(CraftStage.PRE_PRODUCTION, 3, requiresAssignment = true)
}
enum class CraftInvestment(val cost: Int, val quality: Int, val sourceLabel: String) {
    BASIC(0, 50, "Basic package"),
    STANDARD(5, 70, "Standard package"),
    PREMIUM(15, 90, "Premium package"),
    IN_HOUSE(0, 74, "In-house"),
    FREELANCE(5, 80, "Freelance"),
    OUTSOURCED(15, 90, "Outsource"),
    BASE_CREW(0, 70, "Base crew"),
    EXEMPT(0, 0, "Skip for this story"),
    CONTRACTED_TALENT(0, 70, "Included in cast or director contract");

    internal fun payableFee(quotedFee: Int?): Int = if (cost == 0) 0 else quotedFee ?: cost

    companion object {
        internal val sourceOptions = listOf(IN_HOUSE, FREELANCE, OUTSOURCED)
    }
}
data class CraftAssessment(val extraCost: Int, val quality: Int)
object EmpireProductionCrafts {
    internal const val IN_HOUSE_DEPARTMENT_CAPACITY = 2

    internal fun departments(stage: CraftStage): Map<Department, List<FilmCraft>> =
        FilmCraft.entries.filter { it.stage == stage }.groupBy(EmpireManagers::department)

    internal fun inHouseUsed(choices: Map<FilmCraft, CraftInvestment>, department: Department, phase: CraftStage): Int =
        choices.count { (craft, investment) ->
            investment == CraftInvestment.IN_HOUSE && craft.stage == phase && EmpireManagers.department(craft) == department
        }

    internal fun source(
        choices: Map<FilmCraft, CraftInvestment>,
        stage: CraftStage,
        roles: List<FilmCraft>,
        investment: CraftInvestment?,
        craftBudget: Long,
        limitSharedCrew: Boolean = true,
    ): Map<FilmCraft, CraftInvestment>? {
        if (roles.isEmpty() || roles.any { it.stage.ordinal < stage.ordinal }) return null
        if (investment == null) return choices - roles.toSet()
        if (investment !in CraftInvestment.sourceOptions && investment != CraftInvestment.BASE_CREW && investment != CraftInvestment.EXEMPT && investment != CraftInvestment.CONTRACTED_TALENT) return null
        val updated = choices + roles.associateWith { investment }
        if (assess(updated).extraCost > craftBudget) return null
        if (limitSharedCrew && roles.map { EmpireManagers.department(it) to it.stage }.distinct().any { (department, phase) ->
            inHouseUsed(updated, department, phase) > IN_HOUSE_DEPARTMENT_CAPACITY
        }) {
            return null
        }
        return updated
    }

    fun available(completed: Int, stage: CraftStage): List<FilmCraft> =
        FilmCraft.values().filter { it.stage == stage }.let { crafts ->
            when { completed < 2 -> emptyList(); completed < 5 -> crafts.take(2)
                completed < 10 -> crafts.take(4); else -> crafts }
        }
    fun assess(choices: Map<FilmCraft,CraftInvestment>, quotedFees: Map<FilmCraft, Int> = emptyMap()): CraftAssessment {
        val assessedCrafts = FilmCraft.entries.filter {
            choices[it] != CraftInvestment.EXEMPT && (!it.requiresAssignment || it in choices)
        }
        val totalWeight = assessedCrafts.sumOf { it.weight }
        val score = assessedCrafts.sumOf { it.weight * (choices[it] ?: CraftInvestment.STANDARD).quality }
        return CraftAssessment(choices.entries.sumOf { (role, source) -> source.payableFee(quotedFees[role]) }, score / totalWeight.coerceAtLeast(1))
    }
}
