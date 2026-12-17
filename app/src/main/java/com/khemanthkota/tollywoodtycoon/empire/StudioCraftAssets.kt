package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

internal enum class CraftCapability(val label: String) {
    BASIC("Basic"), STANDARD("Standard"), PROFESSIONAL("Professional"), PREMIUM("Premium"), WORLD_CLASS("World-class")
}

internal enum class CraftAssetKind(val label: String, private val legacyPriceFactor: Int, private val upkeepFactor: Int) {
    EQUIPMENT("Equipment", 3, 1), FACILITY("Facility", 5, 2);

    fun investment(role: FilmCraft, level: CraftCapability): Int {
        val entry = role.assetPricing
        val base = if (this == EQUIPMENT) entry.equipmentPrice else entry.facilityPrice
        return base * (level.ordinal + 1)
    }

    fun description(role: FilmCraft): String = role.assetPricing.let {
        if (this == EQUIPMENT) it.equipment else it.facility
    }

    internal fun legacyInvestment(role: FilmCraft, level: CraftCapability): Int {
        val tier = level.ordinal + 1
        return (role.weight + 4) * legacyPriceFactor * tier * (tier + 1) / 2
    }

    fun upkeep(level: CraftCapability) = upkeepFactor * (level.ordinal + 1)
}

private data class CraftAssetPricing(
    val equipmentPrice: Int, val equipment: String,
    val facilityPrice: Int, val facility: String,
)

// Game prices in lakh, with a different starter kit and workspace for each specialty.
private val FilmCraft.assetPricing: CraftAssetPricing
    get() = when (this) {
        FilmCraft.WRITING -> CraftAssetPricing(8, "Writing workstation and script software", 14, "Small writing room")
        FilmCraft.DIRECTION -> CraftAssetPricing(12, "Planning and playback kit", 20, "Rehearsal and planning room")
        FilmCraft.CASTING -> CraftAssetPricing(10, "Audition camera and lighting kit", 18, "Audition room")
        FilmCraft.PRODUCTION_MANAGEMENT -> CraftAssetPricing(10, "Scheduling and communications kit", 16, "Production office")
        FilmCraft.ART_DIRECTION -> CraftAssetPricing(14, "Design and model-making tools", 24, "Art department workshop")
        FilmCraft.COSTUME -> CraftAssetPricing(12, "Sewing and wardrobe kit", 22, "Wardrobe and fitting room")
        FilmCraft.LOCATION -> CraftAssetPricing(9, "Location survey and communications kit", 15, "Location office")
        FilmCraft.CINEMATOGRAPHY -> CraftAssetPricing(42, "Cinema camera, lenses and monitoring kit", 56, "Camera preparation bay")
        FilmCraft.LIGHTING -> CraftAssetPricing(27, "Lighting, stands and power distribution kit", 31, "Lighting storage and test bay")
        FilmCraft.ACTING -> CraftAssetPricing(10, "Rehearsal camera and playback kit", 22, "Acting rehearsal room")
        FilmCraft.MAKEUP -> CraftAssetPricing(9, "Makeup kit and station", 14, "Makeup room")
        FilmCraft.STUNTS -> CraftAssetPricing(29, "Protective equipment and harness kit", 40, "Stunt training space")
        FilmCraft.CHOREOGRAPHY -> CraftAssetPricing(10, "Playback and rehearsal-monitoring kit", 22, "Dance rehearsal room")
        FilmCraft.PRODUCTION_SOUND -> CraftAssetPricing(24, "Field recorder, microphones and wireless kit", 28, "Sound equipment room")
        FilmCraft.SET_CONSTRUCTION -> CraftAssetPricing(28, "Carpentry and fabrication tools", 48, "Set fabrication workshop")
        FilmCraft.PROPS -> CraftAssetPricing(10, "Prop fabrication and storage kit", 18, "Prop workshop")
        FilmCraft.EDITING -> CraftAssetPricing(22, "Editing workstation and storage", 30, "Edit suite")
        FilmCraft.VISUAL_EFFECTS -> CraftAssetPricing(35, "Effects workstations and render storage", 46, "Effects production suite")
        FilmCraft.MUSIC -> CraftAssetPricing(22, "Music workstation, instruments and monitors", 38, "Music recording room")
        FilmCraft.SOUND_DESIGN -> CraftAssetPricing(20, "Sound workstation and studio monitors", 34, "Sound mixing room")
        FilmCraft.DUBBING -> CraftAssetPricing(18, "Dialogue microphones and recording kit", 31, "Dubbing booth")
        FilmCraft.COLOR_GRADING -> CraftAssetPricing(23, "Calibrated display and grading workstation", 34, "Grading suite")
        FilmCraft.PUBLICITY -> CraftAssetPricing(10, "Campaign and editing workstation", 18, "Publicity office")
        FilmCraft.DISTRIBUTION -> CraftAssetPricing(14, "Delivery and booking workstation", 22, "Distribution office")
        FilmCraft.CAMERA_OPERATIONS -> CraftAssetPricing(25, "Camera supports and motion-control kit", 26, "Rigging preparation bay")
        FilmCraft.HAIR_STYLING -> CraftAssetPricing(8, "Hair styling kit and station", 14, "Hair styling room")
        FilmCraft.SINGING -> CraftAssetPricing(16, "Vocal microphone and monitoring kit", 28, "Vocal recording booth")
        FilmCraft.PRACTICAL_EFFECTS -> CraftAssetPricing(24, "Practical effects tools and safety kit", 37, "Effects workshop")
        FilmCraft.TRANSPORTATION -> CraftAssetPricing(34, "Studio transport van and loading kit", 42, "Vehicle staging garage")
    }

