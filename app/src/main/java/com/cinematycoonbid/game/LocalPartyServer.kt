package com.cinematycoonbid.game

import com.khemanthkota.tollywoodtycoon.empire.CineCredits

import android.content.Context
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import fi.iki.elonen.NanoHTTPD
import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.server.WebSocketServer
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.InetSocketAddress
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** In-memory LAN-only party server. Host device and all players must share a reachable LAN. */
class LocalPartyServer internal constructor(private val openAsset: (String) -> InputStream) {
    private var networkContext: Context? = null
    private var lanRegistration: PartyLanDiscovery.Registration? = null
    constructor(context: Context) : this({ filename -> context.assets.open(filename) }) { networkContext = context.applicationContext }

    private val random = SecureRandom()
    private val players = linkedMapOf<String, Player>()
    private val sessions = ConcurrentHashMap<WebSocket, String>()
    private var host: WebSocket? = null
    private var bidHostToken = ""
    private var bidHostResumeUntil = 0L
    private var room = ""
    private var mode = "manual"
    private var seconds = 30
    private var phase = "lobby"
    private var tvControlEnabled = false
    private var lot: JSONObject? = null
    private var highId: String? = null
    private var highAmount = 0
    private var deadline = 0L
    private val history = JSONArray()
    private val usedLots = mutableSetOf<String>()
    private var results: JSONArray? = null
    private var running = false
    private val socketStarted = CountDownLatch(1)
    private val socketStartupError = AtomicReference<Exception?>(null)

    private val codeScreens=linkedSetOf<WebSocket>()
    private val bidScreens=linkedSetOf<WebSocket>()
    private var codeHost:WebSocket?=null
    private var codeRoom=""
    private val codeGuests=linkedMapOf<WebSocket,String>()
    private val codeTokens=linkedMapOf<String,String>()
    private val codeNames=linkedMapOf<String,String>()
    private val codeRoles=linkedMapOf<String,String>()
    private var codeAutoAssign=true
    private val codeConnections=linkedMapOf<WebSocket,String>()
    private var codeCards=JSONArray()
    private var codeTurn="red"
    private var codeWinner=""
    private var codeNote=""
    private var codeClue=""
    private var codeClueCount=0
    private var codeClueTeam=""
    private var codeRevealSeq=0
    private var codeRevealKind=""
    private var codeRevealIndex=-1
    private fun codeReset(){codeHost=null;codeRoom="";codeGuests.clear();codeTokens.clear();codeNames.clear();codeRoles.clear();codeConnections.clear();codeAutoAssign=true;codeScreens.clear();codeCards=JSONArray();codeTurn="red";codeWinner="";codeNote="";codeClue="";codeClueCount=0;codeClueTeam="";codeRevealSeq=0;codeRevealKind="";codeRevealIndex=-1}
    private fun codeState(secret:Boolean):JSONObject {
        val cards=JSONArray()
        for(i in 0 until codeCards.length()){
            val c=codeCards.getJSONObject(i)
            cards.put(JSONObject().put("name",c.getString("name")).put("open",c.getBoolean("open"))
                .put("color",if(secret||c.getBoolean("open"))c.getString("color") else JSONObject.NULL))
        }
        return JSONObject().put("type","code_state").put("code",codeRoom).put("cards",cards)
            .put("turn",codeTurn).put("winner",codeWinner).put("note",codeNote)
            .put("revealSeq",codeRevealSeq).put("revealKind",codeRevealKind).put("revealIndex",codeRevealIndex)
            .put("clue",codeClue).put("clueCount",codeClueCount).put("clueTeam",codeClueTeam)
            .put("autoAssign",codeAutoAssign)
            .put("members",JSONArray().apply { codeNames.forEach { (id,name)->put(JSONObject().put("id",id).put("name",name).put("role",codeRoles[id]?: "player").put("online",codeConnections.containsValue(id))) } })
    }
    private fun codeBroadcast(){
        send(codeHost,codeState(false))
        codeScreens.forEach { send(it,codeState(false)) }
        codeGuests.forEach { (c,role)->send(c,codeState(role=="redCaptain"||role=="blueCaptain")) }
        if (universalParty?.code == codeRoom) broadcastParty()
    }
    private fun codeHandle(c:WebSocket,m:JSONObject):Boolean {
        val type=m.optString("type")
        if(!type.startsWith("code_"))return false
        when(type){
            "code_create"->{
                if(sessions.containsKey(c)||codeGuests.containsKey(c))error("Already in a room")
                val nextRoom = gameRoomCode(m, UniversalPartySession.Game.CODEWORDS)
                // Authenticated shared host may reattach to the same round without resetting the board.
                if(codeHost!=null){
                    require(m.optString("partyToken").isNotBlank() && nextRoom == codeRoom) { "Codewords room already active" }
                    codeHost=c;send(c,JSONObject().put("type","code_created").put("code",codeRoom));codeBroadcast();return true
                }
                val names=m.optJSONArray("names")?:error("Missing words")
                if(names.length()!=25)error("Exactly 25 words required")
                val clean=mutableSetOf<String>()
                for(i in 0 until 25){
                    val word=names.optString(i).trim()
                    if(word.isBlank()||word.length>60||!clean.add(word))error("Invalid or duplicate word")
                }
                codeReset();codeAutoAssign=m.optBoolean("autoAssign",true);codeHost=c;codeRoom=nextRoom
                val colors=(List(9){"red"}+List(8){"blue"}+List(7){"neutral"}+listOf("assassin")).toMutableList()
                java.util.Collections.shuffle(colors,random)
                clean.forEachIndexed { i,name->codeCards.put(JSONObject().put("name",name).put("color",colors[i]).put("open",false)) }
                codeNote="Red starts. Captains give clues."
                send(c,JSONObject().put("type","code_created").put("code",codeRoom))
                codeBroadcast()
            }
            "code_watch"->{
                if(codeHost==null||m.optString("code")!=codeRoom)error("Room not found")
                if(codeScreens.size>=5)error("Too many TV displays")
                if(c==codeHost||codeGuests.containsKey(c))error("Already in this room")
                codeScreens.add(c);send(c,codeState(false))
            }
            "code_join"->{
                if(codeHost==null||m.optString("code")!=codeRoom)error("Room not found")
                if(sessions.containsKey(c)||c==codeHost||codeScreens.contains(c))error("Already in another room")
                val member=partyMember(m,UniversalPartySession.Game.CODEWORDS,codeRoom)
                val token=member?.token ?: m.optString("token")
                val existingId=token.takeIf{it.isNotBlank()}?.let { credential ->
                    codeTokens.entries.firstOrNull { it.value==credential }?.key
                        ?: if(member != null) null else error("Reconnect credential is invalid")
                }
                val id=existingId?:member?.id?:UUID.randomUUID().toString()
                if(existingId==null){
                    if(codeNames.size>=24)error("Room full")
                    val name=member?.name ?: m.optString("name").trim().take(32)
                    if(name.isBlank())error("Enter your name to join")
                    codeNames[id]=name
                    val assigned=if(!codeAutoAssign)"player" else {
                        val redCount=codeRoles.values.count{it=="red"||it=="redCaptain"}
                        val blueCount=codeRoles.values.count{it=="blue"||it=="blueCaptain"}
                        val team=if(redCount<=blueCount)"red" else "blue"
                        if(!codeRoles.values.contains(team+"Captain"))team+"Captain" else team
                    }
                    codeRoles[id]=assigned
                    codeTokens[id]=member?.token ?: UUID.randomUUID().toString()
                }
                val previousSockets=codeConnections.filterValues{it==id}.keys.toList()
                previousSockets.forEach{ codeConnections.remove(it);codeGuests.remove(it) }
                codeConnections[c]=id
                codeGuests[c]=codeRoles[id]?: "player"
                send(c,JSONObject().put("type","code_joined").put("role",codeRoles[id]).put("token",codeTokens.getValue(id)))
                codeBroadcast()
            }
            "code_assignment_mode"->{
                if(c!=codeHost)error("Only the organizer can change assignment mode")
                codeAutoAssign=m.optBoolean("autoAssign",true)
                codeBroadcast()
            }
            "code_assign"->{
                if(c!=codeHost)error("Only the organizer can assign roles")
                val id=m.optString("id")
                if(!codeNames.containsKey(id))error("Player not found")
                val role=m.optString("role")
                if(role !in listOf("player","red","blue","redCaptain","blueCaptain"))error("Invalid role")
                if(role.endsWith("Captain")&&codeRoles.any{it.key!=id&&it.value==role})error("Captain already assigned")
                codeRoles[id]=role
                codeConnections.forEach { (socket,memberId)->
                    if(memberId==id){
                        codeGuests[socket]=role
                        send(socket,JSONObject().put("type","code_joined").put("role",role).put("token",codeTokens.getValue(id)))
                    }
                }
                codeBroadcast()
            }
            "code_clue"->{
                if(codeHost==null||codeWinner.isNotEmpty())error("No active game")
                if(c!=codeHost&&codeGuests[c]!=codeTurn+"Captain")error("Only the current team captain can submit a clue")
                val clue=m.optString("clue").trim()
                val count=m.optInt("count",-1)
                if(clue.isBlank()||clue.length>40||clue.contains(Regex("\\s")))error("Enter one clue word (up to 40 characters)")
                if(count !in 0..9)error("Clue number must be between 0 and 9")
                codeClue=clue;codeClueCount=count;codeClueTeam=codeTurn
                codeNote=codeTurn.uppercase()+" captain clue: "+clue+" · "+count
                codeBroadcast()
            }
            "code_guess","code_end"->{
                if(codeHost==null||codeWinner.isNotEmpty())error("No active game")
                val playerRole=codeGuests[c]
                val allowed=c==codeHost||playerRole==codeTurn||type=="code_end"&&playerRole==codeTurn+"Captain"
                if(!allowed)error("Only the active team can act")
                if(m.has("turn")&&m.optString("turn")!=codeTurn)error("Turn has changed")
                if(m.has("revealSeq")&&m.optInt("revealSeq",-1)!=codeRevealSeq)error("The board has changed")
                if(type=="code_end"){codeTurn=if(codeTurn=="red")"blue" else "red";codeNote="Turn ended";codeClue="";codeClueCount=0;codeClueTeam=""}
                else{
                    val index=m.optInt("index",-1)
                    if(index !in 0..24)error("Invalid card")
                    val card=codeCards.getJSONObject(index)
                    if(card.getBoolean("open"))error("Card already revealed")
                    card.put("open",true)
                    val color=card.getString("color")
                    codeRevealSeq++;codeRevealIndex=index
                    codeRevealKind=when(color){"assassin"->"black";"neutral"->"neutral";codeTurn->"correct";else->"opponent"}
                    if(color=="assassin"){codeWinner=if(codeTurn=="red")"blue" else "red";codeNote="Black card! "+codeWinner+" wins"}
                    else if((color=="red"||color=="blue")&&(0 until 25).none { val x=codeCards.getJSONObject(it);x.getString("color")==color&&!x.getBoolean("open") }){
                        codeWinner=color;codeNote=codeWinner+" team completed all cards!"
                    }else if(color!=codeTurn){codeTurn=if(codeTurn=="red")"blue" else "red";codeNote="Wrong card. Turn switched";codeClue="";codeClueCount=0;codeClueTeam=""}
                    else codeNote="Correct! Guess again or end turn"
                }
                codeBroadcast()
            }
            else->error("Unknown Codewords action")
        }
        return true
    }


