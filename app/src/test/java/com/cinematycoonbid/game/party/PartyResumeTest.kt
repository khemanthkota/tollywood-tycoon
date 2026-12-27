package com.cinematycoonbid.game

import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files
import org.java_websocket.WebSocket
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** The host app is lost in the middle of a game. A new server must continue from the saved party. */
class PartyResumeTest {
    private class Connection {
        var open = true
        val messages = mutableListOf<JSONObject>()
        val socket = Proxy.newProxyInstance(WebSocket::class.java.classLoader, arrayOf(WebSocket::class.java)) { value, call, args ->
            when (call.name) {
                "isOpen" -> open
                "hashCode" -> System.identityHashCode(value)
                "equals" -> value === args?.get(0)
                "send" -> messages.add(JSONObject(args[0].toString()))
                else -> null
            }
        } as WebSocket
        fun send(server: LocalPartyServer, type: String, vararg fields: Pair<String, Any>): Connection {
            server.handlePartyMessage(socket, JSONObject().put("type", type).apply { fields.forEach { (k, v) -> put(k, v) } })
            return this
        }
        fun latest(type: String) = messages.last { it.optString("type") == type }
        fun auction() = latest("state").getJSONObject("state")
    }
    private val folder: File = Files.createTempDirectory("party").toFile()
    private fun server() = LocalPartyServer(partySave = PartySaveStore.OnDisk(folder), openAsset = TriviaTestAssets::open)
    private lateinit var code: String
    private lateinit var organizer: String

    private fun host(server: LocalPartyServer): Connection {
        val hub = Connection().send(server, "party_create", "hostName" to "Host")
        code = hub.latest("party_created").getString("code"); organizer = hub.latest("party_created").getString("token")
        return hub
    }
    private fun guest(server: LocalPartyServer, name: String, token: String = "") =
        Connection().send(server, "party_join", "code" to code, "name" to name, "token" to token)
    private fun Connection.seat() = latest("party_joined").getString("token")
    /** The first server is dropped without a clean shutdown, as when Android ends the app. */
    private fun reopen(first: LocalPartyServer): LocalPartyServer {
        assertEquals(code, first.savedParty()!!.getString("code"))
        val next = server()
        assertEquals(organizer, next.resumeParty())
        return next
    }

