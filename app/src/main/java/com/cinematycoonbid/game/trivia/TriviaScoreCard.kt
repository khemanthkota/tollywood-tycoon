package com.cinematycoonbid.game

/** Per-player trivia response and score; reconnecting reuses the same instance. */
internal class TriviaScoreCard(val name:String) {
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
}
