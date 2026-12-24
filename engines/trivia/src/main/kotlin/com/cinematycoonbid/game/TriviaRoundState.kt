package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Question lifecycle and timing, independent of host sockets and player credentials. */
class TriviaRoundState {
    private var questions=emptyList<TriviaQuestion>()
    private var duration=30
    var index=-1; private set
    var revealed=false; private set
    var finished=false; private set
    var deadline=0L; private set
    var advanceAt=0L; private set
    val hasQuestion get()=index in questions.indices

    fun reset() {
        questions=emptyList();index=-1;revealed=false;finished=false;deadline=0L;advanceAt=0L;paused=false;pausedMillis=0L
    }
    fun start(deck:List<TriviaQuestion>,seconds:Int) { reset();questions=deck;duration=seconds }
    /** True if the transport should clear all player answers for the newly opened question. */
    fun next(now:Long):Boolean {
        advanceAt=0L
        if(index+1>=questions.size){finished=true;deadline=0L;return false}
        index++;revealed=false;deadline=now+duration*1000L;return true
    }
    fun reveal(now:Long):Int {
        if(!hasQuestion||revealed)error("No active unanswered question")
        revealed=true;deadline=0L;advanceAt=now+8000L
        return questions[index].correct
    }
    fun answerAvailable(now:Long)=hasQuestion&&!revealed&&!finished&&now<deadline
    fun snapshot(code:String,now:Long,scores:List<TriviaRoundRules.PublicScore>):JSONObject =
        TriviaRoundRules.snapshot(code,index,questions.size,finished,revealed,deadline,now,questions.getOrNull(index),scores)
    private var pausedMillis=0L
    fun save(now:Long):JSONObject=JSONObject().put("index",index).put("revealed",revealed).put("finished",finished).put("duration",duration)
        .put("remaining",if(deadline>0)(deadline-now).coerceAtLeast(0) else pausedMillis)
        .put("questions",JSONArray(questions.map{JSONObject().put("industry",it.industry).put("difficulty",it.difficulty).put("prompt",it.prompt)
            .put("options",JSONArray(it.options)).put("correct",it.correct).put("visual",it.visual).put("kind",it.kind).put("id",it.id)
            .put("category",it.category).put("language",it.language).put("topics",JSONArray(it.topics))}))
    /** Clocks stay stopped until [resumeClock], so no question runs out while the host is away. */
    fun restore(saved:JSONObject) {
        fun strings(a:JSONArray)=List(a.length()){a.getString(it)}
        val deck=saved.getJSONArray("questions")
        start(List(deck.length()){i->deck.getJSONObject(i).let{TriviaQuestion(it.getString("industry"),it.getString("difficulty"),it.getString("prompt"),
            strings(it.getJSONArray("options")),it.getInt("correct"),it.getString("visual"),it.getString("kind"),it.getString("id"),
            it.getString("category"),it.getString("language"),strings(it.getJSONArray("topics")))}},saved.getInt("duration"))
        index=saved.getInt("index");revealed=saved.getBoolean("revealed");finished=saved.getBoolean("finished")
        pausedMillis=saved.getLong("remaining");paused=hasQuestion&&!finished
    }
    private var paused=false
    fun resumeClock(now:Long) {
        if(!paused)return
        paused=false
        if(revealed)advanceAt=now+8000L else deadline=now+pausedMillis.coerceAtLeast(minOf(15,duration)*1000L)
        pausedMillis=0L
    }
}
