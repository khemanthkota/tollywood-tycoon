package com.khemanthkota.tollywoodtycoon.empire

internal val Save.firstFilmReserve: Int
    get() = if (requiresOwnedCrew && career.completed == 0) 700 else 0

internal fun Save.craftSpendingCash(reserves: ProductionReserves = productionReserves()): Long =
    (reserves.cash.toLong() - reserves.payroll - firstFilmReserve).coerceAtLeast(0)

private fun Save.affordableCraftUpgrade(role: FilmCraft, kind: CraftAssetKind): Pair<CraftAssets, Int>? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay)?.spareTime == false) return null
    val next = CraftCapability.entries.getOrNull((craftAssets.level(role, kind)?.ordinal ?: -1) + 1) ?: return null
    val upgraded = craftAssets.upgrade(role, kind, next)
    val cost = buildingPrice(kind.investment(role, next))
    val reserves = copy(craftAssets = upgraded).productionReserves()
    val requiredCash = reserves.operating + reserves.payroll + reserves.loans + firstFilmReserve
    if (career.cash.toLong() - cost < requiredCash) return null
    return upgraded to cost
}

internal fun Save.canInvestInCraft(role: FilmCraft, kind: CraftAssetKind): Boolean =
    affordableCraftUpgrade(role, kind) != null

internal fun Save.investInCraft(role: FilmCraft, kind: CraftAssetKind): Save? {
    val (upgraded, cost) = affordableCraftUpgrade(role, kind) ?: return null
    return copy(craftAssets = upgraded, career = career.copy(cash = career.cash - cost))
        .blendWear(role.campusBuilding, buildingValue(role.campusBuilding))
}

internal fun Save.sellCraftAsset(role: FilmCraft, kind: CraftAssetKind): Save? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay)?.spareTime == false) return null
    if (craftAssets.level(role, kind) == null) return null
    val proceeds = craftResaleValue(role, kind)
    if (career.cash > Int.MAX_VALUE - proceeds) return null
    return copy(
        craftAssets = craftAssets.remove(role, kind),
        career = career.copy(cash = career.cash + proceeds),
    ).let { if (it.buildingValue(role.campusBuilding) == 0) it.copy(care = it.care.copy(wear = it.care.wear - role.campusBuilding)) else it }
}

internal fun Save.craftRentalOffer(role: FilmCraft, kind: CraftAssetKind, spareTime: Boolean = false): CraftRental? {
    val filming = pending != null || slots.movies.isNotEmpty()
    if ((filming && !spareTime) || craftAssets.rental(role, kind, gameDay) != null) return null
    if (craftAssets.level(role, kind) == null) return null
    val performance = care.performance(role.campusBuilding)
    if (performance == 0) return null
    // Demand holds for a week: reopening the rental desk cannot reroll the price.
    val demand = rentalDemand(role) * performance / 100.0
    // A whole year of bookings returns about a quarter of what the asset cost. Small items book for longer, not for more.
    val monthly = marketCost(craftAssets.resale(role, kind),gameDay).toLong() * demand / 2400.0
    // Careers with shared crews cannot start a film during a booking, so theirs stay at one month.
    val months = if (!requiresOwnedCrew) 1 else kotlin.math.ceil(1 / monthly.coerceAtLeast(1.0 / 12)).toInt().coerceIn(1, 12)
    val fee = kotlin.math.round(monthly * months).toInt().coerceAtLeast(1)
    val rival = career.rivals.filter { it.cash.toLong() >= fee + 100L }
        .maxByOrNull { it.cash } ?: return null
    return CraftRental(rival.name, gameDay + 30 * months, fee, spareTime)
}

internal fun Save.rentCraftAsset(role: FilmCraft, kind: CraftAssetKind, spareTime: Boolean = false): Save? {
    val offer = craftRentalOffer(role, kind, spareTime) ?: return null
    if (career.cash > Int.MAX_VALUE - offer.fee) return null
    return copy(
        craftAssets = craftAssets.rent(role, kind, offer),
        career = career.copy(cash = career.cash + offer.fee,
            rivals = career.rivals.map { if (it.name == offer.renter) it.copy(cash = it.cash - offer.fee) else it }),
        accounts = accounts.record(offer.fee.toLong()),
    )
}

/** Weekly automatic rental pass, also while a film is being made, because it only fills spare hours. Each accepted offer uses the updated rival balances. */
internal fun Save.autoRentCraftAssets(): Save {
    if (gameDay <= 0 || gameDay % 7 != 0) return this
    var result = this
    for (role in FilmCraft.entries) {
        for (kind in CraftAssetKind.entries) {
            if (result.craftAssets.level(role, kind) == null || !result.craftAssets.autoRentalEnabled(role, kind)) continue
            val demand = kotlin.random.Random(career.seed xor gameDay xor (role.ordinal * 31 + kind.ordinal)).nextInt(100)
            if (demand >= 40 * result.rentalDemand(role) / 100) continue
            result = result.rentCraftAsset(role, kind, spareTime = true) ?: result
        }
    }
    return result
}

/** Sandboxes edit asset tiers directly, without charging or mutating a career balance. */
internal fun CraftAssets.sandboxSetTier(role:FilmCraft,kind:CraftAssetKind,tier:CraftCapability?):CraftAssets {
    if(level(role,kind)==tier)return this
    val cleared=remove(role,kind)
    return if(tier==null) cleared else cleared.upgrade(role,kind,tier)
}
internal fun sandboxFullCampus(tier:CraftCapability):CraftAssets {
    var result=CraftAssets()
    for(role in FilmCraft.entries) for(kind in CraftAssetKind.entries)
        result=result.sandboxSetTier(role,kind,tier)
    return result
}
internal fun CraftAssets.sandboxReadyRoles():Set<FilmCraft> = FilmCraft.entries.filter {
    it !in contractedTalentCrafts &&
    level(it,CraftAssetKind.EQUIPMENT)!=null && level(it,CraftAssetKind.FACILITY)!=null
}.toSet()

