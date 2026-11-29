package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

internal enum class CraftCapability(val label: String) {
    BASIC("Basic"), STANDARD("Standard"), PROFESSIONAL("Professional"), PREMIUM("Premium"), WORLD_CLASS("World-class")
}

internal enum class CraftAssetKind(val label: String, private val priceFactor: Int, private val upkeepFactor: Int) {
    EQUIPMENT("Equipment", 3, 1), FACILITY("Facility", 5, 2);

    fun investment(role: FilmCraft, level: CraftCapability) = (role.weight + 4) * priceFactor * (level.ordinal + 1)
    fun resale(role: FilmCraft, level: CraftCapability) =
        CraftCapability.entries.take(level.ordinal + 1).sumOf { investment(role, it) } / 2

    fun upkeep(level: CraftCapability) = upkeepFactor * (level.ordinal + 1)
}

internal data class CraftRental(val renter: String, val untilDay: Int, val fee: Int)

internal data class CraftAssets(
    val levels: Map<FilmCraft, Map<CraftAssetKind, CraftCapability>> = emptyMap(),
    val rentals: Map<FilmCraft, Map<CraftAssetKind, CraftRental>> = emptyMap(),
) {
    fun rental(role: FilmCraft, kind: CraftAssetKind, day: Int): CraftRental? =
        rentals[role]?.get(kind)?.takeIf { day < it.untilDay }

    fun busyRoles(day: Int): Set<FilmCraft> = rentals.filterValues { kinds ->
        kinds.values.any { day < it.untilDay }
    }.keys

    fun rent(role: FilmCraft, kind: CraftAssetKind, rental: CraftRental): CraftAssets =
        copy(rentals = rentals + (role to (rentals[role].orEmpty() + (kind to rental))))

    val upkeep get() = levels.values.sumOf { assets -> assets.entries.sumOf { (kind, level) -> kind.upkeep(level) } }

    fun level(role: FilmCraft, kind: CraftAssetKind): CraftCapability? = levels[role]?.get(kind)

    fun bonus(role: FilmCraft): Int = levels[role].orEmpty().values.sumOf { it.ordinal + 1 }

    fun upgrade(role: FilmCraft, kind: CraftAssetKind, next: CraftCapability): CraftAssets =
        copy(levels = levels + (role to (levels[role].orEmpty() + (kind to next))))

    val liquidationValue: Long get() = levels.entries.sumOf { (role, assets) ->
        assets.entries.sumOf { (kind, level) -> kind.resale(role, level).toLong() }
    }

    fun remove(role: FilmCraft, kind: CraftAssetKind): CraftAssets {
        val remaining = levels[role].orEmpty() - kind
        val remainingRentals = rentals[role].orEmpty() - kind
        return copy(
            levels = if (remaining.isEmpty()) levels - role else levels + (role to remaining),
            rentals = if (remainingRentals.isEmpty()) rentals - role else rentals + (role to remainingRentals),
        )
    }

    fun encode() = JSONObject().apply {
        put("rentals", JSONObject().apply {
            rentals.forEach { (role, kinds) ->
                put(role.name, JSONObject().apply {
                    kinds.forEach { (kind, booking) ->
                        put(kind.name, JSONObject().put("renter", booking.renter).put("until", booking.untilDay).put("fee", booking.fee))
                    }
                })
            }
        })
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
        }.toMap(), FilmCraft.entries.mapNotNull { role ->
            val row = json?.optJSONObject("rentals")?.optJSONObject(role.name) ?: return@mapNotNull null
            role to CraftAssetKind.entries.mapNotNull { kind ->
                val saved = row.optJSONObject(kind.name) ?: return@mapNotNull null
                kind to CraftRental(saved.optString("renter"), saved.optInt("until"), saved.optInt("fee"))
            }.toMap()
        }.toMap())
    }
}

internal val Save.firstFilmReserve: Int
    get() = if (requiresOwnedCrew && career.completed == 0) 700 else 0

internal fun Save.craftSpendingCash(reserves: ProductionReserves = productionReserves()): Long =
    (reserves.cash.toLong() - reserves.payroll - firstFilmReserve).coerceAtLeast(0)

internal fun Save.investInCraft(role: FilmCraft, kind: CraftAssetKind): Save? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay) != null) return null
    val next = CraftCapability.entries.getOrNull((craftAssets.level(role, kind)?.ordinal ?: -1) + 1) ?: return null
    val upgraded = craftAssets.upgrade(role, kind, next)
    val cost = kind.investment(role, next)
    if (craftSpendingCash() < cost.toLong() + upgraded.upkeep - craftAssets.upkeep) return null
    return copy(craftAssets = upgraded, career = career.copy(cash = career.cash - cost))
}

internal fun Save.sellCraftAsset(role: FilmCraft, kind: CraftAssetKind): Save? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay) != null) return null
    val level = craftAssets.level(role, kind) ?: return null
    val proceeds = kind.resale(role, level)
    if (career.cash > Int.MAX_VALUE - proceeds) return null
    return copy(
        craftAssets = craftAssets.remove(role, kind),
        career = career.copy(cash = career.cash + proceeds),
    )
}

internal fun Save.craftRentalOffer(role: FilmCraft, kind: CraftAssetKind): CraftRental? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay) != null) return null
    val level = craftAssets.level(role, kind) ?: return null
    val fee = (kind.resale(role, level) / 6).coerceAtLeast(1)
    val rival = career.rivals.filter { it.cash >= fee + 100 }.maxByOrNull { it.cash } ?: return null
    return CraftRental(rival.name, gameDay + 30, fee)
}

internal fun Save.rentCraftAsset(role: FilmCraft, kind: CraftAssetKind): Save? {
    val offer = craftRentalOffer(role, kind) ?: return null
    if (career.cash > Int.MAX_VALUE - offer.fee) return null
    return copy(
        craftAssets = craftAssets.rent(role, kind, offer),
        career = career.copy(cash = career.cash + offer.fee,
            rivals = career.rivals.map { if (it.name == offer.renter) it.copy(cash = it.cash - offer.fee) else it }),
        accounts = accounts.record(offer.fee.toLong()),
    )
}