    private data class TriviaPlayer(val name:String,val token:String=UUID.randomUUID().toString(),var score:Int=0,var answer:Int=-1)
    private val triviaPlayers=linkedMapOf<WebSocket,TriviaPlayer>()
    private val triviaScreens=linkedSetOf<WebSocket>()
    private var triviaHost:WebSocket?=null
    private var triviaRoom=""
    private var triviaIndex=-1
    private var triviaRevealed=false
    private var triviaFinished=false
    private var triviaDeadline=0L
    private var triviaAdvanceAt=0L
    private var triviaDuration=30
    private var triviaDeck=listOf<Int>()
    private var triviaQuestions=emptyList<TriviaQuestion>()
    private val triviaFullBank:List<TriviaQuestion> by lazy {
        val raw=openAsset("data/trivia-lan-bank.json").bufferedReader().use{it.readText()}
        val arr=JSONArray(raw)
        (0 until arr.length()).map { i->
            val item=arr.getJSONObject(i);val options=item.getJSONArray("options")
            TriviaQuestion(item.getString("industry"), item.getString("difficulty"), item.getString("question"),
                (0 until options.length()).map { options.getString(it) }, item.getInt("correct"),
                item.optString("visual"), item.optString("type","text"))
        }
    }
    // Question, four options, correct answer index. Curated starter set; expand using the existing trivia dataset later.
    private val triviaBank=listOf(
        listOf("Who directed RRR?","S. S. Rajamouli","Sukumar","Trivikram","Shankar","0"),
        listOf("Which movie features the character Pushpa Raj?","Salaar","Pushpa: The Rise","Jersey","Devara","1"),
        listOf("Which film features the song Naatu Naatu?","Baahubali","RRR","Pushpa","Magadheera","1"),
        listOf("Who directed Inception?","James Cameron","Christopher Nolan","Steven Spielberg","Ridley Scott","1"),
        listOf("Which movie is set aboard an ocean liner?","Avatar","Titanic","Interstellar","Gladiator","1"),
        listOf("Who played the lead role in Dangal?","Shah Rukh Khan","Ranveer Singh","Aamir Khan","Hrithik Roshan","2"),
        listOf("Which film features the character Rancho?","3 Idiots","PK","Lagaan","Dangal","0"),
        listOf("Which film features the fictional world Pandora?","Star Wars","Avatar","The Matrix","Jurassic Park","1"),
        listOf("Who directed Jurassic Park (1993)?","James Cameron","Christopher Nolan","Steven Spielberg","George Lucas","2"),
        listOf("Which movie features the character Jack Dawson?","Titanic","Avatar","The Matrix","Oppenheimer","0"),
        listOf("Who directed Baahubali: The Beginning?","S. S. Rajamouli","Shankar","Sukumar","Mani Ratnam","0"),
        listOf("Which superhero uses a shield made of vibranium?","Iron Man","Captain America","Thor","Batman","1"),
        listOf("Who played the title character in Barbie (2023)?","Emma Stone","Margot Robbie","Anne Hathaway","Gal Gadot","1"),
        listOf("Which film features the character Mahavir Singh Phogat?","Dangal","Lagaan","PK","Sultan","0"),
        listOf("Which film stars Keanu Reeves as a retired assassin?","The Matrix","John Wick","Speed","Constantine","1")
    )
    private fun triviaReset(){triviaHost=null;triviaRoom="";triviaPlayers.clear();triviaScreens.clear();triviaIndex=-1;triviaRevealed=false;triviaFinished=false;triviaDeadline=0L;triviaAdvanceAt=0L;triviaDeck=emptyList();triviaQuestions=emptyList()}
    private fun triviaState():JSONObject{
        val q=if(triviaIndex in triviaQuestions.indices)triviaQuestions[triviaIndex] else null
        val players=JSONArray()
        triviaPlayers.values.sortedWith(compareByDescending<TriviaPlayer>{it.score}.thenBy{it.name}).forEach{players.put(JSONObject().put("name",it.name).put("score",it.score).put("answered",it.answer>=0))}
        return JSONObject().put("type","trivia_state").put("code",triviaRoom).put("index",triviaIndex).put("total",triviaDeck.size)
            .put("finished",triviaFinished).put("revealed",triviaRevealed).put("deadline",if(triviaDeadline>0)triviaDeadline else JSONObject.NULL)
            .put("remainingMs", (triviaDeadline-System.currentTimeMillis()).coerceAtLeast(0L))
            .put("question",q?.prompt?:JSONObject.NULL)
            .put("options",JSONArray(q?.options.orEmpty()))
            .put("visual",q?.visual.orEmpty()).put("questionType",q?.kind?:"text")
            .put("correct",if(triviaRevealed&&q!=null)q.correct else JSONObject.NULL).put("players",players)
    }
    private fun triviaBroadcast(){
        val public=triviaState()
        send(triviaHost,public)
        triviaScreens.forEach{send(it,public)}
        triviaPlayers.forEach{(c,p)->send(c,JSONObject(public.toString()).put("yourAnswer",p.answer))}
        if (universalParty?.code == triviaRoom) broadcastParty()
    }
    private fun triviaHandle(c:WebSocket,m:JSONObject):Boolean{
        val type=m.optString("type")
        if(!type.startsWith("trivia_"))return false
        when(type){
            "trivia_create"->{
                if(sessions.containsKey(c)||codeGuests.containsKey(c)||c==codeHost)error("Already in another room")
                val nextRoom = gameRoomCode(m, UniversalPartySession.Game.TRIVIA)
                if(triviaHost!=null){
                    require(m.optString("partyToken").isNotBlank() && nextRoom == triviaRoom) { "Trivia room already active" }
                    triviaHost=c;send(c,JSONObject().put("type","trivia_created").put("code",triviaRoom));triviaBroadcast();return true
                }
                val industry=m.optString("industry","all")
                val difficulty=m.optString("difficulty","hard").takeIf{it in listOf("easy","medium","hard","expert")} ?: "hard"
                val deck=selectTriviaRound(triviaFullBank, industry, difficulty, random)
                if(deck.size<10)error("Not enough questions for this industry")
                triviaReset();triviaHost=c;triviaRoom=nextRoom
                triviaQuestions=deck
                triviaDeck=triviaQuestions.indices.toList()
                triviaDuration=m.optInt("seconds",30).takeIf{it in listOf(15,30,45,60)}?:30
                send(c,JSONObject().put("type","trivia_created").put("code",triviaRoom));triviaBroadcast()
            }
            "trivia_watch"->{
                if(triviaHost==null||m.optString("code")!=triviaRoom)error("Room not found")
                if(triviaScreens.size>=5)error("Too many TV displays")
                if(c==triviaHost||triviaPlayers.containsKey(c))error("Already in this room")
                triviaScreens.add(c);send(c,triviaState())
            }
            "trivia_join"->{
                if(triviaHost==null||m.optString("code")!=triviaRoom)error("Room not found or game finished")
                if(triviaPlayers.containsKey(c)||c==triviaHost)error("Already joined")
                val member=partyMember(m,UniversalPartySession.Game.TRIVIA,triviaRoom)
                val resume=member?.token ?: m.optString("token")
                val old=triviaPlayers.entries.firstOrNull{it.value.token==resume&&resume.isNotBlank()}
                if(old!=null){val player=old.value;triviaPlayers.remove(old.key);triviaPlayers[c]=player;send(c,JSONObject().put("type","trivia_joined").put("token",player.token));triviaBroadcast();return true}
                if(triviaFinished)error("Round finished")
                if(triviaPlayers.size>=20)error("Room full")
                val name=member?.name ?: m.optString("name").trim().take(24)
                if(name.isBlank())error("Enter your name")
                if(triviaPlayers.values.any{it.name.equals(name,true)})error("Name already in use")
                val player=TriviaPlayer(name,member?.token ?: UUID.randomUUID().toString());triviaPlayers[c]=player
                send(c,JSONObject().put("type","trivia_joined").put("token",player.token));triviaBroadcast()
            }
            "trivia_next"->{
                if(c!=triviaHost)error("Host only")
                if(triviaFinished)error("Round finished")
                if(triviaIndex>=0&&!triviaRevealed)error("Reveal answers first")
                triviaAdvanceAt=0L
                if(triviaIndex+1>=triviaDeck.size){triviaFinished=true;triviaDeadline=0L}
                else{triviaIndex++;triviaRevealed=false;triviaDeadline=System.currentTimeMillis()+triviaDuration*1000L;triviaPlayers.values.forEach{it.answer=-1}}
                triviaBroadcast()
            }
            "trivia_answer"->{
                val player=triviaPlayers[c]?:error("Join as a player first")
                if(triviaIndex !in triviaDeck.indices||triviaRevealed||triviaFinished||player.answer>=0||System.currentTimeMillis()>=triviaDeadline)error("Answer unavailable")
                if(m.has("index")&&m.optInt("index",-1)!=triviaIndex)error("Question has changed")
                val answer=m.optInt("answer",-1)
                if(answer !in 0..3)error("Invalid answer")
                player.answer=answer;triviaBroadcast()
            }
            "trivia_reveal"->{
                if(c!=triviaHost)error("Host only")
                if(triviaIndex !in triviaDeck.indices||triviaRevealed)error("No active unanswered question")
                triviaRevealed=true;triviaDeadline=0L;triviaAdvanceAt=System.currentTimeMillis()+8000L
                val correct=triviaQuestions[triviaIndex].correct
                triviaPlayers.values.forEach{if(it.answer==correct)it.score+=100}
                triviaBroadcast()
            }
            else->error("Unknown Trivia action")
        }
        return true
    }

