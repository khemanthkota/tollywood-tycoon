package com.cinematycoonbid.game

import org.json.JSONArray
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
    fun pointsFor(answer: Int, correct: Int): Int = if(answer==correct)100 else 0
}
