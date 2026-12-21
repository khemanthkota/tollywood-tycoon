package com.khemanthkota.tollywoodtycoon.empire

internal data class AssetRentalQuote(val renter: String, val startDay: Int, val days: Int, val fee: Int) {
    val endDay: Int get() = startDay + days
}

internal fun AssetEconomy.rentalQuote(asset: StudioAsset, day: Int, days: Int): AssetRentalQuote? {
    require(days in listOf(10, 20, 30))
    if (assets.none { it == asset } || asset.owner != "player" || asset.auction ||
        asset.debt > 0 || asset.bookedUntil > day) return null
    val fee = (asset.value.toLong() * days / 300).coerceAtLeast(1).toInt()
    val renter = balances.entries.filter { it.key != "player" && it.value.toLong() >= fee + 100L }
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()?.key ?: return null
    return AssetRentalQuote(renter, day, days, fee)
}
