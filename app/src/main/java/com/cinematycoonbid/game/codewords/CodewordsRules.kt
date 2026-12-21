package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject
import java.util.Random

/** Board rules do not know about WebSockets, credentials, room membership or clocks. */
internal object CodewordsRules {
    data class Reveal(val kind: String, val turn: String, val winner: String, val note: String, val clearClue: Boolean)

    fun newBoard(names: JSONArray, random: Random): JSONArray {
        if(names.length()!=25)error("Exactly 25 words required")
        val clean=mutableSetOf<String>()
        for(i in 0 until 25){
            val word=names.optString(i).trim()
            if(word.isBlank()||word.length>60||!clean.add(word))error("Invalid or duplicate word")
        }
        val colors=(List(9){"red"}+List(8){"blue"}+List(7){"neutral"}+listOf("assassin")).toMutableList()
        java.util.Collections.shuffle(colors,random)
        return JSONArray().also { cards ->
            clean.forEachIndexed { i,name->cards.put(JSONObject().put("name",name).put("color",colors[i]).put("open",false)) }
        }
    }

    fun visibleCards(board: JSONArray, secret: Boolean): JSONArray = JSONArray().also { cards ->
        for(i in 0 until board.length()){
            val c=board.getJSONObject(i)
            cards.put(JSONObject().put("name",c.getString("name")).put("open",c.getBoolean("open"))
                .put("color",if(secret||c.getBoolean("open"))c.getString("color") else JSONObject.NULL))
        }
    }
    fun automaticRole(roles: Collection<String>): String {
        val redCount=roles.count{it=="red"||it=="redCaptain"}
        val blueCount=roles.count{it=="blue"||it=="blueCaptain"}
        val team=if(redCount<=blueCount)"red" else "blue"
        return if(!roles.contains(team+"Captain"))team+"Captain" else team
    }

    fun otherTeam(turn: String) = if(turn=="red")"blue" else "red"

    fun reveal(board: JSONArray, index: Int, turn: String): Reveal {
        if(index !in 0..24)error("Invalid card")
        val card=board.getJSONObject(index)
        if(card.getBoolean("open"))error("Card already revealed")
        card.put("open",true)
        val color=card.getString("color")
        val kind=when(color){"assassin"->"black";"neutral"->"neutral";turn->"correct";else->"opponent"}
        return when {
            color=="assassin" -> Reveal(kind,turn,otherTeam(turn),"Black card! "+otherTeam(turn)+" wins",false)
            (color=="red"||color=="blue")&&(0 until 25).none {
                val x=board.getJSONObject(it);x.getString("color")==color&&!x.getBoolean("open")
            } -> Reveal(kind,turn,color,color+" team completed all cards!",false)
            color!=turn -> Reveal(kind,otherTeam(turn),"","Wrong card. Turn switched",true)
            else -> Reveal(kind,turn,"","Correct! Guess again or end turn",false)
        }
    }
}