    internal fun publicTvState(mode: String?, code: String?): JSONObject? = synchronized(this) {
        if (code == null || !code.matches(Regex("[0-9]{6}"))) null
        else when {
            mode == "party" && universalParty?.code == code -> universalSnapshot(universalParty!!)
            mode == "bid" && room == code -> JSONObject().put("type","state").put("state",state())
            mode == "code" && codeHost != null && codeRoom == code -> codeState(false)
            mode == "trivia" && triviaHost != null && triviaRoom == code -> triviaState()
            else -> null
        }
    }

    private data class Player(val id:String,val name:String,val token:String=UUID.randomUUID().toString(),var budget:Int=100,val contracts:JSONArray=JSONArray(),var movie:JSONObject?=null,var ws:WebSocket?=null)
    private val http = object : NanoHTTPD(8080) {
        override fun serve(session: IHTTPSession): Response {
            val path = session.uri.substringBefore('?')
            if (path == "/tv-discovery.json") {
                if (session.method != Method.GET) return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, "text/plain", "GET only")
                val rooms = synchronized(this@LocalPartyServer) {
                    org.json.JSONArray().apply {
                        if (universalParty != null) put(JSONObject().put("mode","party"))
                        if (room.isNotEmpty()) put(JSONObject().put("mode","bid"))
                        if (codeHost != null && codeRoom.isNotEmpty()) put(JSONObject().put("mode","code"))
                        if (triviaHost != null && triviaRoom.isNotEmpty()) put(JSONObject().put("mode","trivia"))
                    }
                }
                return newFixedLengthResponse(Response.Status.OK, "application/json",
                    JSONObject().put("service","cinema-party").put("rooms",rooms).toString()).apply { addHeader("Cache-Control","no-store") }
            }
            if (path == "/tv-state.json") {
                if (session.method != Method.GET) return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, "text/plain", "GET only")
                val code = session.parameters["code"]?.singleOrNull()
                val mode = session.parameters["mode"]?.singleOrNull()
                val snapshot = synchronized(this@LocalPartyServer) {
                    if(mode=="party" && universalParty?.code==code && code!=null && session.parameters["preview"]?.singleOrNull() != "1") {
                        val first = System.currentTimeMillis()-partyHttpSeen>5000
                        partyHttpSeen=System.currentTimeMillis()
                        if(first) broadcastParty()
                    }
                    publicTvState(mode, code)
                }
                return newFixedLengthResponse(if (snapshot == null) Response.Status.NOT_FOUND else Response.Status.OK,
                    "application/json", snapshot?.toString() ?: "{\"type\":\"error\",\"message\":\"Room not found\"}").apply { addHeader("Cache-Control","no-store") }
            }
            if (path == "/auction-join-qr.svg" || path == "/party-join-qr.svg") return auctionJoinQr(session, path == "/party-join-qr.svg")
            val filename = when(path) {
                "/", "/join", "/multiplayer.html" -> "multiplayer.html"
                "/codewords", "/codewords-lan.html" -> "codewords-lan.html"
                "/tv.html" -> "tv.html"
                "/party-modes.html" -> "party-modes.html"
                "/party-hub.js", "/scripts/party-hub.js" -> "scripts/party-hub.js"
                "/trivia-lan.html" -> "trivia-lan.html"
                "/cinema-ui.css", "/styles/cinema-ui.css" -> "styles/cinema-ui.css"
                "/cinema-feedback.js", "/scripts/cinema-feedback.js" -> "scripts/cinema-feedback.js"
                "/tv-connect.js", "/scripts/tv-connect.js" -> "scripts/tv-connect.js"
                "/cine-credits.js", "/scripts/cine-credits.js" -> "scripts/cine-credits.js"
                "/cinema-rules.js", "/scripts/cinema-rules.js" -> "scripts/cinema-rules.js"
                "/organizer-dashboard.js", "/scripts/organizer-dashboard.js" -> "scripts/organizer-dashboard.js"
                "/industries.js", "/scripts/industries.js" -> "scripts/industries.js"
                "/telugu-roster.js", "/scripts/telugu-roster.js" -> "scripts/telugu-roster.js"
                "/cinema-audio.js", "/scripts/cinema-audio.js" -> "scripts/cinema-audio.js"
                "/cinema-theme.css", "/styles/cinema-theme.css" -> "styles/cinema-theme.css"
                "/scripts/codewords/lan.js" -> "scripts/codewords/lan.js"
                "/styles/codewords/lan.css" -> "styles/codewords/lan.css"
                "/styles/codewords/lan-reveals.css" -> "styles/codewords/lan-reveals.css"
                "/styles/codewords/lan-controls.css" -> "styles/codewords/lan-controls.css"
                "/scripts/trivia/lan.js" -> "scripts/trivia/lan.js"
                "/styles/trivia/lan.css" -> "styles/trivia/lan.css"
                "/styles/trivia/lan-controls.css" -> "styles/trivia/lan-controls.css"
                "/scripts/auction/lan.js" -> "scripts/auction/lan.js"
                "/styles/auction/lan.css" -> "styles/auction/lan.css"
                "/styles/auction/lan-art.css" -> "styles/auction/lan-art.css"
                "/styles/party/lobby.css" -> "styles/party/lobby.css"
                "/scripts/tv/compat.js" -> "scripts/tv/compat.js"
                "/scripts/tv/display.js" -> "scripts/tv/display.js"
                "/scripts/tv/theme.js" -> "scripts/tv/theme.js"
                "/styles/tv/display.css" -> "styles/tv/display.css"
                "/styles/tv/reveal.css" -> "styles/tv/reveal.css"
                "/styles/tv/layout.css" -> "styles/tv/layout.css"
                "/styles/tv/screen-fit.css" -> "styles/tv/screen-fit.css"
                "/styles/tv/legacy-fallback.css" -> "styles/tv/legacy-fallback.css"
                "/images/auction/stage.webp" -> "images/auction/stage.webp"
                "/images/shared/soundstage.webp" -> "images/shared/soundstage.webp"
                "/images/shared/theater.webp" -> "images/shared/theater.webp"
                "/images/shared/editing.webp" -> "images/shared/editing.webp"
                "/images/shared/trivia.webp" -> "images/shared/trivia.webp"
                "/images/shared/codewords.webp" -> "images/shared/codewords.webp"
                else -> ""
            }
            if(filename.isEmpty()) return newFixedLengthResponse(Response.Status.NOT_FOUND,"text/plain","Not found")
            val mime = when {
                filename.endsWith(".js") -> "text/javascript; charset=utf-8"
                filename.endsWith(".css") -> "text/css; charset=utf-8"
                filename.endsWith(".webp") -> "image/webp"
                else -> "text/html; charset=utf-8"
            }
            return try {
                val body=openAsset(filename).use { it.readBytes() }
                newFixedLengthResponse(Response.Status.OK,mime,body.inputStream(),body.size.toLong()).apply {
                    addHeader("Cache-Control","no-store")
                    addHeader("X-Content-Type-Options","nosniff")
                }
            } catch (_:Exception) { newFixedLengthResponse(Response.Status.INTERNAL_ERROR,"text/plain","Page unavailable") }
        }
    }

    private fun auctionJoinQr(session: NanoHTTPD.IHTTPSession, party: Boolean = false): NanoHTTPD.Response {
        val code = session.parameters["code"]?.singleOrNull()
        val headerHost = session.headers["host"]?.substringBefore(':')
        val requestedHost = session.parameters["joinHost"]?.singleOrNull()
        val hostName = if (headerHost == "127.0.0.1" && requestedHost != null) requestedHost.takeIf { it in addresses() } else headerHost
        val activeRoom = synchronized(this) { if(party) code != null && universalParty?.code == code else room.isNotEmpty() && code == room && phase == "lobby" }
        if (!activeRoom || hostName == null || !hostName.matches(Regex("[A-Za-z0-9.-]{1,253}"))) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.NOT_FOUND, "text/plain", "No active auction lobby")
        }
        val joinPage = if(party) "party-modes.html" else "multiplayer.html"
        val matrix = MultiFormatWriter().encode(
            "http://$hostName:8080/$joinPage?code=$code", BarcodeFormat.QR_CODE, 1, 1
        )
        val path = buildString {
            for (row in 0 until matrix.height) {
                for (column in 0 until matrix.width) {
                    if (matrix[column, row]) append("M").append(column).append(',').append(row).append("h1v1h-1z")
                }
            }
        }
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${matrix.width} ${matrix.height}" shape-rendering="crispEdges"><rect width="100%" height="100%" fill="white"/><path d="$path"/></svg>"""
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "image/svg+xml", svg).apply {
            addHeader("Cache-Control", "no-store")
            addHeader("X-Content-Type-Options", "nosniff")
        }
    }

    private val socket = object: WebSocketServer(InetSocketAddress("0.0.0.0",3000)) {
        override fun onOpen(conn:WebSocket, handshake:ClientHandshake) {}
        override fun onClose(conn:WebSocket, code:Int, reason:String, remote:Boolean) { handlePartyDisconnect(conn) }
        override fun onMessage(conn:WebSocket, message:String) = synchronized(this@LocalPartyServer) {
            try { if(message.length>8192) error("Message too large"); handlePartyMessage(conn,JSONObject(message)) }
            catch(e:Exception) { send(conn,JSONObject().put("type","error").put("message",e.message?:"Invalid request")) }
        }
        override fun onError(conn:WebSocket?, ex:Exception) { socketStartupError.compareAndSet(null, ex); socketStarted.countDown() }
        override fun onStart() { connectionLostTimeout=30; socketStarted.countDown() }
    }
    internal fun handlePartyDisconnect(conn: WebSocket): Unit = synchronized(this) {
            universalSockets.remove(conn)
            if(partyTvSockets.remove(conn)) broadcastParty()
            if (conn == triviaHost) {
                if(triviaRoom == universalParty?.code) { broadcastParty(); return@synchronized }
                val ended = JSONObject().put("type", "room_ended").put("message", "The host closed the Trivia room.")
                triviaPlayers.keys.forEach { send(it, ended) }
                triviaScreens.forEach { send(it, ended) }
                triviaReset(); broadcastParty()
                return@synchronized
            }
            if(triviaScreens.remove(conn))return@synchronized
            if(triviaPlayers.containsKey(conn)){return@synchronized}
            if(codeScreens.remove(conn))return@synchronized
            if(bidScreens.remove(conn))return@synchronized
            if (conn == codeHost) {
                if(codeRoom == universalParty?.code) { broadcastParty(); return@synchronized }
                val ended = JSONObject().put("type", "room_ended").put("message", "The host closed the Codewords room.")
                codeGuests.keys.forEach { send(it, ended) }
                codeScreens.forEach { send(it, ended) }
                codeReset(); broadcastParty()
                return@synchronized
            }
            codeConnections.remove(conn)
            if(codeGuests.remove(conn)!=null){codeBroadcast();return@synchronized}
            val id=sessions.remove(conn)
            if (id == "HOST") {
                host = null
                bidHostResumeUntil = System.currentTimeMillis() + 30_000
                broadcast()
            } else if (id != null) {
                players[id]?.ws = null
                broadcast()
            }
    }
    internal fun handlePartyMessage(connection: WebSocket, message: JSONObject) {
        if (!universalHandle(connection, message) && !triviaHandle(connection, message) && !codeHandle(connection, message)) handleAuctionMessage(connection, message)
    }
    private var universalParty: UniversalPartySession? = null
    private val universalSockets = linkedSetOf<WebSocket>()
    private var partyRound = 0L
    private val partyTvSockets = linkedSetOf<WebSocket>()
    private var partyHttpSeen = 0L
    private val partyResults = JSONArray()
    private fun partyMember(m: JSONObject, game: UniversalPartySession.Game, code: String): UniversalPartySession.Member? {
        val party = universalParty ?: return null
        if (code != party.code) return null
        require(party.snapshot().game == game && m.optLong("partyRound", -1) == partyRound) { "Party game changed" }
        return party.member(m.optString("partyMemberToken"))
    }
    private fun resetPartyGame(party: UniversalPartySession) {
        val ended = JSONObject().put("type","room_ended").put("message","Party game changed")
        if (room == party.code) {
            if (phase == "results") partyResults.put(JSONObject().put("game","bid").put("results",results))
            send(host,ended); players.values.forEach { send(it.ws,ended) }; bidScreens.forEach { send(it,ended) }; reset()
        }
        if (codeRoom == party.code) {
            if (codeWinner.isNotEmpty()) partyResults.put(JSONObject().put("game","codewords").put("winner",codeWinner))
            send(codeHost,ended); codeGuests.keys.forEach { send(it,ended) }; codeScreens.forEach { send(it,ended) }; codeReset()
        }
        if (triviaRoom == party.code) {
            if (triviaFinished) partyResults.put(JSONObject().put("game","trivia").put("players",triviaState().getJSONArray("players")))
            send(triviaHost,ended); triviaPlayers.keys.forEach { send(it,ended) }; triviaScreens.forEach { send(it,ended) }; triviaReset()
        }
        while(partyResults.length()>20)partyResults.remove(0)
    }
    private fun broadcastParty() {
        val party = universalParty ?: return
        val snapshot = universalSnapshot(party)
        universalSockets.forEach { send(it,snapshot) }
    }
    // Existing game clients may use the shared room code when the organizer
    // supplies the party credential. Standalone rooms remain unchanged.
    private fun gameRoomCode(m: JSONObject, game: UniversalPartySession.Game): String {
        val token = m.optString("partyToken")
        if (token.isBlank()) {
            var candidate: String
            do { candidate = (100000 + random.nextInt(900000)).toString() }
            while (candidate == universalParty?.code || candidate in listOf(room,codeRoom,triviaRoom))
            return candidate
        }
        val party = universalParty ?: error("Party not found")
        require(token == party.organizerToken) { "Invalid organizer credential" }
        require(party.snapshot().game == game && m.optLong("partyRound", -1) == partyRound) { "Select this game in the party first" }
        return party.code
    }

    private fun universalSnapshot(party: UniversalPartySession): JSONObject {
        val state = party.snapshot()
        val display = when(state.game) {
            UniversalPartySession.Game.BID -> if(room == party.code) JSONObject().put("type","state").put("state",state()) else null
            UniversalPartySession.Game.CODEWORDS -> if(codeRoom == party.code && codeHost != null) codeState(false) else null
            UniversalPartySession.Game.TRIVIA -> if(triviaRoom == party.code && triviaHost != null) triviaState() else null
            else -> null
        }
        return JSONObject().put("type", "party_state").put("code", state.code)
            .put("round",partyRound).put("tvControl",false).put("tvConnected",partyTvSockets.any { it.isOpen } || System.currentTimeMillis()-partyHttpSeen<5000).put("ready",display != null).put("display",display ?: JSONObject.NULL)
            .put("results",partyResults)
            .put("game", state.game.name.lowercase()).put("revision", state.revision)
            .put("members", JSONArray().apply {
                state.members.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) }
            })
    }
    private fun organizerResponse(party: UniversalPartySession): JSONObject {
        val response = JSONObject().put("type", "party_created").put("code", party.code).put("token", party.organizerToken)
        // Never include this credential in the public party snapshot.
        party.organizerPlayer(party.organizerToken)?.let { member ->
            response.put("hostPlayer", JSONObject().put("id", member.id).put("name", member.name).put("token", member.token))
        }
        return response
    }
    private fun universalHandle(c: WebSocket, m: JSONObject): Boolean {
        val type = m.optString("type")
        if (!type.startsWith("party_")) return false
        when (type) {
            "party_create" -> {
                require(c.remoteSocketAddress?.address?.isLoopbackAddress != false) { "Create the party on the organizer device" }
                check(universalParty == null) { "Party already exists" }
                var party = UniversalPartySession()
                while (party.code in listOf(room,codeRoom,triviaRoom)) party = UniversalPartySession()
                m.optString("hostName").takeIf { it.isNotBlank() }?.let { party.registerOrganizer(party.organizerToken, it) }
                universalParty = party
                partyRound = 0
                partyHttpSeen=0;partyTvSockets.clear()
                while(partyResults.length()>0) partyResults.remove(0)
                universalSockets.add(c)
                send(c, organizerResponse(party))
            }
            "party_resume" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("token") == party.organizerToken) { "Invalid organizer credential" }
                universalSockets.add(c)
                send(c, organizerResponse(party))
            }
            "party_end" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("token") == party.organizerToken) { "Only the organizer can end the party" }
                resetPartyGame(party)
                universalSockets.forEach { send(it,JSONObject().put("type","room_ended").put("message","Party ended")) }
                universalSockets.clear(); partyTvSockets.clear();partyHttpSeen=0; universalParty = null
            }
            "party_join" -> {
                val party = universalParty ?: error("Party not found")
                val member = party.join(m.optString("code"), m.optString("name"), m.optString("token"))
                universalSockets.add(c)
                send(c, JSONObject().put("type", "party_joined").put("id", member.id).put("name",member.name).put("token", member.token))
            }
            "party_watch" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("code") == party.code) { "Party not found" }
                require(!sessions.containsKey(c) && c !in codeGuests && c !in triviaPlayers && c != codeHost && c != triviaHost) { "Use a separate TV connection" }
                universalSockets.add(c);partyTvSockets.add(c)
            }
            "party_tv_control" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("token")==party.organizerToken) { "Only the organizer can enable TV controls" }
                // Legacy organizer clients may send this setting; shared-party switching stays host-only.
            }
            "party_tv_switch" -> error("Only the organizer can switch games")
            "party_switch" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("token") == party.organizerToken) { "Only the organizer can switch games" }
                val next = UniversalPartySession.Game.valueOf(m.optString("game").uppercase())
                require(next == UniversalPartySession.Game.LOBBY ||
                    (next != UniversalPartySession.Game.BID || room.isEmpty() || room == party.code) &&
                    (next != UniversalPartySession.Game.CODEWORDS || codeHost == null || codeRoom == party.code) &&
                    (next != UniversalPartySession.Game.TRIVIA || triviaHost == null || triviaRoom == party.code)) { "A standalone room is already active" }
                if (next != party.snapshot().game || m.optBoolean("restart")) {
                    resetPartyGame(party); partyRound++
                    party.switchGame(party.organizerToken,next)
                }
                universalSockets.add(c)
            }
            else -> error("Unknown party action")
        }
        universalParty?.let { party ->
            val state = universalSnapshot(party)
            universalSockets.forEach { send(it, state) }
        }
        return true
    }
    private val lifecycleLock = Any()

    fun start():String = synchronized(lifecycleLock) {
        if(!running) {
            try {
                http.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                socket.start()
                if(!socketStarted.await(5, TimeUnit.SECONDS)) error("WebSocket server did not finish starting within 5 seconds")
                socketStartupError.get()?.let { throw IllegalStateException("WebSocket server failed to start: ${it.message}", it) }
                running=true
                lanRegistration = PartyLanDiscovery.advertise(networkContext)
            } catch (e:Exception) {
                try { http.stop() } catch (_:Exception) {}
                throw e
            }
        }
        return address() ?: ""
    }
    fun stop() = synchronized(lifecycleLock) {
        if (running) {
            lanRegistration?.close(); lanRegistration = null
            // The WebSocket close callback acquires the room-state lock.
            socket.stop(1000)
            http.stop()
            running = false
        }
        synchronized(this) {
            reset()
            codeReset()
            triviaReset()
            universalSockets.clear();partyTvSockets.clear();partyHttpSeen=0
            universalParty = null
            while(partyResults.length()>0) partyResults.remove(0)
        }
    }
    fun addresses(): List<String> = LanAddresses.current(networkContext).map { it.ip }
    fun address():String? = addresses().firstOrNull()
    fun diagnostics(): JSONObject = JSONObject().put("addresses", JSONArray(addresses()))
        .put("hotspotAddresses", JSONArray(LanAddresses.hotspotCandidates(LanAddresses.current(networkContext)).map { it.ip }))
        .put("running", synchronized(lifecycleLock) { running })
    private fun reset(){bidScreens.clear();players.clear();sessions.clear();usedLots.clear();host=null;bidHostToken="";bidHostResumeUntil=0;room="";lot=null;highId=null;highAmount=0;deadline=0;phase="lobby";tvControlEnabled=false;results=null;while(history.length()>0)history.remove(0)}
    private fun send(c:WebSocket?,o:JSONObject){try{if(c?.isOpen==true)c.send(o.toString())}catch(_:Exception){}}
    private fun state():JSONObject {
        val list=JSONArray()
        players.values.forEach { p->list.put(JSONObject().put("id",p.id).put("name",p.name).put("budget",p.budget).put("contracts",p.contracts).put("movie",if(p.movie!=null)JSONObject().put("submitted",true) else JSONObject.NULL)) }
        val auctionTime = if (bidHostResumeUntil > 0) bidHostResumeUntil - 30_000 else System.currentTimeMillis()
        val remaining = if (deadline > 0) (deadline - auctionTime).coerceAtLeast(0) else null
        val high=highId?.let{players[it]}?.let{JSONObject().put("id", it.id).put("name",it.name).put("amount",highAmount)}
        return JSONObject().put("code",room).put("mode",mode).put("seconds",seconds).put("phase",phase).put("tvControlEnabled",tvControlEnabled).put("lot",lot?:JSONObject.NULL).put("high",high?:JSONObject.NULL)
            .put("hostConnected", host != null)
            .put("remainingMillis", remaining ?: JSONObject.NULL)
            .put("remaining", remaining?.let { (it + 999) / 1000 } ?: JSONObject.NULL).put("players",list).put("history",history).put("results",results?:JSONObject.NULL)
    }
    private fun broadcast(){val s=state();send(host,JSONObject().put("type","state").put("state",s));players.values.forEach{p->send(p.ws,JSONObject().put("type","state").put("state",s).put("you",p.id))};bidScreens.forEach{send(it,JSONObject().put("type","state").put("state",s))};if(universalParty?.code==room)broadcastParty()}
    private fun endLot(){
        if(lot==null)return
        var outcome="Unsold"
        val p=highId?.let{players[it]}
        if(p!=null && p.budget>=highAmount) {p.budget-=highAmount;p.contracts.put(JSONObject(lot.toString()).put("price",highAmount));outcome=p.name+" · "+CineCredits.crore(highAmount)}
        history.put(JSONObject().put("lot",lot!!.getString("name")).put("outcome",outcome))
        if(outcome=="Unsold")usedLots.remove(lot!!.getString("kind")+"|"+lot!!.getString("name"))
        lot=null;highId=null;highAmount=0;deadline=0;broadcast()
    }
    private fun startBidGame() {
        if(phase!="lobby")error("Game already started")
        val organizerPlayer = universalParty?.takeIf { it.code == room }?.let { it.organizerPlayer(it.organizerToken) }
        if(organizerPlayer != null && players[organizerPlayer.id]?.ws?.isOpen != true) error("Open Play and wait for your player connection before starting.")
        if(players.values.none { it.ws?.isOpen == true }) error("Wait for at least one player")
        players.values.removeAll { it.ws?.isOpen != true }
        phase="auction";broadcast()
    }
    private fun handleTvBidAction(type:String,m:JSONObject) {
        when(type) {
            "lot" -> {
                if(phase!="auction"||lot!=null)error("Finish current auction first")
                val kind=m.optString("kind");val name=m.optString("name").trim().take(40)
                if(kind !in listOf("director","actor","actress")||name.isEmpty())error("Enter a valid celebrity")
                val lotKey=kind+"|"+name;if(usedLots.contains(lotKey))error("This exact contract has already been auctioned. Choose another contract or celebrity.");usedLots.add(lotKey)
                lot=JSONObject().put("id", UUID.randomUUID().toString()).put("kind",kind).put("name",name);highId=null;highAmount=0
                deadline=if(mode=="auto")System.currentTimeMillis()+seconds*1000L else 0;broadcast()
            }
            "close" -> {if(phase!="auction")error("Auction not started");endLot()}
            "movies" -> {if(phase!="auction"||lot!=null)error("Finish auction first");phase="movies";broadcast()}
        }
    }
    internal fun handleAuctionMessage(c:WebSocket,m:JSONObject) {
        val type=m.optString("type")
        val id=sessions[c]
        if(id==null) {
            if(bidScreens.contains(c) && type in listOf("start","lot","close","movies")) {
                if (!tvControlEnabled || host == null) error("Host must be connected and enable TV controls first")
                if(type=="start") {startBidGame();return}
                handleTvBidAction(type,m);return
            }
            if(type=="watch"){
                if(room.isEmpty()||m.optString("code")!=room)error("Room not found")
                if(bidScreens.size>=5)error("Too many TV displays")
                if(c==triviaHost||triviaPlayers.containsKey(c)||c==codeHost||codeGuests.containsKey(c))error("Already in another room")
                bidScreens.add(c);send(c,JSONObject().put("type","state").put("state",state()));return
            }
            if (type == "resume_host") {
                if (bidHostToken.isBlank() || m.optString("token") != bidHostToken || m.optString("code") != room ||
                    (room != universalParty?.code && bidHostResumeUntil > 0 && System.currentTimeMillis() >= bidHostResumeUntil)) {
                    error("Host session has expired. Create a new room.")
                }
                host?.let { sessions.remove(it) }
                if (bidHostResumeUntil > 0 && deadline > 0) {
                    deadline += (System.currentTimeMillis() - (bidHostResumeUntil - 30_000)).coerceAtLeast(0)
                }
                host = c
                bidHostResumeUntil = 0L
                sessions[c] = "HOST"
                send(c, JSONObject().put("type", "created").put("code", room).put("token", bidHostToken))
                broadcast()
                return
            }
            if(type=="create"){
                if(c==triviaHost||triviaPlayers.containsKey(c)||c==codeHost||codeGuests.containsKey(c))error("Already in another room")
                val nextRoom = gameRoomCode(m, UniversalPartySession.Game.BID)
                if(room.isNotEmpty()){
                    require(m.optString("partyToken").isNotBlank() && nextRoom == room) { "This device already hosts a room" }
                    host?.let { sessions.remove(it) }
                    if(bidHostResumeUntil>0 && deadline>0) deadline += (System.currentTimeMillis() - (bidHostResumeUntil - 30_000)).coerceAtLeast(0)
                    host=c;bidHostResumeUntil=0L;sessions[c]="HOST"
                    send(c,JSONObject().put("type","created").put("code",room).put("token",bidHostToken));broadcast();return
                }
                reset();room=nextRoom;host=c;sessions[c]="HOST";mode=if(m.optString("mode")=="auto")"auto" else "manual";seconds=m.optInt("seconds",30).takeIf{it in listOf(15,30,45,60)}?:30
                bidHostToken = UUID.randomUUID().toString()
                send(c,JSONObject().put("type","created").put("code",room).put("token",bidHostToken));broadcast();return
            }
            if(type=="join"){
                if(room.isEmpty()||m.optString("code")!=room)error("Room not found")
                if(c==triviaHost||triviaPlayers.containsKey(c)||c==codeHost||codeGuests.containsKey(c))error("Already in another room")
                val member=partyMember(m,UniversalPartySession.Game.BID,room)
                val token=member?.token ?: m.optString("token")
                val returning = players.values.firstOrNull { it.token == token && token.isNotBlank() }
                if(returning!=null){
                    returning.ws?.let{sessions.remove(it)}
                    returning.ws=c;sessions[c]=returning.id
                    send(c,JSONObject().put("type","joined").put("code",room).put("id",returning.id).put("token",returning.token));broadcast();return
                }
                if(players.size>=20)error("Room full")
                if (phase != "lobby") error("Auction has already started. Returning players can reconnect from their original tab.")
                val pid=member?.id ?: UUID.randomUUID().toString();val name=member?.name ?: m.optString("name").trim().take(40).ifBlank{"Player "+(players.size+1)}
                val player = Player(pid, name, token=member?.token ?: UUID.randomUUID().toString(), ws = c)
                players[pid] = player
                sessions[c] = pid
                send(c,JSONObject().put("type","joined").put("code",room).put("id",pid).put("token",player.token));broadcast();return
            }
            error("Create or join first")
        }
        val isHost=id=="HOST";val p=players[id]
        when(type) {
            "tv_control" -> {if(!isHost)error("Host only");tvControlEnabled=m.optBoolean("enabled");broadcast()}
            "start" -> {if(!isHost)error("Host only");startBidGame()}
            "lot", "close", "movies" -> {
                if (!isHost) error("Host only")
                handleTvBidAction(type, m)
            }
            "bid" -> {if(isHost||p==null||phase!="auction"||lot==null||host==null)error("Bidding unavailable")
                if(deadline>0&&System.currentTimeMillis()>=deadline){endLot();error("Auction closed")}
                if (p.id == highId) error("You already lead this auction")
                val amount = highAmount + 1
                if ((m.has("lotId") && m.optString("lotId") != lot?.optString("id")) ||
                    (m.has("amount") && m.optInt("amount", -1) != amount)) {
                    error("The lot or price changed. Review the current bid.")
                }
                if (p.budget < amount) error("Insufficient budget")
                highId=p.id;highAmount=amount
                if(mode=="auto"&&deadline-System.currentTimeMillis()<5000)deadline=System.currentTimeMillis()+5000
                broadcast()
            }
            "mode" -> {if(!isHost||lot!=null)error("Host only, between lots");mode=if(m.optString("mode")=="auto")"auto" else "manual";seconds=m.optInt("seconds",30).takeIf{it in listOf(15,30,45,60)}?:30;broadcast()}
            "submit" -> {
                if(isHost||p==null||phase!="movies")error("Movie submissions unavailable")
                val ids=m.optJSONArray("ids")?:JSONArray();val selected=mutableListOf<JSONObject>();val used=mutableSetOf<Int>()
                for(i in 0 until ids.length()) {val n=ids.optInt(i,-1);if(n<0||n>=p.contracts.length()||!used.add(n))error("Invalid cast");selected.add(p.contracts.getJSONObject(n))}
                if(selected.count{it.optString("kind")=="director"}!=1||selected.none{it.optString("kind")=="actor"}||selected.none{it.optString("kind")=="actress"})error("Select exactly one director and at least one actor and actress")
                val uniqueCast=selected.map{it.optString("kind")+"|"+it.optString("name").replace(Regex(" · Contract [2-6]$"),"")}.toSet();if(uniqueCast.size!=selected.size)error("Do not select duplicate contracts for the same celebrity in one role")
                val cast=selected.sumOf{it.optInt("price")};val production=m.optInt("production",-1)
                if(production<kotlin.math.ceil(cast*.3).toInt()||production>p.budget)error("Invalid production budget")
                p.movie=JSONObject().put("castCost",cast).put("production",production).put("title",m.optString("title","Untitled Film").trim().take(70));broadcast()
            }
            "results" -> {if(!isHost||phase!="movies")error("Host only during movie making");if(players.values.any{it.movie==null})error("Wait for all players")
                phase="results";results=JSONArray()
                val scored=players.values.map{p->
                    val cast=p.movie!!.getInt("castCost");val production=p.movie!!.getInt("production");val total=cast+production
                    // Fictional deterministic LAN game economy, not actual box office.
                    val collections=kotlin.math.round((production*2.0+cast*1.25+22.0)*100.0)/100.0
                    val profit=kotlin.math.round((collections-total)*100.0)/100.0
                    JSONObject().put("name",p.name).put("title",p.movie!!.optString("title","Untitled Film"))
                        .put("totalCost",total).put("collections",collections).put("profit",profit)
                        .put("roi",kotlin.math.round((if(total>0)profit/total*100.0 else 0.0)*100.0)/100.0)
                }.sortedByDescending{it.getDouble("profit")}
                scored.forEach{results!!.put(it)}
                broadcast()
            }
            else -> error("Unknown action")
        }
    }
    init { Thread {
        while(true) {Thread.sleep(250);synchronized(this@LocalPartyServer) {
            if (running && room != universalParty?.code && bidHostResumeUntil > 0 && System.currentTimeMillis() >= bidHostResumeUntil) {
                val ended = JSONObject().put("type", "room_ended").put("message", "Host did not reconnect. The room ended.")
                players.values.forEach { send(it.ws, ended) }
                bidScreens.forEach { send(it, ended) }
                reset(); broadcastParty()
            }
            if(running&&partyHttpSeen>0&&System.currentTimeMillis()-partyHttpSeen>=5000){partyHttpSeen=0;broadcastParty()}
            if(running&&host!=null&&deadline>0&&System.currentTimeMillis()>=deadline)endLot()
            if(running&&triviaDeadline>0&&System.currentTimeMillis()>=triviaDeadline&&!triviaRevealed){
                triviaRevealed=true;triviaDeadline=0L;triviaAdvanceAt=System.currentTimeMillis()+8000L
                val correct=triviaQuestions[triviaIndex].correct
                triviaPlayers.values.forEach{if(it.answer==correct)it.score+=100}
                triviaBroadcast()
            }
            if(running&&triviaAdvanceAt>0&&System.currentTimeMillis()>=triviaAdvanceAt){
                triviaAdvanceAt=0L
                if(triviaIndex+1>=triviaDeck.size){triviaFinished=true;triviaDeadline=0L}
                else{triviaIndex++;triviaRevealed=false;triviaDeadline=System.currentTimeMillis()+triviaDuration*1000L;triviaPlayers.values.forEach{it.answer=-1}}
                triviaBroadcast()
            }} }
    }.apply {isDaemon=true;start()} }
}
