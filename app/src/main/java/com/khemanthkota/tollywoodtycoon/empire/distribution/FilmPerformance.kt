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
    val originalApprovedBudget: Int = approvedBudget,
    val prepaidStoryRights: Int = 0,
) {
    internal fun encode() = JSONObject()
        .put("prepaidStoryRights", prepaidStoryRights).put("budget", approvedBudget).put("originalApprovedBudget", originalApprovedBudget).put("appeal", leadAppeal).put("storyFit", storyFit)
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
                value.optJSONObject("costItems")?.let { items -> items.keys().asSequence().associateWith { items.getInt(it) } }.orEmpty(),
                originalApprovedBudget = value.optInt("originalApprovedBudget", value.getInt("budget")),
                prepaidStoryRights = value.optInt("prepaidStoryRights").coerceAtLeast(0))
        }
    }
}

