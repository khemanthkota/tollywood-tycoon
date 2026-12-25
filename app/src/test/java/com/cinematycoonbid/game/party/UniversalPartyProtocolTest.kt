package com.cinematycoonbid.game

import java.lang.reflect.Proxy
import org.java_websocket.WebSocket
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class UniversalPartyProtocolTest {
    private class Connection {
        private val messages = mutableListOf<JSONObject>()
        val socket = Proxy.newProxyInstance(WebSocket::class.java.classLoader, arrayOf(WebSocket::class.java)) { value, call, args ->
            when(call.name) {
                "isOpen" -> true
                "hashCode" -> System.identityHashCode(value)
                "equals" -> value === args?.get(0)
                "send" -> messages.add(JSONObject(args[0].toString()))
                else -> null
            }
        } as WebSocket
        fun send(server: LocalPartyServer, type: String, vararg fields: Pair<String, Any>) {
            server.handlePartyMessage(socket, JSONObject().put("type",type).apply { fields.forEach { (k,v) -> put(k,v) } })
        }
        fun latest(type: String) = messages.last { it.optString("type")==type }
    }

    @Test fun sharedPartySwitchesGamesWithOneIdentityAndPublicDisplay() {
        val server = LocalPartyServer(openAsset = TriviaTestAssets::open)
        val hub = Connection(); val playerHub=Connection(); val tv=Connection(); val outsider=Connection()
        hub.send(server,"party_create")
        val created=hub.latest("party_created")
        val code=created.getString("code"); val organizer=created.getString("token")
        playerHub.send(server,"party_join","code" to code,"name" to "Maya")
        val member=playerHub.latest("party_joined")
        val token=member.getString("token"); val id=member.getString("id")
        tv.send(server,"party_watch","code" to code)
        assertTrue(tv.latest("party_state").getBoolean("tvConnected"))
        assertTrue(runCatching { tv.send(server,"party_tv_switch","game" to "bid") }.isFailure)
        assertTrue(runCatching { playerHub.send(server,"party_switch","game" to "bid","token" to token) }.isFailure)
        hub.send(server,"party_switch","game" to "bid","token" to organizer)
        val bidHost=Connection(); val bidder=Connection()
        bidHost.send(server,"create","partyToken" to organizer,"partyRound" to 1)
        assertEquals(code,bidHost.latest("created").getString("code"))
        assertTrue(runCatching { outsider.send(server,"join","code" to code,"name" to "Maya") }.isFailure)
        bidder.send(server,"join","code" to code,"partyRound" to 1,"partyMemberToken" to token)
        assertEquals(id,bidder.latest("joined").getString("id"))
        assertEquals("Maya",tv.latest("party_state").getJSONObject("display").getJSONObject("state").getJSONArray("players").getJSONObject(0).getString("name"))
        hub.send(server,"party_tv_control","token" to organizer,"enabled" to true)
        assertFalse(tv.latest("party_state").getBoolean("tvControl"))
        assertTrue(runCatching { tv.send(server,"party_tv_switch","game" to "trivia") }.isFailure)
        // A player may open the public TV URL in a separate connection; it is still read-only.
        outsider.send(server,"party_watch","code" to code)
        assertTrue(runCatching { outsider.send(server,"party_tv_switch","game" to "trivia") }.isFailure)
        assertTrue(runCatching { playerHub.send(server,"party_switch","game" to "trivia","token" to token) }.isFailure)
        assertEquals("bid",tv.latest("party_state").getString("game"))
        server.handlePartyDisconnect(bidHost.socket)
        val newBidHost=Connection()
        newBidHost.send(server,"create","partyToken" to organizer,"partyRound" to 1)
        assertEquals(code,newBidHost.latest("created").getString("code"))
        assertEquals(id,newBidHost.latest("state").getJSONObject("state").getJSONArray("players").getJSONObject(0).getString("id"))
        server.handlePartyDisconnect(bidHost.socket)
        hub.send(server,"party_switch","game" to "trivia","token" to organizer)
        assertFalse(tv.latest("party_state").getBoolean("ready"))
        val triviaHost=Connection();val answerer=Connection()
        triviaHost.send(server,"trivia_create","partyToken" to organizer,"partyRound" to 2,"industry" to "tollywood","difficulty" to "expert")
        assertTrue(runCatching { answerer.send(server,"trivia_join","code" to code,"partyRound" to 1,"partyMemberToken" to token) }.isFailure)
        answerer.send(server,"trivia_join","code" to code,"partyRound" to 2,"partyMemberToken" to token)
        assertEquals(token,answerer.latest("trivia_joined").getString("token"))
        triviaHost.send(server,"trivia_next")
        val publicTrivia=tv.latest("party_state").getJSONObject("display")
        assertTrue(publicTrivia.isNull("correct"));assertFalse(publicTrivia.has("yourAnswer"))
        server.handlePartyDisconnect(triviaHost.socket)
        val newTriviaHost=Connection()
        newTriviaHost.send(server,"trivia_create","partyToken" to organizer,"partyRound" to 2)
        assertEquals(publicTrivia.getInt("index"),newTriviaHost.latest("trivia_state").getInt("index"))
        assertEquals(publicTrivia.getString("question"),newTriviaHost.latest("trivia_state").getString("question"))
        hub.send(server,"party_switch","game" to "codewords","token" to organizer)
        val codeHost=Connection();val captain=Connection()
        codeHost.send(server,"code_create","partyToken" to organizer,"partyRound" to 3,"names" to JSONArray(List(25){"Card ${it+1}"}))
        captain.send(server,"code_join","code" to code,"partyRound" to 3,"partyMemberToken" to token)
        assertEquals(token,captain.latest("code_joined").getString("token"))
        val public=server.publicTvState("party",code)!!
        assertTrue(public.getJSONObject("display").getJSONArray("cards").getJSONObject(0).isNull("color"))
        assertFalse(public.toString().contains(token));assertFalse(public.toString().contains(organizer))
        assertFalse(captain.latest("code_state").getJSONArray("cards").getJSONObject(0).isNull("color"))
        assertEquals(id,public.getJSONArray("members").getJSONObject(0).getString("id"))
        val key=captain.latest("code_state").getJSONArray("cards")
        val red=(0 until key.length()).first { key.getJSONObject(it).getString("color")=="red" }
        codeHost.send(server,"code_guess","index" to red,"turn" to "red","revealSeq" to 0)
        server.handlePartyDisconnect(codeHost.socket)
        assertTrue(tv.latest("party_state").getBoolean("ready"))
        val newCodeHost=Connection()
        assertTrue(runCatching{newCodeHost.send(server,"code_create","partyToken" to token,"partyRound" to 3)}.isFailure)
        assertTrue(runCatching{newCodeHost.send(server,"code_create","partyToken" to organizer,"partyRound" to 2)}.isFailure)
        newCodeHost.send(server,"code_create","partyToken" to organizer,"partyRound" to 3)
        assertTrue(newCodeHost.latest("code_state").getJSONArray("cards").getJSONObject(red).getBoolean("open"))
        assertTrue(captain.latest("code_state").getJSONArray("cards").getJSONObject(red).getBoolean("open"))
        server.handlePartyDisconnect(codeHost.socket)
        assertTrue(tv.latest("party_state").getBoolean("ready"))
        hub.send(server,"party_switch","game" to "lobby","token" to organizer)
        assertEquals("lobby",tv.latest("party_state").getString("game"))
        assertEquals(code,tv.latest("party_state").getString("code"))
        val resumed=Connection()
        resumed.send(server,"party_join","code" to code,"token" to token)
        assertEquals(id,resumed.latest("party_joined").getString("id"))
        hub.send(server,"party_end","token" to organizer)
        assertNull(server.publicTvState("party",code))
        assertEquals("Party ended",tv.latest("room_ended").getString("message"))
    }

    @Test fun organizerCanPlayAllGamesWithoutLeakingOrganizerCredential() {
        val server = LocalPartyServer(openAsset = TriviaTestAssets::open)
        val hub=Connection();hub.send(server,"party_create","hostName" to "Host")
        val created=hub.latest("party_created")
        val code=created.getString("code");val organizer=created.getString("token")
        val member=created.getJSONObject("hostPlayer");val playerToken=member.getString("token");val id=member.getString("id")
        assertNotEquals(organizer,playerToken)
        val resumed=Connection();resumed.send(server,"party_resume","token" to organizer)
        assertEquals(playerToken,resumed.latest("party_created").getJSONObject("hostPlayer").getString("token"))
        val tv=Connection();tv.send(server,"party_watch","code" to code)
        assertFalse(tv.latest("party_state").toString().contains(playerToken))
        assertFalse(tv.latest("party_state").toString().contains(organizer))
        hub.send(server,"party_switch","game" to "bid","token" to organizer)
        val host=Connection();host.send(server,"create","partyToken" to organizer,"partyRound" to 1)
        assertTrue(runCatching { host.send(server,"start") }.isFailure)
        val bidder=Connection();bidder.send(server,"join","code" to code,"partyRound" to 1,"partyMemberToken" to playerToken)
        host.send(server,"start")
        assertEquals(id,bidder.latest("joined").getString("id"))
        assertTrue(runCatching { bidder.send(server,"party_switch","game" to "trivia","token" to playerToken) }.isFailure)
        hub.send(server,"party_switch","game" to "trivia","token" to organizer)
        val triviaHost=Connection();triviaHost.send(server,"trivia_create","partyToken" to organizer,"partyRound" to 2,"industry" to "tollywood","difficulty" to "expert")
        val answerer=Connection();answerer.send(server,"trivia_join","code" to code,"partyRound" to 2,"partyMemberToken" to playerToken)
        assertEquals(playerToken,answerer.latest("trivia_joined").getString("token"))
        hub.send(server,"party_switch","game" to "codewords","token" to organizer)
        val codeHost=Connection();codeHost.send(server,"code_create","partyToken" to organizer,"partyRound" to 3,"names" to JSONArray(List(25){"Card ${it+1}"}))
        val codePlayer=Connection();codePlayer.send(server,"code_join","code" to code,"partyRound" to 3,"partyMemberToken" to playerToken)
        assertEquals(playerToken,codePlayer.latest("code_joined").getString("token"))
        val public=tv.latest("party_state")
        assertEquals(id,public.getJSONArray("members").getJSONObject(0).getString("id"))
        assertFalse(public.toString().contains(playerToken))
        assertFalse(public.toString().contains(organizer))
    }

    @Test fun everyoneSeesWhoIsHereAwayDisconnectedOrGone() {
        val server = LocalPartyServer(openAsset = TriviaTestAssets::open)
        val hub = Connection(); val maya = Connection(); val ravi = Connection(); val tv = Connection()
        hub.send(server, "party_create", "hostName" to "Hemanth")
        val code = hub.latest("party_created").getString("code"); val organizer = hub.latest("party_created").getString("token")
        maya.send(server, "party_join", "code" to code, "name" to "Maya"); ravi.send(server, "party_join", "code" to code, "name" to "Ravi")
        tv.send(server, "party_watch", "code" to code)
        fun people() = tv.latest("party_state").getJSONArray("members").let { list -> (0 until list.length()).associate { list.getJSONObject(it).getString("name") to list.getJSONObject(it).getString("status") } }
        assertEquals(mapOf("Hemanth" to "here", "Maya" to "here", "Ravi" to "here"), people())
        maya.send(server, "party_presence", "away" to true); assertEquals("away", people()["Maya"])
        maya.send(server, "party_presence", "away" to false); assertEquals("here", people()["Maya"])
        tv.send(server, "party_presence", "away" to true); assertEquals("here", people()["Maya"]) // a TV has no seat
        server.handlePartyDisconnect(maya.socket); assertEquals("offline", people()["Maya"])
        val back = Connection(); back.send(server, "party_join", "code" to code, "name" to "Maya", "token" to maya.latest("party_joined").getString("token"))
        assertEquals("here", people()["Maya"])
        hub.send(server, "party_switch", "game" to "bid", "token" to organizer)
        ravi.send(server, "party_leave"); assertEquals("left", people()["Ravi"]) // the running game keeps the seat
        hub.send(server, "party_switch", "game" to "trivia", "token" to organizer)
        assertEquals(setOf("Hemanth", "Maya"), people().keys)
        server.handlePartyDisconnect(hub.socket); assertEquals("offline", people()["Hemanth"])
    }
    @Test fun aRoundCountsAsInProgressOnlyAfterItStarts() {
        val server = LocalPartyServer(openAsset = TriviaTestAssets::open)
        val hub = Connection(); val maya = Connection(); hub.send(server, "party_create")
        val code = hub.latest("party_created").getString("code"); val organizer = hub.latest("party_created").getString("token")
        maya.send(server, "party_join", "code" to code, "name" to "Maya"); val token = maya.latest("party_joined").getString("token")
        hub.send(server, "party_switch", "game" to "bid", "token" to organizer)
        val desk = Connection(); val player = Connection()
        desk.send(server, "create", "partyToken" to organizer, "partyRound" to 1); player.send(server, "join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
        fun flags() = hub.latest("party_state").let { it.getBoolean("inProgress") to it.getBoolean("finished") }
        assertEquals(false to false, flags())
        desk.send(server, "start"); assertEquals(true to false, flags())
        desk.send(server, "movies"); desk.send(server, "results", "final" to true); assertEquals(false to true, flags())
    }
}
