package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream

/** Question data decoding and scoring, independent of LAN connections. */
internal object TriviaRoundRules {
    fun loadBank(openAsset: (String) -> InputStream): List<TriviaQuestion> {
        val raw=openAsset("data/trivia-lan-bank.json").bufferedReader().use{it.readText()}
        val arr=JSONArray(raw)
        return (0 until arr.length()).map { i->
            val item=arr.getJSONObject(i);val options=item.getJSONArray("options")
            TriviaQuestion(item.getString("industry"), item.getString("difficulty"), item.getString("question"),
                (0 until options.length()).map { options.getString(it) }, item.getInt("correct"),
                item.optString("visual"), item.optString("type","text"))
        }
    }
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
            .put("visual",question?.visual.orEmpty()).put("questionType",question?.kind?:"text")
            .put("correct",if(revealed&&question!=null)question.correct else JSONObject.NULL).put("players",players)
    }
    fun pointsFor(answer: Int, correct: Int): Int = if(answer==correct)100 else 0
}
