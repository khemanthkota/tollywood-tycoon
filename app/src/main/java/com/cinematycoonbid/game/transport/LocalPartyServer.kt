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
import java.net.BindException
import java.net.InetSocketAddress
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** In-memory LAN-only party server. Host device and all players must share a reachable LAN. */
class LocalPartyServer internal constructor(
    private val triviaHistory: TriviaHistoryStore = TriviaHistoryStore.InMemory(),
    private val partySave: PartySaveStore = PartySaveStore.InMemory(),
    private val openAsset: (String) -> InputStream,
) {
    private var networkContext: Context? = null
    private var lanRegistration: PartyLanDiscovery.Registration? = null
    constructor(context: Context) : this(TriviaHistoryStore.Preferences(context.applicationContext),
        PartySaveStore.OnDisk(context.applicationContext.noBackupFilesDir),
        { filename -> context.assets.open(filename) }) { networkContext = context.applicationContext }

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
    /** Set when the auction starts, so a reopened host page continues with the same stars. */
    private var auctionIndustry = "tollywood"
    private var auctionPool = 0
    private val auctionLot=AuctionLotState()
    private var results: JSONArray? = null
    private var running = false

    private val codeScreens=linkedSetOf<WebSocket>()
    private val bidScreens=linkedSetOf<WebSocket>()
    private var codeHost:WebSocket?=null
    private var codeRoom=""
    private val codeGuests=linkedMapOf<WebSocket,String>()
    private val codeTokens=linkedMapOf<String,String>()
    private val codeRoster=CodewordsRoster()
    private val codeConnections=linkedMapOf<WebSocket,String>()
    private val codeRound=CodewordsRoundState()
    private fun codeReset(){
        codeHost=null;codeRoom="";codeGuests.clear();codeTokens.clear();codeRoster.reset()
        codeConnections.clear();codeScreens.clear();codeRound.reset()
    }
    private fun codeState(secret:Boolean):JSONObject =
        codeRound.snapshot(codeRoom,secret,codeRoster.publicMembers { codeConnections.containsValue(it) })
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
                if(codeHost!=null||codeRoom==nextRoom){
                    require(m.optString("partyToken").isNotBlank() && nextRoom == codeRoom) { "Codewords room already active" }
                    codeHost=c;send(c,JSONObject().put("type","code_created").put("code",codeRoom));codeBroadcast();return true
                }
                val names=m.optJSONArray("names")?:error("Missing words")
                val board=CodewordsRules.newBoard(names,random)
                codeReset();codeHost=c;codeRoom=nextRoom
                codeRound.start(board,m.optBoolean("autoAssign",true))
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
                    if(codeRoster.size>=24)error("Room full")
                    val name=member?.name ?: m.optString("name").trim().take(32)
                    codeRoster.register(id,name,codeRound.autoAssign)
                    codeTokens[id]=member?.token ?: UUID.randomUUID().toString()
                }
                val previousSockets=codeConnections.filterValues{it==id}.keys.toList()
                previousSockets.forEach{ codeConnections.remove(it);codeGuests.remove(it) }
                codeConnections[c]=id
                codeGuests[c]=codeRoster.role(id)?: "player"
                send(c,JSONObject().put("type","code_joined").put("role",codeRoster.role(id)).put("token",codeTokens.getValue(id)))
                codeBroadcast()
            }
            "code_assignment_mode"->{
                if(c!=codeHost)error("Only the organizer can change assignment mode")
                codeRound.autoAssign=m.optBoolean("autoAssign",true)
                codeBroadcast()
            }
            "code_assign"->{
                if(c!=codeHost)error("Only the organizer can assign roles")
                val id=m.optString("id")
                val role=m.optString("role")
                codeRoster.assign(id,role)
                codeConnections.forEach { (socket,memberId)->
                    if(memberId==id){
                        codeGuests[socket]=role
                        send(socket,JSONObject().put("type","code_joined").put("role",role).put("token",codeTokens.getValue(id)))
                    }
                }
                codeBroadcast()
            }
            "code_clue"->{
                if(codeHost==null||codeRound.winner.isNotEmpty())error("No active game")
                if(c!=codeHost&&codeGuests[c]!=codeRound.turn+"Captain")error("Only the current team captain can submit a clue")
                val clue=m.optString("clue").trim()
                val count=m.optInt("count",-1)
                codeRound.submitClue(clue,count)
                codeBroadcast()
            }
            "code_guess","code_end"->{
                if(codeHost==null||codeRound.winner.isNotEmpty())error("No active game")
                val playerRole=codeGuests[c]
                val allowed=c==codeHost||playerRole==codeRound.turn||type=="code_end"&&playerRole==codeRound.turn+"Captain"
                if(!allowed)error("Only the active team can act")
                if(m.has("turn")&&m.optString("turn")!=codeRound.turn)error("Turn has changed")
                if(m.has("revealSeq")&&m.optInt("revealSeq",-1)!=codeRound.revealSeq)error("The board has changed")
                if(type=="code_end")codeRound.endTurn()
                else codeRound.guess(m.optInt("index",-1))
                codeBroadcast()
            }
            else->error("Unknown Codewords action")
        }
        return true
    }


    private class TriviaPlayer(name:String,val token:String=UUID.randomUUID().toString(),val progress:TriviaScoreCard=TriviaScoreCard(name)) {
        val name get()=progress.name
    }
    private val triviaPlayers=linkedMapOf<WebSocket,TriviaPlayer>()
    private val triviaScreens=linkedSetOf<WebSocket>()
    // Players restored from a saved party who have not reconnected yet.
    private val triviaAway=mutableListOf<TriviaPlayer>()
    private fun triviaEveryone()=triviaPlayers.values+triviaAway
    private var triviaHost:WebSocket?=null
    private var triviaRoom=""
    private val triviaRound=TriviaRoundState()
    private val triviaBank by lazy { TriviaRoundRules.loadBank(openAsset) }
    private fun triviaReset(){triviaHost=null;triviaRoom="";triviaPlayers.clear();triviaAway.clear();triviaScreens.clear();triviaRound.reset()}
    private fun triviaState():JSONObject =
        triviaRound.snapshot(triviaRoom,System.currentTimeMillis(),
            triviaEveryone().map { it.progress.publicScore() })
    private fun triviaBroadcast(){
        val public=triviaState()
        send(triviaHost,public)
        triviaScreens.forEach{send(it,public)}
        triviaPlayers.forEach{(c,p)->send(c,JSONObject(public.toString()).put("yourAnswer",p.progress.answer))}
        if (universalParty?.code == triviaRoom) broadcastParty()
    }
    private fun triviaHandle(c:WebSocket,m:JSONObject):Boolean{
        val type=m.optString("type")
        if(!type.startsWith("trivia_"))return false
        when(type){
            "trivia_create"->{
                if(sessions.containsKey(c)||codeGuests.containsKey(c)||c==codeHost)error("Already in another room")
                val nextRoom = gameRoomCode(m, UniversalPartySession.Game.TRIVIA)
                if(triviaHost!=null||triviaRoom==nextRoom){
                    require(m.optString("partyToken").isNotBlank() && nextRoom == triviaRoom) { "Trivia room already active" }
                    triviaHost=c;triviaRound.resumeClock(System.currentTimeMillis())
                    send(c,JSONObject().put("type","trivia_created").put("code",triviaRoom));triviaBroadcast();return true
                }
                val industry=m.optString("industry","all")
                // Only the host selects. Players and TVs receive these questions, option orders and results over the socket.
                val round=TriviaSelector.select(triviaBank, industry, m.optString("difficulty","balanced"), random.nextInt(), triviaHistory.load())
                if(round.missing.isNotEmpty())error("Not enough questions for this industry: "+round.missing.joinToString())
                if(round.questions.isEmpty())error("The trivia question bank could not be loaded")
                val deck=round.questions
                triviaHistory.save(round.history)
                triviaReset();triviaHost=c;triviaRoom=nextRoom
                triviaRound.start(deck,m.optInt("seconds",30).takeIf{it in listOf(15,30,45,60)}?:30)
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
                triviaAway.firstOrNull{it.token==resume&&resume.isNotBlank()}?.let{ player ->
                    triviaAway.remove(player);triviaPlayers[c]=player
                    send(c,JSONObject().put("type","trivia_joined").put("token",player.token));triviaBroadcast();return true
                }
                if(triviaRound.finished)error("Round finished")
                if(triviaEveryone().size>=20)error("Room full")
                val name=member?.name ?: m.optString("name").trim().take(24)
                if(name.isBlank())error("Enter your name")
                if(triviaEveryone().any{it.name.equals(name,true)})error("Name already in use")
                val player=TriviaPlayer(name,member?.token ?: UUID.randomUUID().toString());triviaPlayers[c]=player
                send(c,JSONObject().put("type","trivia_joined").put("token",player.token));triviaBroadcast()
            }
            "trivia_next"->{
                if(c!=triviaHost)error("Host only")
                if(triviaRound.finished)error("Round finished")
                if(triviaRound.index>=0&&!triviaRound.revealed)error("Reveal answers first")
                if(triviaRound.next(System.currentTimeMillis()))triviaEveryone().forEach{it.progress.nextQuestion()}
                triviaBroadcast()
            }
            "trivia_answer"->{
                val player=triviaPlayers[c]?:error("Join as a player first")
                if(!triviaRound.answerAvailable(System.currentTimeMillis())||player.progress.answer>=0)error("Answer unavailable")
                if(m.has("index")&&m.optInt("index",-1)!=triviaRound.index)error("Question has changed")
                val answer=m.optInt("answer",-1)
                player.progress.submit(answer);triviaBroadcast()
            }
            "trivia_reveal"->{
                if(c!=triviaHost)error("Host only")
                if(!triviaRound.hasQuestion||triviaRound.revealed)error("No active unanswered question")
                val correct=triviaRound.reveal(System.currentTimeMillis())
                triviaEveryone().forEach{it.progress.reveal(correct)}
                triviaBroadcast()
            }
            else->error("Unknown Trivia action")
        }
        return true
    }

    // Cinema Mystery runs in the host's page. The server checks who is speaking and who may listen.
    private val mystery = MysteryRelay(::send)
    private fun mysteryHandle(c: WebSocket, m: JSONObject): Boolean {
        val type = m.optString("type")
        if (!type.startsWith("mystery_")) return false
        when (type) {
            "mystery_create" -> {
                require(m.optString("partyToken").isNotBlank()) { "Cinema Mystery is played in a party" }
                mystery.open(c, gameRoomCode(m, UniversalPartySession.Game.MYSTERY)); broadcastParty()
            }
            "mystery_join" -> {
                val member = requireNotNull(partyMember(m, UniversalPartySession.Game.MYSTERY, m.optString("code"))) { "Room not found" }
                mystery.join(c, member.id, member.name)
            }
            "mystery_act" -> mystery.act(c, m.optJSONObject("action"))
            "mystery_push" -> if (mystery.publish(c, m)) broadcastParty() else partyChanged = true
            "mystery_refuse" -> mystery.refuse(c, m)
            else -> error("Unknown Mystery action")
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

    private class Player(val contestant:AuctionContestant,val token:String,var ws:WebSocket?=null) {
        val id get()=contestant.id
        val name get()=contestant.name
    }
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
            val filename = PartyAssetRoutes.filename(path)
            if(filename.isEmpty()) return newFixedLengthResponse(Response.Status.NOT_FOUND,"text/plain","Not found")
            val mime = PartyAssetRoutes.mime(filename)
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

    /** A WebSocketServer can only be started once, so every start uses a new one. */
    private inner class PartySocket : WebSocketServer(InetSocketAddress("0.0.0.0",3000)) {
        val started = CountDownLatch(1)
        val failure = AtomicReference<Exception?>(null)
        init { isReuseAddr = true }
        override fun onOpen(conn:WebSocket, handshake:ClientHandshake) {}
        override fun onClose(conn:WebSocket, code:Int, reason:String, remote:Boolean) { handlePartyDisconnect(conn) }
        override fun onMessage(conn:WebSocket, message:String) = synchronized(this@LocalPartyServer) {
            // Only the host page may send more: it carries the whole game.
            try { if(message.length>8192 && !(conn==mystery.host && message.length<=MYSTERY_MESSAGE)) error("Message too large"); handlePartyMessage(conn,JSONObject(message)) }
            catch(e:Exception) { send(conn,JSONObject().put("type","error").put("message",e.message?:"Invalid request")) }
        }
        override fun onError(conn:WebSocket?, ex:Exception) { if (started.count > 0) failure.compareAndSet(null, ex); started.countDown() }
        override fun onStart() { connectionLostTimeout=15; started.countDown() }
    }
    private var socket: PartySocket? = null
    internal fun handlePartyDisconnect(conn: WebSocket): Unit = synchronized(this) {
            universalSockets.remove(conn);hiddenSockets.remove(conn)
            val seat = memberSockets.remove(conn) != null || organizerSockets.remove(conn)
            tvRemote.drop(conn)
            if(partyTvSockets.remove(conn) || seat) broadcastParty()
            if (mystery.drop(conn)) { broadcastParty(); return@synchronized }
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
        if (!universalHandle(connection, message) && !mysteryHandle(connection, message) && !triviaHandle(connection, message) && !codeHandle(connection, message)) handleAuctionMessage(connection, message)
    }
    private var universalParty: UniversalPartySession? = null
    private val universalSockets = linkedSetOf<WebSocket>()
    private val memberSockets = linkedMapOf<WebSocket, String>()
    private val organizerSockets = linkedSetOf<WebSocket>()
    /** Pages in the background: the phone is connected, but its player is looking at something else. */
    private val hiddenSockets = linkedSetOf<WebSocket>()
    private val leftMembers = linkedSetOf<String>()
    private fun presence(party: UniversalPartySession, id: String): String {
        val sockets = memberSockets.filterValues { it == id }.keys +
            if (party.organizerPlayer(party.organizerToken)?.id == id) organizerSockets else emptySet()
        val open = sockets.filter { it.isOpen }
        return when {
            open.any { it !in hiddenSockets } -> "here"
            open.isNotEmpty() -> "away"
            id in leftMembers -> "left"
            else -> "offline"
        }
    }
    private fun clearPresence() { organizerSockets.clear(); hiddenSockets.clear(); leftMembers.clear() }
    private fun dropLeftMembers(party: UniversalPartySession) { leftMembers.forEach(party::leave); leftMembers.clear() }
    private var partyRound = 0L
    private val partyTvSockets = linkedSetOf<WebSocket>()
    private var partyHttpSeen = 0L
    private val tvRemote = PartyTvRemote({ java.security.SecureRandom().nextInt(it) }, ::send)
    private fun hostPages() = organizerSockets.filter { it.isOpen }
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
            if (codeRound.winner.isNotEmpty()) partyResults.put(JSONObject().put("game","codewords").put("winner",codeRound.winner))
            send(codeHost,ended); codeGuests.keys.forEach { send(it,ended) }; codeScreens.forEach { send(it,ended) }; codeReset()
        }
        if (triviaRoom == party.code) {
            if (triviaRound.finished) partyResults.put(JSONObject().put("game","trivia").put("players",triviaState().getJSONArray("players")))
            send(triviaHost,ended); triviaPlayers.keys.forEach { send(it,ended) }; triviaScreens.forEach { send(it,ended) }; triviaReset()
        }
        if (mystery.room == party.code) {
            if (mystery.finished) partyResults.put(JSONObject().put("game","mystery").put("winner",mystery.winner))
            mystery.end(ended)
        }
        while(partyResults.length()>20)partyResults.remove(0)
    }
    private fun endParty(party: UniversalPartySession) {
        resetPartyGame(party)
        universalSockets.forEach { send(it,JSONObject().put("type","room_ended").put("message","Party ended")) }
        universalSockets.clear(); memberSockets.clear(); clearPresence(); partyTvSockets.clear();tvRemote.clear();partyHttpSeen=0; universalParty = null
        partySave.clear()
    }

    // --- Saved party. Everything below runs with the room-state lock held.
    private var partyChanged = false
    private fun saveParty() {
        val party = universalParty ?: return
        partyChanged = false
        val now = System.currentTimeMillis()
        val saved = JSONObject().put("version", 1).put("savedAt", now).put("party", party.save()).put("round", partyRound).put("results", partyResults)
        if (room == party.code) saved.put("bid", JSONObject().put("hostToken", bidHostToken).put("mode", mode).put("seconds", seconds).put("phase", phase)
            .put("industry", auctionIndustry).put("pool", auctionPool)
            .put("lot", auctionLot.save(if (bidHostResumeUntil > 0) bidHostResumeUntil - 30_000 else now)).put("results", results ?: JSONObject.NULL)
            .put("players", JSONArray(players.values.map { it.contestant.save().put("token", it.token) })))
        if (codeRoom == party.code) saved.put("codewords", JSONObject().put("round", codeRound.save()).put("roster", codeRoster.save()).put("tokens", JSONObject(codeTokens.toMap())))
        if (triviaRoom == party.code) saved.put("trivia", JSONObject().put("round", triviaRound.save(now))
            .put("players", JSONArray(triviaEveryone().map { it.progress.save().put("token", it.token) })))
        if (mystery.room == party.code) saved.put("mystery", mystery.save())
        // A full or failing disk must not interrupt the game in progress.
        runCatching { partySave.save(saved.toString()) }
    }
    private fun loadParty(): JSONObject? {
        val raw = partySave.load() ?: return null
        val saved = runCatching {
            JSONObject(raw).takeIf { it.getInt("version") == 1 && System.currentTimeMillis() - it.getLong("savedAt") in 0..PARTY_KEPT_MILLIS }
        }.getOrNull()
        if (saved == null) partySave.clear() // too old or unreadable
        return saved
    }
    private fun restoreParty(saved: JSONObject) {
        val party = UniversalPartySession.restore(saved.getJSONObject("party"))
        val now = System.currentTimeMillis()
        partyRound = saved.getLong("round")
        saved.getJSONArray("results").let { for (i in 0 until it.length()) partyResults.put(it.get(i)) }
        saved.optJSONObject("bid")?.let { bid ->
            room = party.code; bidHostToken = bid.getString("hostToken"); mode = bid.getString("mode"); seconds = bid.getInt("seconds")
            auctionIndustry = bid.optString("industry", "tollywood"); auctionPool = bid.optInt("pool")
            phase = bid.getString("phase"); results = bid.optJSONArray("results"); auctionLot.restore(bid.getJSONObject("lot"), now)
            bidHostResumeUntil = now + 30_000 // The bid clock waits for the host, as after a short disconnect.
            val list = bid.getJSONArray("players")
            for (i in 0 until list.length()) list.getJSONObject(i).let { players[it.getString("id")] = Player(AuctionContestant.restore(it), it.getString("token")) }
        }
        saved.optJSONObject("codewords")?.let { code ->
            codeRoom = party.code; codeRound.restore(code.getJSONObject("round")); codeRoster.restore(code.getJSONArray("roster"))
            code.getJSONObject("tokens").let { for (id in it.keys()) codeTokens[id] = it.getString(id) }
        }
        saved.optJSONObject("trivia")?.let { trivia ->
            triviaRoom = party.code; triviaRound.restore(trivia.getJSONObject("round"))
            val list = trivia.getJSONArray("players")
            for (i in 0 until list.length()) list.getJSONObject(i).let { triviaAway.add(TriviaPlayer(it.getString("name"), it.getString("token"), TriviaScoreCard.restore(it))) }
        }
        saved.optJSONObject("mystery")?.let { mystery.restore(party.code, it) }
        universalParty = party
    }
    /** What the host can return to, without credentials or answers. Null when there is nothing to resume. */
    fun savedParty(): JSONObject? = synchronized(this) {
        if (universalParty != null) saveParty()
        val saved = loadParty() ?: return null
        val party = saved.getJSONObject("party")
        JSONObject().put("code", party.getString("code")).put("game", party.getString("game").lowercase()).put("players", party.getJSONArray("members").length())
            .put("minutes", (System.currentTimeMillis() - saved.getLong("savedAt")) / 60_000)
    }
    /** Brings a saved party back and opens the connection. Returns the organizer credential for this phone's own page. */
    fun resumeParty(): String {
        synchronized(this) {
            if (universalParty == null) {
                val saved = loadParty() ?: error("There is no saved party to resume")
                try { restoreParty(saved) } catch (e: Exception) { clearRooms(); partySave.clear(); throw IllegalStateException("The saved party could not be read. Host a new party.", e) }
            }
        }
        start()
        return synchronized(this) { requireNotNull(universalParty).organizerToken }
    }
    fun discardSavedParty() { synchronized(this) { universalParty?.let(::endParty); partySave.clear() } }

    private fun broadcastParty() {
        partyChanged = true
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
            UniversalPartySession.Game.MYSTERY -> if(mystery.room == party.code) mystery.display() else null
            else -> null
        }
        val started = display != null && when(state.game) {
            UniversalPartySession.Game.BID -> phase == "auction" || phase == "movies"
            UniversalPartySession.Game.CODEWORDS -> codeRound.inProgress
            UniversalPartySession.Game.MYSTERY -> mystery.inProgress
            else -> triviaRound.index >= 0 && !triviaRound.finished
        }
        val finished = display != null && when(state.game) {
            UniversalPartySession.Game.BID -> phase == "results"
            UniversalPartySession.Game.CODEWORDS -> codeRound.winner.isNotEmpty()
            UniversalPartySession.Game.MYSTERY -> mystery.finished
            else -> triviaRound.finished
        }
        return JSONObject().put("type", "party_state").put("inProgress", started).put("finished", finished).put("code", state.code)
            .put("round",partyRound).put("tvControl",tvRemote.active).put("hostConnected",organizerSockets.any { it.isOpen }).put("tvConnected",partyTvSockets.any { it.isOpen } || System.currentTimeMillis()-partyHttpSeen<5000).put("ready",display != null).put("display",display ?: JSONObject.NULL)
            .put("results",partyResults)
            .put("game", state.game.name.lowercase()).put("revision", state.revision)
            .put("members", JSONArray().apply {
                state.members.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("status", presence(party, it.id))) }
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
                partyHttpSeen=0;partyTvSockets.clear();tvRemote.clear()
                while(partyResults.length()>0) partyResults.remove(0)
                universalSockets.add(c);organizerSockets.add(c)
                send(c, organizerResponse(party))
            }
            "party_resume" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("token") == party.organizerToken) { "Invalid organizer credential" }
                universalSockets.add(c);organizerSockets.add(c)
                send(c, organizerResponse(party))
            }
            "party_end" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("token") == party.organizerToken) { "Only the organizer can end the party" }
                endParty(party)
            }
            "party_join" -> {
                val party = universalParty ?: error("Party not found")
                val member = party.join(m.optString("code"), m.optString("name"), m.optString("token")) { id ->
                    memberSockets.any { (socket, member) -> member == id && socket.isOpen }
                }
                memberSockets[c] = member.id;leftMembers.remove(member.id)
                universalSockets.add(c)
                send(c, JSONObject().put("type", "party_joined").put("id", member.id).put("name",member.name).put("token", member.token))
            }
            "party_presence" -> {
                if (c !in memberSockets && c !in organizerSockets) return true
                if (!(if (m.optBoolean("away")) hiddenSockets.add(c) else hiddenSockets.remove(c))) return true
            }
            "party_leave" -> {
                val party = universalParty ?: return true
                val id = memberSockets.remove(c) ?: return true
                universalSockets.remove(c);hiddenSockets.remove(c);leftMembers.add(id)
                // A round in progress still needs the seat. It goes when the next game starts.
                if (party.snapshot().game == UniversalPartySession.Game.LOBBY) dropLeftMembers(party)
            }
            "party_watch" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("code") == party.code) { "Party not found" }
                require(!sessions.containsKey(c) && c !in codeGuests && c !in triviaPlayers && c != codeHost && c != triviaHost && !mystery.holds(c)) { "Use a separate TV connection" }
                universalSockets.add(c);partyTvSockets.add(c);tvRemote.watch(c, m.optString("key"))
            }
            "party_tv_ask" -> { require(c in partyTvSockets) { "Open the TV page again" }; tvRemote.ask(c, hostPages()); return true }
            "party_remote" -> { tvRemote.press(c, m.optJSONObject("action"), hostPages()); return true }
            "party_tv_allow", "party_panel" -> {
                val party = universalParty ?: error("Party not found")
                require(m.optString("token") == party.organizerToken) { "Host only" }
                if (type == "party_panel") { tvRemote.show(m.optJSONObject("panel"), partyTvSockets); return true }
                tvRemote.answer(m, partyTvSockets)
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
                    resetPartyGame(party); dropLeftMembers(party); partyRound++
                    party.switchGame(party.organizerToken,next)
                }
                universalSockets.add(c)
            }
            else -> error("Unknown party action")
        }
        partyChanged = true
        universalParty?.let { party ->
            val state = universalSnapshot(party)
            universalSockets.forEach { send(it, state) }
        }
        return true
    }
    private val lifecycleLock = Any()

    fun start():String = synchronized(lifecycleLock) {
        if(!running) {
            val next = PartySocket()
            try {
                http.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                next.start()
                if(!next.started.await(5, TimeUnit.SECONDS)) error("WebSocket server did not finish starting within 5 seconds")
                next.failure.get()?.let { throw it }
                socket = next
                running=true
                startTicker()
                lanRegistration = PartyLanDiscovery.advertise(networkContext)
            } catch (e:Exception) {
                try { next.stop(500) } catch (_:Exception) {}
                try { http.stop() } catch (_:Exception) {}
                if (e is BindException) throw IllegalStateException("Another copy of the game is using the party connection. Close it, then try again.", e)
                throw e
            }
        }
        return address() ?: ""
    }
    fun stop() = synchronized(lifecycleLock) {
        synchronized(this) { ticker = null; saveParty() }
        if (running) {
            lanRegistration?.close(); lanRegistration = null
            // The WebSocket close callback acquires the room-state lock.
            socket?.stop(1000)
            socket = null
            http.stop()
            running = false
        }
        synchronized(this) { clearRooms() }
    }
    private fun clearRooms() {
        reset()
        codeReset()
        triviaReset()
        mystery.reset()
        universalSockets.clear();memberSockets.clear();clearPresence();partyTvSockets.clear();partyHttpSeen=0
        universalParty = null
        while(partyResults.length()>0) partyResults.remove(0)
    }
    fun addresses(): List<String> = LanAddresses.current(networkContext).map { it.ip }
    fun address():String? = addresses().firstOrNull()
    fun diagnostics(): JSONObject = JSONObject().put("addresses", JSONArray(addresses()))
        .put("hotspotAddresses", JSONArray(LanAddresses.hotspotCandidates(LanAddresses.current(networkContext)).map { it.ip }))
        .put("running", synchronized(lifecycleLock) { running })
    private fun reset(){bidScreens.clear();players.clear();sessions.clear();auctionLot.reset();auctionIndustry="tollywood";auctionPool=0;host=null;bidHostToken="";bidHostResumeUntil=0;room="";phase="lobby";tvControlEnabled=false;results=null}
    private fun send(c:WebSocket?,o:JSONObject){try{if(c?.isOpen==true)c.send(o.toString())}catch(_:Exception){}}
    private fun state():JSONObject {
        val list=JSONArray()
        players.values.forEach { p->list.put(p.contestant.publicState()) }
        val auctionTime = if (bidHostResumeUntil > 0) bidHostResumeUntil - 30_000 else System.currentTimeMillis()
        val remaining = auctionLot.remaining(auctionTime)
        val high=auctionLot.highId?.let{players[it]}?.let{JSONObject().put("id", it.id).put("name",it.name).put("amount",auctionLot.highAmount)}
        return JSONObject().put("code",room).put("mode",mode).put("seconds",seconds).put("phase",phase).put("tvControlEnabled",tvControlEnabled).put("lot",auctionLot.lot?.let(AuctionRules::publicEntry)?:JSONObject.NULL).put("high",high?:JSONObject.NULL)
            .put("hostConnected", host != null).put("industry", auctionIndustry).put("poolTotal", auctionPool).put("revealed", auctionLot.revealed())
            .put("paused", auctionLot.paused).put("call", auctionLot.call(auctionTime) ?: JSONObject.NULL).put("callSeconds", auctionLot.callSeconds)
            .put("remainingMillis", remaining ?: JSONObject.NULL)
            .put("remaining", remaining?.let { (it + 999) / 1000 } ?: JSONObject.NULL).put("players",list).put("history",auctionLot.history).put("results",results?:JSONObject.NULL)
    }
    private fun broadcast(){val s=state();send(host,JSONObject().put("type","state").put("state",s));players.values.forEach{p->send(p.ws,JSONObject().put("type","state").put("state",s).put("you",p.id))};bidScreens.forEach{send(it,JSONObject().put("type","state").put("state",s))};if(universalParty?.code==room)broadcastParty()}
    private fun endLot(){
        if(auctionLot.lot==null)return
        var outcome="Unsold"
        val p=auctionLot.highId?.let{players[it]}
        if(p!=null && p.contestant.award(requireNotNull(auctionLot.lot),auctionLot.highAmount)) outcome=p.name+" · "+CineCredits.crore(auctionLot.highAmount)
        auctionLot.close(outcome);broadcast()
    }
    private fun setAuctionClock(m:JSONObject) {
        mode=m.optString("mode").takeIf{it=="calls"||it=="auto"}?:"manual"
        seconds=m.optInt("seconds",30).takeIf{it in listOf(10,15,20,30,45,60)}?:30
    }
    private fun startBidGame(m:JSONObject) {
        if(phase!="lobby")error("Game already started")
        val organizerPlayer = universalParty?.takeIf { it.code == room }?.let { it.organizerPlayer(it.organizerToken) }
        if(organizerPlayer != null && players[organizerPlayer.id]?.ws?.isOpen != true) error("Open Play and wait for your player connection before starting.")
        if(players.values.none { it.ws?.isOpen == true }) error("Wait for at least one player")
        // A guest's game page can open after the host taps Start. Everyone who is in the party gets a seat.
        val party = universalParty?.takeIf { it.code == room }
        val inParty = if (party == null) emptySet() else memberSockets.filterKeys { it.isOpen }.values.toSet()
        players.values.removeAll { it.ws?.isOpen != true && it.id !in inParty }
        party?.members()?.filter { it.id in inParty && it.id !in players }?.forEach { players[it.id] = Player(AuctionContestant(it.id, it.name), it.token) }
        auctionIndustry=m.optString("industry").takeIf{it in AUCTION_INDUSTRIES}?:"tollywood"
        auctionPool=m.optInt("poolTotal").coerceIn(0,1000)
        phase="auction";broadcast()
    }
    private fun handleTvBidAction(type:String,m:JSONObject) {
        when(type) {
            "lot" -> {
                if(phase!="auction"||auctionLot.lot!=null)error("Finish current auction first")
                val kind=m.optString("kind");val name=m.optString("name").trim().take(40)
                auctionLot.open(UUID.randomUUID().toString(),kind,name,mode!="manual",seconds,System.currentTimeMillis(),
                    m.optInt("rating",AuctionRules.DEFAULT_RATING),m.optString("traits"),mode=="calls",m.optString("films"),m.optString("wiki"));broadcast()
            }
            "close" -> {
                if(phase!="auction")error("Auction not started")
                // A bid can arrive while the host is tapping Pass. The bid wins.
                if(m.optBoolean("pass")&&auctionLot.highId!=null)error("A bid just came in, so this star was not passed.")
                endLot()
            }
            "movies" -> {if(phase!="auction"||auctionLot.lot!=null)error("Finish auction first");phase="movies";broadcast()}
        }
    }
    internal fun handleAuctionMessage(c:WebSocket,m:JSONObject) {
        val type=m.optString("type")
        val id=sessions[c]
        if(id==null) {
            if(bidScreens.contains(c) && type in listOf("start","lot","close","movies")) {
                if (!tvControlEnabled || host == null) error("Host must be connected and enable TV controls first")
                if(type=="start") {startBidGame(m);return}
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
                if (bidHostResumeUntil > 0 && auctionLot.deadline > 0) {
                    auctionLot.resume(System.currentTimeMillis() - (bidHostResumeUntil - 30_000))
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
                    if(bidHostResumeUntil>0 && auctionLot.deadline>0) auctionLot.resume(System.currentTimeMillis() - (bidHostResumeUntil - 30_000))
                    host=c;bidHostResumeUntil=0L;sessions[c]="HOST"
                    send(c,JSONObject().put("type","created").put("code",room).put("token",bidHostToken));broadcast();return
                }
                reset();room=nextRoom;host=c;sessions[c]="HOST";setAuctionClock(m)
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
                if (phase != "lobby" && (member == null || phase != "auction")) error("The auction is over for this round. You play in the next game.")
                val pid=member?.id ?: UUID.randomUUID().toString();val name=member?.name ?: m.optString("name").trim().take(40).ifBlank{"Player "+(players.size+1)}
                val player = Player(AuctionContestant(pid, name), member?.token ?: UUID.randomUUID().toString(), c)
                players[pid] = player
                sessions[c] = pid
                send(c,JSONObject().put("type","joined").put("code",room).put("id",pid).put("token",player.token));broadcast();return
            }
            error("Create or join first")
        }
        val isHost=id=="HOST";val p=players[id]
        when(type) {
            "tv_control" -> {if(!isHost)error("Host only");tvControlEnabled=m.optBoolean("enabled");broadcast()}
            "start" -> {if(!isHost)error("Host only");startBidGame(m)}
            "lot", "close", "movies" -> {
                if (!isHost) error("Host only")
                handleTvBidAction(type, m)
            }
            "bid" -> {if(isHost||p==null||phase!="auction"||auctionLot.lot==null||host==null)error("Bidding unavailable")
                val now=System.currentTimeMillis()
                if(auctionLot.expired(now)){endLot();error("Auction closed")}
                auctionLot.bid(p.id,p.contestant.budget,m.optString("lotId").takeIf{m.has("lotId")},
                    m.optInt("amount",-1).takeIf{m.has("amount")},mode!="manual",now)
                broadcast()
            }
            "pause" -> {
                if(!isHost||auctionLot.lot==null||auctionLot.deadline==0L)error("There is no running clock to pause")
                if(m.optBoolean("paused"))auctionLot.pause(System.currentTimeMillis()) else auctionLot.unpause(System.currentTimeMillis())
                broadcast()
            }
            "mode" -> {if(!isHost||auctionLot.lot!=null)error("Host only, between lots");setAuctionClock(m);broadcast()}
            "submit" -> {
                if(isHost||p==null||phase!="movies")error("Movie submissions unavailable")
                p.contestant.submit(m);broadcast()
            }
            "results" -> {if(!isHost||phase!="movies")error("Host only during movie making");val ranked=AuctionContestant.rank(players.values.map{it.contestant},m.optBoolean("final"))
                phase="results";results=ranked
                broadcast()
            }
            else -> error("Unknown action")
        }
    }
    @Volatile private var ticker: Thread? = null
    /** Runs only while the party is open; clearing [ticker] ends it. */
    private fun startTicker() {
        val next = Thread({
        while(ticker === Thread.currentThread()) {Thread.sleep(250);synchronized(this@LocalPartyServer) {
            if (ticker !== Thread.currentThread()) return@Thread
            if (partyChanged) saveParty()
            if (running && room != universalParty?.code && bidHostResumeUntil > 0 && System.currentTimeMillis() >= bidHostResumeUntil) {
                val ended = JSONObject().put("type", "room_ended").put("message", "Host did not reconnect. The room ended.")
                players.values.forEach { send(it.ws, ended) }
                bidScreens.forEach { send(it, ended) }
                reset(); broadcastParty()
            }
            if(running&&partyHttpSeen>0&&System.currentTimeMillis()-partyHttpSeen>=5000){partyHttpSeen=0;broadcastParty()}
            if(running&&host!=null&&auctionLot.expired(System.currentTimeMillis()))endLot()
            if(running&&triviaRound.deadline>0&&System.currentTimeMillis()>=triviaRound.deadline&&!triviaRound.revealed){
                val correct=triviaRound.reveal(System.currentTimeMillis())
                triviaEveryone().forEach{it.progress.reveal(correct)}
                triviaBroadcast()
            }
            if(running&&triviaRound.advanceAt>0&&System.currentTimeMillis()>=triviaRound.advanceAt){
                if(triviaRound.next(System.currentTimeMillis()))triviaEveryone().forEach{it.progress.nextQuestion()}
                triviaBroadcast()
            }} }
        }, "cinema-party-timer")
        next.isDaemon = true
        ticker = next // registered before it starts, because the loop checks it
        next.start()
    }
    private companion object {
        private const val MYSTERY_MESSAGE = 262_144
        const val PARTY_KEPT_MILLIS = 12 * 60 * 60 * 1000L
        val AUCTION_INDUSTRIES = setOf("tollywood", "bollywood", "hollywood", "kollywood", "mollywood", "sandalwood", "mix")
    }
}