internal data class CraftRental(val renter: String, val untilDay: Int, val fee: Int)

internal data class CraftAssets(
    val levels: Map<FilmCraft, Map<CraftAssetKind, CraftCapability>> = emptyMap(),
    val rentals: Map<FilmCraft, Map<CraftAssetKind, CraftRental>> = emptyMap(),
    private val investmentBasis: Map<FilmCraft, Map<CraftAssetKind, Int>> = emptyMap(),
    private val autoRentalDisabled: Set<String> = emptySet(),
) {
    private fun rentalKey(role: FilmCraft, kind: CraftAssetKind) = role.name + ":" + kind.name
    fun autoRentalEnabled(role: FilmCraft, kind: CraftAssetKind) = rentalKey(role, kind) !in autoRentalDisabled
    fun withAutoRental(role: FilmCraft, kind: CraftAssetKind, enabled: Boolean): CraftAssets =
        copy(autoRentalDisabled = if (enabled) autoRentalDisabled - rentalKey(role, kind) else autoRentalDisabled + rentalKey(role, kind))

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

    private fun invested(role: FilmCraft, kind: CraftAssetKind): Int {
        val level = level(role, kind) ?: return 0
        return investmentBasis[role]?.get(kind) ?: kind.legacyInvestment(role, level)
    }

    fun upgrade(role: FilmCraft, kind: CraftAssetKind, next: CraftCapability): CraftAssets = copy(
        levels = levels + (role to (levels[role].orEmpty() + (kind to next))),
        investmentBasis = investmentBasis + (role to (investmentBasis[role].orEmpty() +
            (kind to Math.addExact(invested(role, kind), kind.investment(role, next))))),
    )

    fun resale(role: FilmCraft, kind: CraftAssetKind): Int = invested(role, kind) / 2

    val liquidationValue: Long get() = levels.entries.sumOf { (role, assets) ->
        assets.keys.sumOf { kind -> resale(role, kind).toLong() }
    }

    fun remove(role: FilmCraft, kind: CraftAssetKind): CraftAssets {
        val remaining = levels[role].orEmpty() - kind
        val remainingRentals = rentals[role].orEmpty() - kind
        val remainingInvestment = investmentBasis[role].orEmpty() - kind
        return copy(
            autoRentalDisabled = autoRentalDisabled - rentalKey(role, kind),
            levels = if (remaining.isEmpty()) levels - role else levels + (role to remaining),
            rentals = if (remainingRentals.isEmpty()) rentals - role else rentals + (role to remainingRentals),
            investmentBasis = if (remainingInvestment.isEmpty()) investmentBasis - role else investmentBasis + (role to remainingInvestment),
        )
    }

    fun encode() = JSONObject().apply {
        put("autoRentalDisabled", org.json.JSONArray(autoRentalDisabled.sorted()))
        put("rentals", JSONObject().apply {
            rentals.forEach { (role, kinds) ->
                put(role.name, JSONObject().apply {
                    kinds.forEach { (kind, booking) ->
                        put(kind.name, JSONObject().put("renter", booking.renter).put("until", booking.untilDay).put("fee", booking.fee))
                    }
                })
            }
        })
        put("investmentBasis", JSONObject().apply {
            investmentBasis.forEach { (role, costs) ->
                put(role.name, JSONObject().apply { costs.forEach { (kind, cost) -> put(kind.name, cost) } })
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
        }.toMap(), FilmCraft.entries.mapNotNull { role ->
            val row = json?.optJSONObject("investmentBasis")?.optJSONObject(role.name) ?: return@mapNotNull null
            role to CraftAssetKind.entries.mapNotNull { kind ->
                row.optInt(kind.name, -1).takeIf { it > 0 }?.let { kind to it }
            }.toMap()
        }.toMap(), json?.optJSONArray("autoRentalDisabled")?.let { array ->
            (0 until array.length()).map { array.optString(it) }.toSet()
        } ?: emptySet())
    }
}

internal val Save.firstFilmReserve: Int
    get() = if (requiresOwnedCrew && career.completed == 0) 700 else 0

internal fun Save.craftSpendingCash(reserves: ProductionReserves = productionReserves()): Long =
    (reserves.cash.toLong() - reserves.payroll - firstFilmReserve).coerceAtLeast(0)

private fun Save.affordableCraftUpgrade(role: FilmCraft, kind: CraftAssetKind): Pair<CraftAssets, Int>? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay) != null) return null
    val next = CraftCapability.entries.getOrNull((craftAssets.level(role, kind)?.ordinal ?: -1) + 1) ?: return null
    val upgraded = craftAssets.upgrade(role, kind, next)
    val cost = marketCost(kind.investment(role, next),gameDay)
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
}

