package com.cinematycoonbid.game

import org.json.JSONArray
import org.json.JSONObject

/** Player names and team assignments separate from sockets and reconnect credentials. */
class CodewordsRoster {
    private val names=linkedMapOf<String,String>()
    private val roles=linkedMapOf<String,String>()
    val size get()=names.size
    fun reset(){names.clear();roles.clear()}
    fun role(id:String):String?=roles[id]
    fun register(id:String,name:String,automatic:Boolean) {
        if(size>=24)error("Room full")
        if(name.isBlank())error("Enter your name to join")
        names[id]=name
        roles[id]=if(automatic)CodewordsRules.automaticRole(roles.values) else "player"
    }
    fun assign(id:String,role:String){
        if(!names.containsKey(id))error("Player not found")
        if(role !in listOf("player","red","blue","redCaptain","blueCaptain"))error("Invalid role")
        if(role.endsWith("Captain")&&roles.any{it.key!=id&&it.value==role})error("Captain already assigned")
        roles[id]=role
    }
    fun publicMembers(online:(String)->Boolean):List<CodewordsRules.PublicMember> =
        names.map{(id,name)->CodewordsRules.PublicMember(id,name,roles[id]?:"player",online(id))}
    fun save():JSONArray=JSONArray().apply{names.forEach{(id,name)->put(JSONObject().put("id",id).put("name",name).put("role",roles[id]?:"player"))}}
    fun restore(saved:JSONArray) {
        reset()
        for(i in 0 until saved.length())saved.getJSONObject(i).let{names[it.getString("id")]=it.getString("name");roles[it.getString("id")]=it.getString("role")}
    }
}
