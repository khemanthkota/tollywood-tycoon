package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream

/** Question data decoding and scoring, independent of LAN connections. */
object TriviaRoundRules {
    private const val ROOT="trivia/"
    private val categoryFile=Regex("categories/[a-z_]+\\.json")
    private fun text(openAsset: (String) -> InputStream, path:String)=openAsset(ROOT+path).bufferedReader().use{it.readText()}
    private fun manifestRows(manifest:JSONObject):List<JSONObject> {
        val rows=manifest.getJSONArray("categories")
        return (0 until rows.length()).map(rows::getJSONObject).onEach {
            require(categoryFile.matches(it.getString("file"))) { "Unexpected trivia category file" }
        }
    }
    /** An unreadable category file leaves that category empty, so selection reports it instead of hiding it. */
    fun loadBank(openAsset: (String) -> InputStream): TriviaBank {
        val rows=manifestRows(JSONObject(text(openAsset,"manifest.json")))
        val questions=rows.flatMap { row->
            runCatching {
                val arr=JSONArray(text(openAsset,row.getString("file")))
                (0 until arr.length()).map { question(arr.getJSONObject(it)) }
            }.getOrDefault(emptyList())
        }
        return TriviaBank(rows.map { TriviaCategory(it.getString("id"),it.getString("name")) },questions)
    }
    private fun question(item:JSONObject):TriviaQuestion {
        val options=item.getJSONArray("options").let { a->(0 until a.length()).map(a::getString) }
        val topics=item.optJSONArray("topics")?.let { a->(0 until a.length()).map(a::getString) }.orEmpty()
        return TriviaQuestion(item.getString("industry"),item.getString("difficulty"),item.getString("question"),options,
            options.indexOf(item.getString("answer")),id=item.getString("id"),category=item.getString("category"),
            language=item.optString("language"),topics=topics)
    }
    /** The whole bank as one JSON document for the solo game page, which cannot read local files itself. */
    fun bundle(openAsset: (String) -> InputStream): String {
        val manifest=text(openAsset,"manifest.json")
        val parts=manifestRows(JSONObject(manifest)).map { row->
            val body=runCatching { text(openAsset,row.getString("file")) }.getOrDefault("[]")
            JSONObject.quote(row.getString("id"))+":"+body
        }
        return "{\"manifest\":"+manifest+",\"categories\":{"+parts.joinToString(",")+"}}"
    }
    fun historyToJson(history:TriviaHistory):String =
        JSONObject().put("seen",JSONArray(history.seen)).put("recent",JSONArray(history.recent)).toString()
    fun historyFromJson(text:String?):TriviaHistory = runCatching {
        val json=JSONObject(text.orEmpty())
        fun ids(key:String)=json.optJSONArray(key)?.let { a->(0 until a.length()).map(a::getString) }.orEmpty()
        TriviaHistory(ids("seen"),ids("recent"))
    }.getOrDefault(TriviaHistory())
    data class PublicScore(val name:String,val score:Int,val answered:Boolean)
    fun snapshot(code:String,index:Int,total:Int,finished:Boolean,revealed:Boolean,deadline:Long,
        now:Long,question:TriviaQuestion?,scores:List<PublicScore>):JSONObject {
        val players=JSONArray()
        scores.sortedWith(compareByDescending<PublicScore>{it.score}.thenBy{it.name}).forEach{
            players.put(JSONObject().put("name",it.name).put("score",it.score).put("answered",it.answered))
        }
        return JSONObject().put("type","trivia_state").put("code",code).put("index",index).put("total",total)
            .put("finished",finished).put("revealed",revealed).put("deadline",if(deadline>0)deadline else JSONObject.NULL)
            .put("remainingMs",(deadline-now).coerceAtLeast(0L))
            .put("question",question?.prompt?:JSONObject.NULL).put("options",JSONArray(question?.options.orEmpty()))
            .put("category",question?.category.orEmpty()).put("visual",question?.visual.orEmpty()).put("questionType",question?.kind?:"text")
            .put("correct",if(revealed&&question!=null)question.correct else JSONObject.NULL).put("players",players)
    }
    fun pointsFor(answer: Int, correct: Int): Int = if(answer==correct)100 else 0
}
