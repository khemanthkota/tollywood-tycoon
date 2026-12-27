package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** One transport-independent Codewords board. Caller authorizes and serializes actions. */
class CodewordsRoundState {
    private var cards=JSONArray()
    var autoAssign=true
    var turn="red"; private set
    var winner=""; private set
    private var note=""
    /** Someone has played on this board and nobody has won yet. */
    val inProgress get()=cards.length()>0&&winner.isEmpty()&&(revealSeq>0||clue.isNotEmpty()||turn!="red")
    private var clue=""
    private var clueCount=0
    private var clueTeam=""
    var revealSeq=0; private set
    private var revealKind=""
    private var revealIndex=-1

    fun reset() {
        cards=JSONArray(); autoAssign=true; turn="red"; winner=""; note=""
        clearClue(); revealSeq=0; revealKind=""; revealIndex=-1
    }
    fun start(board:JSONArray, automatic:Boolean) {
        reset(); cards=board; autoAssign=automatic; note="Red starts. Captains give clues."
    }
    private fun clearClue(){clue="";clueCount=0;clueTeam=""}
    fun submitClue(word:String,count:Int) {
        if(word.isBlank()||word.length>40||word.contains(Regex("\\s")))error("Enter one clue word (up to 40 characters)")
        if(count !in 0..9)error("Clue number must be between 0 and 9")
        clue=word;clueCount=count;clueTeam=turn
        note=turn.uppercase()+" captain clue: "+word+" · "+count
    }
    fun endTurn(){turn=CodewordsRules.otherTeam(turn);note="Turn ended";clearClue()}
    fun guess(index:Int) {
        val reveal=CodewordsRules.reveal(cards,index,turn)
        revealSeq++;revealIndex=index;revealKind=reveal.kind
        turn=reveal.turn;winner=reveal.winner;note=reveal.note
        if(reveal.clearClue)clearClue()
    }
    fun snapshot(code:String,secret:Boolean,members:List<CodewordsRules.PublicMember>):JSONObject =
        CodewordsRules.snapshot(code,cards,secret,turn,winner,note,revealSeq,revealKind,revealIndex,
            clue,clueCount,clueTeam,autoAssign,members)
    /** Contains the secret colors. Only for the host phone's private storage. */
    fun save():JSONObject=JSONObject().put("cards",JSONArray(cards.toString())).put("autoAssign",autoAssign).put("turn",turn).put("winner",winner)
        .put("note",note).put("clue",clue).put("clueCount",clueCount).put("clueTeam",clueTeam)
        .put("revealSeq",revealSeq).put("revealKind",revealKind).put("revealIndex",revealIndex)
    fun restore(saved:JSONObject) {
        cards=saved.getJSONArray("cards");autoAssign=saved.getBoolean("autoAssign");turn=saved.getString("turn");winner=saved.getString("winner")
        note=saved.getString("note");clue=saved.getString("clue");clueCount=saved.getInt("clueCount");clueTeam=saved.getString("clueTeam")
        revealSeq=saved.getInt("revealSeq");revealKind=saved.getString("revealKind");revealIndex=saved.getInt("revealIndex")
    }
}
