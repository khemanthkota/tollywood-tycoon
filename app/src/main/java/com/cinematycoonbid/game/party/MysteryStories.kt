package com.cinematycoonbid.game

import java.io.InputStream
import org.json.JSONArray
import org.json.JSONObject

/** Joins the data files of every playable Cinema Mystery story. A story that is not in index.json does not exist for players. */
internal object MysteryStories {
    private const val ROOT = "data/mystery/stories/"
    fun bundle(open: (String) -> InputStream): String {
        fun read(path: String) = JSONObject(open(ROOT + path).bufferedReader().use { it.readText() })
        val rows = read("index.json").getJSONArray("stories")
        val stories = JSONArray()
        for (i in 0 until rows.length()) {
            val row = rows.getJSONObject(i); val id = row.getString("id"); val scenarios = row.getJSONArray("scenarios")
            stories.put(JSONObject().put("story", read("$id/story.json")).put("roles", read("$id/roles.json")).put("clues", read("$id/clues.json"))
                .put("scenarios", JSONArray((0 until scenarios.length()).map { read("$id/scenarios/${scenarios.getString(it)}.json") })))
        }
        return JSONObject().put("stories", stories).toString()
    }
}