    /** The host page is the referee of Cinema Mystery. The server passes messages on, and only to the right people. */
    @Test fun mysteryKeepsSecretsApartAndReturnsAfterTheAppWasLost() {
        val first = server(); val hub = host(first)
        val maya = guest(first, "Maya"); val ravi = guest(first, "Ravi").seat(); val mayaSeat = maya.seat(); val mayaId = maya.latest("party_joined").getString("id")
        val tv = Connection().send(first, "party_watch", "code" to code)
        hub.send(first, "party_switch", "game" to "mystery", "token" to organizer)
        val desk = Connection().send(first, "mystery_create", "partyToken" to organizer, "partyRound" to 1)
        fun player(server: LocalPartyServer, token: String) = Connection().send(server, "mystery_join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
        val one = player(first, mayaSeat); val two = player(first, ravi)
        assertThrows(IllegalStateException::class.java) { player(first, "wrong") }
        assertThrows(IllegalStateException::class.java) { one.send(first, "mystery_push", "public" to JSONObject().put("phase", "reveal")) }
        assertThrows(IllegalArgumentException::class.java) { Connection().send(first, "mystery_create", "partyToken" to "wrong", "partyRound" to 1) }
        one.send(first, "mystery_act", "id" to "somebody else", "action" to JSONObject().put("do", "vote"))
        assertEquals("The seat comes from the connection, not from the message", mayaId, desk.latest("mystery_from").getString("id"))

        val public = JSONObject().put("type", "mystery_state").put("phase", "night").put("left", 60_000).put("paused", false).put("players", JSONArray())
        desk.send(first, "mystery_push", "public" to public, "views" to JSONObject().put(mayaId, JSONObject().put("role", "villain")), "record" to JSONObject().put("state", "SECRET").put("at", 1))
        assertEquals("villain", one.latest("mystery_state").getJSONObject("me").getString("role"))
        assertEquals(0, two.latest("mystery_state").getJSONObject("me").length())
        for (other in listOf(two, tv, hub, maya)) assertFalse(other.messages.any { it.toString().contains("villain") || it.toString().contains("SECRET") })
        assertEquals("night", tv.latest("party_state").getJSONObject("display").getString("phase"))
        assertTrue(tv.latest("party_state").getBoolean("inProgress"))
        assertFalse(first.publicTvState("party", code).toString().contains("villain"))
        desk.send(first, "mystery_refuse", "id" to mayaId, "message" to "Too late")
        assertEquals("Too late", one.latest("error").getString("message")); assertFalse(two.messages.any { it.optString("type") == "error" })

        // The host page is gone for a moment: actions wait for it.
        first.handlePartyDisconnect(desk.socket)
        two.send(first, "mystery_act", "action" to JSONObject().put("do", "night"))
        val again = Connection().send(first, "mystery_create", "partyToken" to organizer, "partyRound" to 1)
        assertEquals("SECRET", again.latest("mystery_created").getJSONObject("record").getString("state")); assertEquals("night", again.latest("mystery_from").getJSONObject("action").getString("do"))

        val second = reopen(first)
        val back = Connection().send(second, "mystery_create", "partyToken" to organizer, "partyRound" to 1).latest("mystery_created")
        assertEquals("SECRET", back.getJSONObject("record").getString("state")); assertEquals(2, back.getJSONArray("seats").length())
        assertEquals("villain", player(second, mayaSeat).latest("mystery_state").getJSONObject("me").getString("role"))
        val newHub = Connection().send(second, "party_resume", "token" to organizer)
        newHub.send(second, "party_switch", "game" to "trivia", "token" to organizer)
        assertThrows(IllegalArgumentException::class.java) { player(second, mayaSeat) }
        second.stop()
    }

    /** The same rules as in online-party/party.test.mjs. */
    @Test fun aTvGetsHostControlsOnlyAfterTheHostAllowsItsNumber() {
        val first = server(); val hub = host(first); val ravi = guest(first, "Ravi"); val key = "tv-key-0123456789abcdef"
        val tv = Connection().send(first, "party_watch", "code" to code, "key" to key)
        val press = JSONObject().put("do", "switch").put("game", "trivia")
        assertThrows(IllegalStateException::class.java) { tv.send(first, "party_remote", "action" to press) }
        assertThrows(IllegalArgumentException::class.java) { ravi.send(first, "party_tv_ask") }
        tv.send(first, "party_tv_ask"); val number = tv.latest("party_tv_number").getInt("number")
        assertEquals(number, hub.latest("party_tv_request").getInt("number")); assertFalse(ravi.messages.any { it.optString("type") == "party_tv_request" })
        assertThrows(IllegalArgumentException::class.java) { ravi.send(first, "party_tv_allow", "number" to number, "allow" to true) }
        hub.send(first, "party_panel", "token" to organizer, "panel" to JSONObject().put("game", "lobby")); assertFalse(tv.messages.any { it.optString("type") == "party_panel" })
        hub.send(first, "party_tv_allow", "token" to organizer, "number" to number, "allow" to true)
        assertTrue(tv.latest("party_tv_control").getBoolean("on")); assertEquals("lobby", tv.latest("party_tv_control").getJSONObject("panel").getString("game")); assertTrue(hub.latest("party_state").getBoolean("tvControl"))
        tv.send(first, "party_remote", "action" to press); assertEquals("trivia", hub.latest("party_remote").getJSONObject("action").getString("game"))
        assertThrows(IllegalArgumentException::class.java) { tv.send(first, "party_remote", "action" to JSONObject().put("do", "x".repeat(500))) }
        first.handlePartyDisconnect(tv.socket); val again = Connection().send(first, "party_watch", "code" to code, "key" to key); assertTrue(again.latest("party_tv_control").getBoolean("on"))
        hub.send(first, "party_tv_allow", "token" to organizer, "allow" to false); assertFalse(again.latest("party_tv_control").getBoolean("on"))
        assertThrows(IllegalStateException::class.java) { again.send(first, "party_remote", "action" to press) }
    }

    @Test fun someoneNewCanJoinAnAuctionThatIsRunning() {
        val first = server(); val hub = host(first); hub.send(first, "party_switch", "game" to "bid", "token" to organizer)
        val desk = Connection().send(first, "create", "partyToken" to organizer, "partyRound" to 1, "mode" to "auto")
        fun player(token: String) = Connection().send(first, "join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
        player(hub.latest("party_created").getJSONObject("hostPlayer").getString("token")); desk.send(first, "start")
        val late = player(guest(first, "Late").seat()).auction().getJSONArray("players")
        assertEquals(2, late.length()); assertEquals(late.getJSONObject(0).get("budget"), late.getJSONObject(1).get("budget"))
        desk.send(first, "movies"); val tooLate = guest(first, "TooLate").seat()
        assertThrows(IllegalStateException::class.java) { player(tooLate) }
    }

    @Test fun mysteryStoriesOfTheAppAreComplete() {
        val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
        val stories = JSONObject(MysteryStories.bundle { File(assets, it).inputStream() }).getJSONArray("stories")
        assertTrue(stories.length() >= 1)
        for (i in 0 until stories.length()) assertEquals(10, stories.getJSONObject(i).getJSONArray("scenarios").length())
    }

    @Test fun auctionKeepsBudgetsContractsBidsAndSeats() {
        val first = server(); val hub = host(first)
        val maya = guest(first, "Maya").seat(); val ravi = guest(first, "Ravi").seat()
        hub.send(first, "party_switch", "game" to "bid", "token" to organizer)
        val desk = Connection().send(first, "create", "partyToken" to organizer, "partyRound" to 1, "mode" to "auto")
        fun player(server: LocalPartyServer, token: String) = Connection().send(server, "join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
        val hostSeat = hub.latest("party_created").getJSONObject("hostPlayer").getString("token")
        player(first, hostSeat); val m = player(first, maya); player(first, ravi)
        desk.send(first, "start").send(first, "lot", "kind" to "actor", "name" to "Lead", "rating" to 97, "traits" to "action")
        m.send(first, "bid", "amount" to 1); desk.send(first, "close")
        desk.send(first, "lot", "kind" to "director", "name" to "Boss"); m.send(first, "bid", "amount" to 1)

        val next = reopen(first)
        try {
            assertFalse(next.savedParty().toString().contains(organizer))
            val back = player(next, maya)
            val state = back.auction()
            assertEquals("Boss", state.getJSONObject("lot").getString("name"))
            assertEquals("Maya", state.getJSONObject("high").getString("name"))
            assertFalse(state.getBoolean("hostConnected"))
            val me = (0 until 3).map { state.getJSONArray("players").getJSONObject(it) }.first { it.getString("name") == "Maya" }
            assertEquals(99, me.getInt("budget"))
            assertEquals("Lead", me.getJSONArray("contracts").getJSONObject(0).getString("name"))
            assertThrows(IllegalStateException::class.java) { player(next, ravi).send(next, "bid", "amount" to 2) } // waits for the host
            val newDesk = Connection().send(next, "create", "partyToken" to organizer, "partyRound" to 1)
            assertTrue(newDesk.auction().getLong("remainingMillis") >= 9_000)
            newDesk.send(next, "close")
            assertThrows(IllegalStateException::class.java) { newDesk.send(next, "lot", "kind" to "actor", "name" to "Lead") } // still sold
        } finally { next.stop() }
    }

    @Test fun aPausedThreeCallAuctionComesBackWithItsStarsAndClock() {
        val first = server(); val hub = host(first); val maya = guest(first, "Maya").seat()
        hub.send(first, "party_switch", "game" to "bid", "token" to organizer)
        val desk = Connection().send(first, "create", "partyToken" to organizer, "partyRound" to 1, "mode" to "calls", "seconds" to 20)
        fun player(server: LocalPartyServer, token: String) = Connection().send(server, "join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
        player(first, hub.latest("party_created").getJSONObject("hostPlayer").getString("token")); val m = player(first, maya)
        desk.send(first, "start", "industry" to "bollywood", "poolTotal" to 18)
            .send(first, "lot", "kind" to "actor", "name" to "Lead", "rating" to 97, "traits" to "action", "films" to "One · Two")
        m.send(first, "bid", "amount" to 3)
        assertThrows(IllegalStateException::class.java) { desk.send(first, "close", "pass" to true) } // a bid beats a late pass
        assertThrows(IllegalStateException::class.java) { m.send(first, "pause", "paused" to true) } // host only
        desk.send(first, "pause", "paused" to true)

        val next = reopen(first)
        try {
            val state = Connection().send(next, "create", "partyToken" to organizer, "partyRound" to 1).auction()
            assertTrue(state.getBoolean("paused")); assertEquals(0, state.getInt("call")); assertEquals(20, state.getInt("callSeconds"))
            assertEquals("bollywood", state.getString("industry")); assertEquals(18, state.getInt("poolTotal")); assertEquals(1, state.getInt("revealed"))
            assertEquals(3, state.getJSONObject("high").getInt("amount")); assertEquals("One · Two", state.getJSONObject("lot").getString("films"))
            assertFalse(state.getJSONObject("lot").has("rating")) // ratings stay on the host
        } finally { next.stop() }
    }

    @Test fun triviaKeepsScoresAndStopsTheClockUntilTheHostIsBack() {
        val first = server(); val hub = host(first); val maya = guest(first, "Maya").seat()
        hub.send(first, "party_switch", "game" to "trivia", "token" to organizer)
        val desk = Connection().send(first, "trivia_create", "partyToken" to organizer, "partyRound" to 1, "industry" to "tollywood", "difficulty" to "hard")
        fun player(server: LocalPartyServer, token: String) = Connection().send(server, "trivia_join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
        val m = player(first, maya); desk.send(first, "trivia_next")
        val question = desk.latest("trivia_state").getString("question")
        m.send(first, "trivia_answer", "answer" to 0, "index" to 0); desk.send(first, "trivia_reveal")
        val correct = desk.latest("trivia_state").getInt("correct"); val points = if (correct == 0) 100 else 0
        desk.send(first, "trivia_next")
        val second = desk.latest("trivia_state").getString("question"); assertNotEquals(question, second)

        val next = reopen(first)
        try {
            assertThrows(IllegalStateException::class.java) { player(next, maya) } // the host page is not back yet
            val newDesk = Connection().send(next, "trivia_create", "partyToken" to organizer, "partyRound" to 1)
            val state = newDesk.latest("trivia_state")
            assertEquals(second, state.getString("question")); assertEquals(1, state.getInt("index"))
            assertEquals(points, state.getJSONArray("players").getJSONObject(0).getInt("score"))
            assertTrue(state.getLong("remainingMs") >= 14_000)
            val back = player(next, maya).send(next, "trivia_answer", "answer" to correct, "index" to 1)
            assertEquals(1, back.latest("trivia_state").getJSONArray("players").length())
        } finally { next.stop() }
    }

    @Test fun codewordsKeepsTheBoardTeamsAndSecrets() {
        val first = server(); val hub = host(first); val maya = guest(first, "Maya").seat(); val ravi = guest(first, "Ravi").seat()
        hub.send(first, "party_switch", "game" to "codewords", "token" to organizer)
        val desk = Connection().send(first, "code_create", "partyToken" to organizer, "partyRound" to 1, "names" to JSONArray((1..25).map { "Word $it" }))
        fun player(server: LocalPartyServer, token: String) = Connection().send(server, "code_join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
        val captain = player(first, maya); player(first, ravi)
        captain.send(first, "code_clue", "clue" to "Epic", "count" to 2)
        desk.send(first, "code_guess", "index" to 3)
        val before = captain.latest("code_state")

        val next = reopen(first)
        try {
            val newDesk = Connection().send(next, "code_create", "partyToken" to organizer, "partyRound" to 1)
            val after = player(next, maya).latest("code_state")
            listOf("cards", "turn", "clue", "winner", "revealSeq").forEach { assertEquals(it, before.get(it).toString(), after.get(it).toString()) }
            val open = newDesk.latest("code_state").getJSONArray("cards")
            assertEquals(1, (0 until 25).count { !open.getJSONObject(it).isNull("color") }) // the host still sees no secrets
        } finally { next.stop() }
    }

    @Test fun aGuestWithANewAddressTakesBackOnlyAnEmptySeat() {
        val first = server(); host(first); val maya = guest(first, "Maya")
        assertThrows(IllegalArgumentException::class.java) { guest(first, "maya") } // Maya is connected
        assertThrows(IllegalArgumentException::class.java) { guest(first, "Host") } // the organizer's seat is never given away
        maya.open = false; first.handlePartyDisconnect(maya.socket)
        assertEquals(maya.seat(), guest(first, "maya").seat())
    }

    @Test fun endedOldAndDamagedPartiesAreNotOffered() {
        val first = server(); val hub = host(first)
        hub.send(first, "party_end", "token" to organizer)
        assertNull(first.savedParty()); assertNull(server().savedParty())
        host(first); assertNotNull(first.savedParty())
        val file = File(folder, "party.json"); val saved = JSONObject(file.readText())
        file.writeText(saved.put("savedAt", System.currentTimeMillis() - 13 * 60 * 60 * 1000L).toString())
        assertNull(server().savedParty()); assertFalse(file.exists())
        file.writeText("{\"version\":1,"); assertNull(server().savedParty())
        file.writeText(JSONObject().put("version", 1).put("savedAt", System.currentTimeMillis()).put("party", JSONObject()).toString())
        assertThrows(IllegalStateException::class.java) { server().resumeParty() }
        assertFalse(file.exists())
    }
}
