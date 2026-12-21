package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject

internal object StoryLibraryPersistence {
    fun encode(library: StoryLibrary): JSONArray = JSONArray(library.owned.map { it.name }).apply {
        for ((script, amount) in library.unallocatedRights) {
            put(JSONObject().put("script", script.name).put("paidRights", amount))
        }
    }

    fun decode(items: JSONArray?): StoryLibrary {
        if (items == null) return StoryLibrary()
        val owned = (0 until items.length()).mapNotNull { StoryScript.fromSave(items.optString(it)) }.toSet()
        val unallocated = (0 until items.length()).mapNotNull { index ->
            val record = items.optJSONObject(index) ?: return@mapNotNull null
            val script = StoryScript.fromSave(record.optString("script")) ?: return@mapNotNull null
            val amount = record.optInt("paidRights")
            (script to amount).takeIf { script in owned && amount > 0 }
        }.toMap()
        return StoryLibrary(owned, unallocated)
    }
}
