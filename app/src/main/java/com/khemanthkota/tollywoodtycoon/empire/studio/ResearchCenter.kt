package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject

internal const val RESEARCH_CENTER_PRICE = 150
/** Percent off a film's cast, director and running costs for each piece of advanced equipment in use. */
internal const val ADVANCED_SAVING = 3
/** Extra percent once every room is at the top level and all advanced equipment is in use. */
internal const val DREAM_STUDIO_SAVING = 2
internal const val MAX_STUDIO_REBATE = 65

/**
 * Advanced equipment. The Research Center unlocks it, then it is installed in its building.
 * [step] is 1 to 3. Each step needs every room of the building at [rooms] or better.
 */
internal enum class LabProject(val building: EmpireCampusBuilding, val step: Int, val label: String) {
    MOVING_SETS(EmpireCampusBuilding.SOUNDSTAGE, 1, "Quick-change moving sets"),
    LED_STAGE(EmpireCampusBuilding.SOUNDSTAGE, 2, "LED wall stage"),
    VIRTUAL_CITY(EmpireCampusBuilding.SOUNDSTAGE, 3, "Virtual city stage"),
    SMART_LIGHTS(EmpireCampusBuilding.CAMERA, 1, "Remote-controlled lights"),
    ROBOT_CAMERA(EmpireCampusBuilding.CAMERA, 2, "Robot camera arm"),
    DRONE_FLEET(EmpireCampusBuilding.CAMERA, 3, "Camera drone fleet"),
    CLEAN_DIALOGUE(EmpireCampusBuilding.SOUND, 1, "Clean dialogue desk"),
    SPATIAL_MIX(EmpireCampusBuilding.SOUND, 2, "Surround mixing room"),
    DIGITAL_ORCHESTRA(EmpireCampusBuilding.SOUND, 3, "Digital orchestra hall"),
    SHARED_SCHEDULE(EmpireCampusBuilding.OFFICE, 1, "Live shooting planner"),
    PREVIEW_ROOM(EmpireCampusBuilding.OFFICE, 2, "3D scene preview room"),
    COMMAND_CENTER(EmpireCampusBuilding.OFFICE, 3, "Production command center"),
    BODY_SCANNER(EmpireCampusBuilding.COSTUME, 1, "Costume fitting scanner"),
    FABRIC_PRINTER(EmpireCampusBuilding.COSTUME, 2, "Fabric printer"),
    CREATURE_LAB(EmpireCampusBuilding.COSTUME, 3, "Creature makeup lab"),
    FAST_STORAGE(EmpireCampusBuilding.EDITING, 1, "High-speed footage storage"),
    RENDER_FARM(EmpireCampusBuilding.EDITING, 2, "Render farm"),
    REALTIME_EFFECTS(EmpireCampusBuilding.EDITING, 3, "Real-time effects suite"),
    FAN_DASHBOARD(EmpireCampusBuilding.RELEASE, 1, "Audience dashboard"),
    TRAILER_LAB(EmpireCampusBuilding.RELEASE, 2, "Trailer testing lab"),
    GLOBAL_DELIVERY(EmpireCampusBuilding.RELEASE, 3, "Worldwide digital delivery");

    val rooms: CraftCapability get() = when (step) {
        1 -> CraftCapability.BASIC
        2 -> CraftCapability.PROFESSIONAL
        else -> CraftCapability.WORLD_CLASS
    }
    val researchPrice: Int get() = 40 shl (step - 1)
    val installPrice: Int get() = 120 shl (step - 1)
    val days: Int get() = 60 * step
    val previous: LabProject? get() = entries.firstOrNull { it.building == building && it.step == step - 1 }
}

internal data class ResearchLab(
    val built: Boolean = false,
    val unlocked: Set<LabProject> = emptySet(),
    val installed: Set<LabProject> = emptySet(),
    val current: LabProject? = null,
    val readyDay: Int = 0,
) {
    fun encode(): JSONObject = JSONObject().put("built", built).put("current", current?.name).put("readyDay", readyDay)
        .put("unlocked", JSONArray(unlocked.map { it.name })).put("installed", JSONArray(installed.map { it.name }))

    companion object {
        private fun projects(array: JSONArray?): Set<LabProject> = array?.let { names ->
            (0 until names.length()).mapNotNull { index -> LabProject.entries.firstOrNull { it.name == names.optString(index) } }.toSet()
        }.orEmpty()

        fun decode(json: JSONObject?): ResearchLab {
            if (json == null) return ResearchLab()
            val installed = projects(json.optJSONArray("installed"))
            return ResearchLab(json.optBoolean("built"), projects(json.optJSONArray("unlocked")) + installed, installed,
                LabProject.entries.firstOrNull { it.name == json.optString("current") }, json.optInt("readyDay").coerceAtLeast(0))
        }
    }
}

internal fun CraftAssets.roomsReady(project: LabProject): Boolean =
    project.building.crafts.all { (level(it, CraftAssetKind.FACILITY)?.ordinal ?: -1) >= project.rooms.ordinal }

/** Cash that is not already promised to films, wages or bills. */
internal fun Save.labCash(): Long = (productionReserves().let { it.cash.toLong() - it.payroll - firstFilmReserve } - activeCommitment()).coerceAtLeast(0)

internal fun Save.buildResearchCenter(): Save? {
    val price = marketCost(RESEARCH_CENTER_PRICE, gameDay)
    if (lab.built || labCash() < price) return null
    return copy(lab = lab.copy(built = true), career = career.copy(cash = career.cash - price))
}

/** Why [project] cannot be researched yet, in words for the player. Null when only cash could stop it. */
internal fun Save.researchBlock(project: LabProject): String? = when {
    !lab.built -> "Build the Research Center first."
    lab.current != null -> "The team is busy with ${lab.current.label}."
    project.previous?.let { it !in lab.installed } == true -> "Install ${project.previous?.label} first."
    !craftAssets.roomsReady(project) -> "Every ${project.building.label} room must be ${project.rooms.label} or better."
    else -> null
}

internal fun Save.startResearch(project: LabProject): Save? {
    val price = marketCost(project.researchPrice, gameDay)
    if (project in lab.unlocked || researchBlock(project) != null || labCash() < price) return null
    return copy(lab = lab.copy(current = project, readyDay = gameDay + project.days), career = career.copy(cash = career.cash - price))
}

internal fun Save.finishResearch(day: Int): Save {
    val project = lab.current ?: return this
    if (day < lab.readyDay) return this
    return copy(lab = lab.copy(unlocked = lab.unlocked + project, current = null, readyDay = 0))
}

internal fun Save.installAdvanced(project: LabProject): Save? {
    val price = marketCost(project.installPrice, gameDay)
    if (project !in lab.unlocked || project in lab.installed || labCash() < price) return null
    return copy(lab = lab.copy(installed = lab.installed + project), career = career.copy(cash = career.cash - price))
        .blendWear(project.building, buildingValue(project.building))
}

/** Percent off a new film's cast, director and running costs. Equipment rests while its rooms are sold or rented out. */
internal val Save.studioRebate: Int get() {
    val usable = workingAssets
    val working = lab.installed.filter(usable::roomsReady)
    val complete = working.size == LabProject.entries.size && EmpireCampusBuilding.entries.all { care.performance(it) == 100 } && FilmCraft.entries.all { craft ->
        CraftAssetKind.entries.all { usable.level(craft, it) == CraftCapability.WORLD_CLASS }
    }
    return (working.sumOf { ADVANCED_SAVING * care.performance(it.building) } / 100 + if (complete) DREAM_STUDIO_SAVING else 0).coerceAtMost(MAX_STUDIO_REBATE)
}
