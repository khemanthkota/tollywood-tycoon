package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

data class FilmPerformance(
    val approvedBudget: Int,
    val leadAppeal: Int,
    val storyFit: String?,
    val audienceResponse: String?,
    val demandPercent: Int?,
    val screenCount: Int?,
    val occupancyPercent: Int?,
    val competingReleases: Int?,
    val directStreaming: Boolean,
    val studioSharePercent: Int,
    val costItems: Map<String, Int> = emptyMap(),
) {
    internal fun encode() = JSONObject()
        .put("budget", approvedBudget).put("appeal", leadAppeal).put("storyFit", storyFit)
        .put("response", audienceResponse).put("demand", demandPercent).put("screens", screenCount)
        .put("occupancy", occupancyPercent).put("rivals", competingReleases)
        .put("direct", directStreaming).put("studioShare", studioSharePercent).put("costItems", JSONObject(costItems))

    internal companion object {
        fun decode(value: JSONObject?): FilmPerformance? {
            if (value == null) return null
            fun number(key: String) = value.optInt(key, -1).takeIf { it >= 0 }
            fun phrase(key: String) = value.optString(key).takeIf { it.isNotBlank() }
            return FilmPerformance(value.getInt("budget"), value.getInt("appeal"), phrase("storyFit"),
                phrase("response"), number("demand"), number("screens"), number("occupancy"),
                number("rivals"), value.optBoolean("direct"), value.getInt("studioShare"),
                value.optJSONObject("costItems")?.let { items -> items.keys().asSequence().associateWith { items.getInt(it) } }.orEmpty())
        }
    }
}

internal fun FilmProfitAndLoss.additionalGrossToBreakEven(sharePercent: Int?): Long? {
    if (recognizedProfit >= 0) return 0
    if (sharePercent != null && sharePercent > 0) {
        return (-recognizedProfit * 100 + sharePercent - 1) / sharePercent
    }
    if (studioBoxOfficeShare <= 0 || theatricalGross <= 0) return null
    // Old saves retain the actual gross and studio receipts, so this is an estimate.
    return (-recognizedProfit * theatricalGross + studioBoxOfficeShare - 1) / studioBoxOfficeShare
}