internal fun Save.sellCraftAsset(role: FilmCraft, kind: CraftAssetKind): Save? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay) != null) return null
    if (craftAssets.level(role, kind) == null) return null
    val proceeds = marketCost(craftAssets.resale(role, kind),gameDay)
    if (career.cash > Int.MAX_VALUE - proceeds) return null
    return copy(
        craftAssets = craftAssets.remove(role, kind),
        career = career.copy(cash = career.cash + proceeds),
    )
}

internal fun Save.craftRentalOffer(role: FilmCraft, kind: CraftAssetKind): CraftRental? {
    if (pending != null || slots.movies.isNotEmpty() || craftAssets.rental(role, kind, gameDay) != null) return null
    if (craftAssets.level(role, kind) == null) return null
    // Stable weekly demand: reopening the rental desk cannot reroll the price.
    val demand = kotlin.random.Random(career.seed xor (gameDay / 7) xor role.ordinal * 31 xor kind.ordinal).nextInt(75, 126)
    val fee = (marketCost(craftAssets.resale(role, kind),gameDay).toLong() * demand / 600).coerceAtLeast(1).toInt()
    val rival = career.rivals.filter { it.cash.toLong() >= fee + 100L }
        .maxByOrNull { it.cash } ?: return null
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

/** Weekly automatic rental pass; each accepted offer uses the updated rival balances. */
internal fun Save.autoRentCraftAssets(): Save {
    if (gameDay <= 0 || gameDay % 7 != 0 || pending != null || slots.movies.isNotEmpty()) return this
    var result = this
    for (role in FilmCraft.entries) {
        for (kind in CraftAssetKind.entries) {
            if (result.craftAssets.level(role, kind) == null || !result.craftAssets.autoRentalEnabled(role, kind)) continue
            val demand = kotlin.random.Random(career.seed xor gameDay xor (role.ordinal * 31 + kind.ordinal)).nextInt(100)
            if (demand >= 40) continue
            result = result.rentCraftAsset(role, kind) ?: result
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

