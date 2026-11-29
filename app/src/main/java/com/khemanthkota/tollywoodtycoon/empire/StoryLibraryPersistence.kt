package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray

internal object StoryLibraryPersistence {
    fun encode(library: StoryLibrary): JSONArray = JSONArray(library.owned.map { it.name })

    fun decode(items: JSONArray?): StoryLibrary {
        if (items == null) return StoryLibrary()
        return StoryLibrary((0 until items.length()).mapNotNull { StoryScript.fromSave(items.optString(it)) }.toSet())
    }
}
