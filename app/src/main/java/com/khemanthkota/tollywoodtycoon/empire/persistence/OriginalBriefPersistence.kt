package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject

internal fun encodeOriginalBrief(brief: OriginalStoryBrief): JSONObject = JSONObject()
    .put("version", 1).put("genre", brief.genre.name).put("scope", brief.scope.name)
    .put("runtime", brief.runtime).put("work", JSONArray(brief.work))
    .put("locations", brief.locations).put("days", JSONArray(brief.days))
    .put("needs", JSONArray(brief.needs.map { it.name }.sorted()))
    .put("roles", JSONArray(brief.roles)).put("background", brief.background).put("signals", JSONArray(brief.signals))

internal fun decodeOriginalBrief(json: JSONObject): OriginalStoryBrief {
    require(json.getInt("version") == 1)
    fun ints(key: String): List<Int> = json.getJSONArray(key).let { a -> List(a.length(), a::getInt) }
    fun strings(key: String): List<String> = json.getJSONArray(key).let { a -> List(a.length(), a::getString) }
    return OriginalStoryBrief(Genre.valueOf(json.getString("genre")), StoryProductionScope.valueOf(json.getString("scope")),
        json.getInt("runtime"), ints("work"), json.getInt("locations"), ints("days"),
        strings("needs").map(FilmCraft::valueOf).toSet(), strings("roles"), json.getInt("background"), strings("signals"))
}
