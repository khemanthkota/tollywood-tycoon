package com.cinematycoonbid.game

import org.json.JSONObject

/** Per-player trivia response and score; reconnecting reuses the same instance. */
class TriviaScoreCard(val name:String) {
    var score=0; private set
    var answer=-1; private set
    private var credited=false
    fun nextQuestion(){answer=-1;credited=false}
    fun submit(value:Int){
        if(answer>=0||credited)error("Answer unavailable")
        if(value !in 0..3)error("Invalid answer")
        answer=value
    }
    fun reveal(correct:Int){
        if(credited)return
        score+=TriviaRoundRules.pointsFor(answer,correct)
        credited=true
    }
    fun publicScore()=TriviaRoundRules.PublicScore(name,score,answer>=0)
    fun save():JSONObject=JSONObject().put("name",name).put("score",score).put("answer",answer).put("credited",credited)
    companion object {
        fun restore(saved:JSONObject)=TriviaScoreCard(saved.getString("name")).apply {
            score=saved.getInt("score");answer=saved.getInt("answer");credited=saved.getBoolean("credited")
        }
    }
}
