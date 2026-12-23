package com.cinematycoonbid.game

import java.io.InputStream
import org.json.JSONArray
import org.json.JSONObject

/** Ten small categories with one Tollywood question each, enough for a complete party round. */
internal object TriviaTestAssets {
    private val categories = List(10) { "cat${'a' + it}" }
    fun open(path: String): InputStream = if (path == "trivia/manifest.json") {
        JSONObject().put("categories", JSONArray(categories.map {
            JSONObject().put("id", it).put("name", it).put("file", "categories/$it.json")
        })).toString().byteInputStream()
    } else {
        val id = path.removePrefix("trivia/categories/").removeSuffix(".json")
        val n = categories.indexOf(id).also { require(it >= 0) { "Unexpected asset $path" } }
        JSONArray(listOf(JSONObject().put("id", id).put("category", id).put("industry", "tollywood").put("difficulty", "hard")
            .put("question", "Who directed Film ${n + 1}?").put("answer", "Arun $n").put("topics", JSONArray(listOf("film $n")))
            .put("options", JSONArray(listOf("Arun $n", "Meena $n", "Ravi $n", "Gita $n"))))).toString().byteInputStream()
    }
}
