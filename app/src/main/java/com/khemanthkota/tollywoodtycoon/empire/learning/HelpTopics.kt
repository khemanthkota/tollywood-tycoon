package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** One question and answer from the help list shared with the web games. */
internal data class HelpTopic(val game: String, val group: String, val question: String, val answer: String,
    val keywords: String = "", val id: String = "", val control: String = "")

internal data class HelpGuide(val title: String, val goal: String, val steps: List<String>)

internal class HelpBook(val guides: Map<String, HelpGuide>, val topics: List<HelpTopic>) {
    fun game(game: String): Map<String, List<HelpTopic>> = topics.filter { it.game == game }.groupBy { it.group }
    fun answer(id: String): String? = topics.firstOrNull { it.id == id }?.answer

    /** Every word the player types must match. Words in the question count for more than words in the answer. */
    fun search(text: String, game: String): List<HelpTopic> {
        val all = words(text)
        val keys = all.filter { it !in filler }.ifEmpty { all }
        if (keys.isEmpty()) return emptyList()
        return topics.filter { it.game == game }.mapNotNull { topic ->
            val title = words(topic.question)
            val rest = words("${topic.answer} ${topic.keywords} ${topic.group}")
            var score = 0
            for (key in keys) score += when {
                key in title -> 4
                title.any { it.startsWith(key) } -> 3
                rest.any { it.startsWith(key) } -> 1
                else -> return@mapNotNull null
            }
            topic to score
        }.sortedByDescending { it.second }.map { it.first }
    }

    companion object {
        const val ASSET = "scripts/help/topics.js"
        private val filler = "what does do is the a an how i can to my of for in it button mean use are we and".split(" ").toSet()
        private fun words(text: String) = text.lowercase().split(Regex("[^\\p{L}\\p{N}%]+")).filter { it.isNotEmpty() }

        /** The file is a script for the web pages. The list itself is the JSON between the outer braces. */
        fun parse(script: String): HelpBook {
            val json = JSONObject(script.substring(script.indexOf('{'), script.lastIndexOf('}') + 1))
            val guides = json.getJSONObject("guides")
            val topics = json.getJSONArray("topics")
            return HelpBook(
                guides.keys().asSequence().associateWith { name ->
                    val guide = guides.getJSONObject(name)
                    val steps = guide.getJSONArray("steps")
                    HelpGuide(guide.getString("title"), guide.getString("goal"), (0 until steps.length()).map(steps::getString))
                },
                (0 until topics.length()).map(topics::getJSONObject).map {
                    HelpTopic(it.getString("game"), it.getString("group"), it.getString("q"), it.getString("a"),
                        it.optString("k"), it.optString("id"), it.optString("control"))
                },
            )
        }
    }
}
