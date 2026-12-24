package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

enum class CraftCapability(val label: String) {
    BASIC("Basic"), STANDARD("Standard"), PROFESSIONAL("Professional"), PREMIUM("Premium"), WORLD_CLASS("World-class")
}

enum class CraftAssetKind(val label: String, private val legacyPriceFactor: Int, private val firstUpkeep: Int, private val firstSaving: Int) {
    EQUIPMENT("Equipment", 3, 0, 20), FACILITY("Facility", 5, 1, 15);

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

    /** Yearly cost of keeping this asset working. */
    fun upkeep(level: CraftCapability) = firstUpkeep + level.ordinal
    /** Percent off an outside crew's fee: the first purchase saves most, and each upgrade adds 5. */
    fun crewSaving(level: CraftCapability) = firstSaving + 5 * level.ordinal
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

/** [spareTime] bookings are automatic. They only use hours the studio does not need, so its own films keep the gear. */
data class CraftRental(val renter: String, val untilDay: Int, val fee: Int, val spareTime: Boolean = false)

data class CraftAssets(
    val levels: Map<FilmCraft, Map<CraftAssetKind, CraftCapability>> = emptyMap(),
    val rentals: Map<FilmCraft, Map<CraftAssetKind, CraftRental>> = emptyMap(),
    private val investmentBasis: Map<FilmCraft, Map<CraftAssetKind, Int>> = emptyMap(),
    private val autoRentalDisabled: Set<String> = emptySet(),
    /** Percent each worn craft can still do. Crafts that are not listed work fully. Worked out from building care, never saved. */
    val performance: Map<FilmCraft, Int> = emptyMap(),
) {
    private fun rentalKey(role: FilmCraft, kind: CraftAssetKind) = role.name + ":" + kind.name
    fun autoRentalEnabled(role: FilmCraft, kind: CraftAssetKind) = rentalKey(role, kind) !in autoRentalDisabled
    fun withAutoRental(role: FilmCraft, kind: CraftAssetKind, enabled: Boolean): CraftAssets =
        copy(autoRentalDisabled = if (enabled) autoRentalDisabled - rentalKey(role, kind) else autoRentalDisabled + rentalKey(role, kind))

    fun rental(role: FilmCraft, kind: CraftAssetKind, day: Int): CraftRental? =
        rentals[role]?.get(kind)?.takeIf { day < it.untilDay }

    fun busyRoles(day: Int): Set<FilmCraft> = rentals.filterValues { kinds ->
        kinds.values.any { day < it.untilDay && !it.spareTime }
    }.keys

    /** What the studio can use for its own films: a craft with anything rented out is left out. */
    fun available(day: Int): CraftAssets = busyRoles(day).let { if (it.isEmpty()) this else copy(levels = levels - it) }

    fun rent(role: FilmCraft, kind: CraftAssetKind, rental: CraftRental): CraftAssets =
        copy(rentals = rentals + (role to (rentals[role].orEmpty() + (kind to rental))))

    val upkeep get() = levels.values.sumOf { assets -> assets.entries.sumOf { (kind, level) -> kind.upkeep(level) } }

    fun level(role: FilmCraft, kind: CraftAssetKind): CraftCapability? = levels[role]?.get(kind)

    private fun working(role: FilmCraft, amount: Int): Int = amount * (performance[role] ?: 100) / 100

    fun bonus(role: FilmCraft): Int = working(role, levels[role].orEmpty().values.sumOf { it.ordinal + 1 })

    /** Percent off an outside crew's fee when it works with the studio's own equipment and rooms. */
    fun crewSaving(role: FilmCraft): Int = working(role, levels[role].orEmpty().entries.sumOf { (kind, level) -> kind.crewSaving(level) })

    /** Percent off a film's core running costs. Grows with the workspaces the studio owns, up to 40. */
    val operationsSaving: Int get() =
        levels.entries.sumOf { (role, assets) -> assets[CraftAssetKind.FACILITY]?.let { working(role, 60 + 25 * it.ordinal) } ?: 0 } / (4 * FilmCraft.entries.size)

    private fun invested(role: FilmCraft, kind: CraftAssetKind): Int {
        val level = level(role, kind) ?: return 0
        return investmentBasis[role]?.get(kind) ?: kind.legacyInvestment(role, level)
    }

    /** What the studio has paid for this craft's equipment and room. */
    fun value(role: FilmCraft): Int = CraftAssetKind.entries.sumOf { invested(role, it) }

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
                        put(kind.name, JSONObject().put("renter", booking.renter).put("until", booking.untilDay).put("fee", booking.fee).put("spareTime", booking.spareTime))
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
                kind to CraftRental(saved.optString("renter"), saved.optInt("until"), saved.optInt("fee"), saved.optBoolean("spareTime"))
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

