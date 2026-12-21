package com.cinematycoonbid.game

import org.json.JSONObject

/** Question lifecycle and timing, independent of host sockets and player credentials. */
internal class TriviaRoundState {
    private var questions=emptyList<TriviaQuestion>()
    private var duration=30
    var index=-1; private set
    var revealed=false; private set
    var finished=false; private set
    var deadline=0L; private set
    var advanceAt=0L; private set
    val hasQuestion get()=index in questions.indices

    fun reset() {
        questions=emptyList();index=-1;revealed=false;finished=false;deadline=0L;advanceAt=0L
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
}
