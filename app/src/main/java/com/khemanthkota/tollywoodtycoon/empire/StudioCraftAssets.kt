package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

internal enum class CraftCapability(val label: String) {
    BASIC("Basic"), STANDARD("Standard"), PROFESSIONAL("Professional"), PREMIUM("Premium"), WORLD_CLASS("World-class")
}

internal enum class CraftAssetKind(val label: String, private val priceFactor: Int, private val upkeepFactor: Int) {
    EQUIPMENT("Equipment", 3, 1), FACILITY("Facility", 5, 2);

    fun investment(role: FilmCraft, level: CraftCapability) = (role.weight + 4) * priceFactor * (level.ordinal + 1)
    fun upkeep(level: CraftCapability) = upkeepFactor * (level.ordinal + 1)
}

internal data class CraftAssets(val levels: Map<FilmCraft, Map<CraftAssetKind, CraftCapability>> = emptyMap()) {
    val upkeep get() = levels.values.sumOf { assets -> assets.entries.sumOf { (kind, level) -> kind.upkeep(level) } }

    fun level(role: FilmCraft, kind: CraftAssetKind): CraftCapability? = levels[role]?.get(kind)

    fun bonus(role: FilmCraft): Int = levels[role].orEmpty().values.sumOf { it.ordinal + 1 }

    fun upgrade(role: FilmCraft, kind: CraftAssetKind, next: CraftCapability): CraftAssets =
        copy(levels = levels + (role to (levels[role].orEmpty() + (kind to next))))

    fun encode() = JSONObject().apply {
        levels.forEach { (role, assets) ->
            put(role.name, JSONObject().apply { assets.forEach { (kind, level) -> put(kind.name, level.name) } })
        }
    }

    companion object {
        fun decode(json: JSONObject?): CraftAssets = CraftAssets(FilmCraft.entries.mapNotNull { role ->
            val assets = json?.optJSONObject(role.name) ?: return@mapNotNull null
            role to CraftAssetKind.entries.mapNotNull { kind ->
                CraftCapability.entries.firstOrNull { it.name == assets.optString(kind.name) }?.let { kind to it }
            }.toMap()
        }.toMap())
    }
}

internal fun Save.investInCraft(role: FilmCraft, kind: CraftAssetKind): Save? {
    if (pending != null || slots.movies.isNotEmpty()) return null
    val next = CraftCapability.entries.getOrNull((craftAssets.level(role, kind)?.ordinal ?: -1) + 1) ?: return null
    val upgraded = craftAssets.upgrade(role, kind, next)
    val cost = kind.investment(role, next)
    val reserves = productionReserves()
    if (reserves.cash.toLong() - reserves.payroll < cost.toLong() + upgraded.upkeep - craftAssets.upkeep) return null
    return copy(craftAssets = upgraded, career = career.copy(cash = career.cash - cost))
}
