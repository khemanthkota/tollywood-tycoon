package com.cinematycoonbid.game

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Exercises the production HTTP and WebSocket stack, not a mock of the protocol. */
class UniversalPartySocketTest {
    private class Client : WebSocketClient(URI("ws://127.0.0.1:3000")) {
        private val inbox = LinkedBlockingQueue<JSONObject>()
        override fun onOpen(handshake: ServerHandshake) {}
        override fun onClose(code: Int, reason: String, remote: Boolean) {}
        override fun onError(ex: Exception) {
            inbox.offer(JSONObject().put("type", "socket_error").put("message", ex.toString()))
        }
        override fun onMessage(message: String) { inbox.offer(JSONObject(message)) }
        fun request(type: String, vararg fields: Pair<String, Any>) {
            send(JSONObject().put("type", type).apply { fields.forEach { (key, value) -> put(key, value) } }.toString())
        }
        fun await(type: String, predicate: (JSONObject) -> Boolean = { true }): JSONObject {
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12)
            while (true) {
                val remaining = deadline - System.nanoTime()
                check(remaining > 0) { "Timed out waiting for $type" }
                val message = checkNotNull(inbox.poll(remaining, TimeUnit.NANOSECONDS)) { "Timed out waiting for $type" }
                check(message.optString("type") != "socket_error") { message.toString() }
                if (message.optString("type") == type && predicate(message)) return message
                check(message.optString("type") != "error") { "Server rejected request while waiting for $type: " + message.optString("message") }
            }
        }
    }

    private fun http(path: String, expected: Int = 200): String {
        val connection = URL("http://127.0.0.1:8080$path").openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            assertEquals(expected, connection.responseCode)
            (if (expected >= 400) connection.errorStream else connection.inputStream).bufferedReader().use { it.readText() }
        } finally { connection.disconnect() }
    }

    @Test(timeout = 60_000) fun partyCanRestartAndRecoversAfterTheConnectionWasBusy() {
        fun tickers() = Thread.getAllStackTraces().keys.count { it.name == "cinema-party-timer" }
        val server = LocalPartyServer(openAsset = TriviaTestAssets::open)
        fun works() {
            val client = Client()
            try {
                assertTrue("WebSocket connection", client.connectBlocking(5, TimeUnit.SECONDS))
                assertTrue("The game timer must run during a party", tickers() >= 1)
                client.request("party_create")
                assertEquals(6, client.await("party_created").getString("code").length)
                assertTrue(http("/tv-discovery.json").contains("\"party\""))
            } finally { client.closeBlocking() }
        }
        try {
            for (port in listOf(3000, 8080)) {
                java.net.ServerSocket(port).use {
                    val failure = runCatching { server.start() }.exceptionOrNull()
                    assertTrue("Port $port: ${failure?.message}", failure?.message.orEmpty().startsWith("Another copy of the game"))
                }
                server.start(); works(); server.stop()
            }
            repeat(3) { server.start(); works(); server.stop() }
            Thread.sleep(600)
            assertEquals("Timers left running", 0, tickers())
        } finally { server.stop() }
    }

    @Test(timeout = 60_000) fun guestWhoseAuctionPageOpensAfterStartStillPlays() {
        val server = LocalPartyServer(openAsset = TriviaTestAssets::open)
        val clients = List(5) { Client() }
        val (hub, guestHub, desk, hostGame, guestGame) = clients
        try {
            server.start()
            clients.forEach { assertTrue(it.connectBlocking(5, TimeUnit.SECONDS)) }
            hub.request("party_create", "hostName" to "Host")
            val party = hub.await("party_created")
            val code = party.getString("code"); val token = party.getString("token")
            guestHub.request("party_join", "code" to code, "name" to "Ravi")
            val guest = guestHub.await("party_joined")
            hub.request("party_switch", "game" to "bid", "token" to token)
            val round = hub.await("party_state") { it.getString("game") == "bid" }.getLong("round")
            desk.request("create", "partyToken" to token, "partyRound" to round); desk.await("created")
            hostGame.request("join", "code" to code, "partyRound" to round, "partyMemberToken" to party.getJSONObject("hostPlayer").getString("token")); hostGame.await("joined")
            desk.request("start")
            val players = desk.await("state") { it.getJSONObject("state").getString("phase") == "auction" }.getJSONObject("state").getJSONArray("players")
            assertEquals(listOf("Host", "Ravi"), (0 until players.length()).map { players.getJSONObject(it).getString("name") })
            guestGame.request("join", "code" to code, "partyRound" to round, "partyMemberToken" to guest.getString("token"))
            assertEquals(guest.getString("id"), guestGame.await("joined").getString("id"))
        } finally { clients.forEach { it.close() }; server.stop() }
    }

    @Test(timeout = 90_000) fun realSocketsShareOneRoomAndKeepTvReadOnlyAcrossAllGames() {
        val server = LocalPartyServer { filename ->
            if (filename.endsWith(".json")) TriviaTestAssets.open(filename)
            else "asset:$filename".byteInputStream()
        }
        val clients = mutableListOf<Client>()
        fun connect() = Client().also {
            clients.add(it)
            assertTrue("WebSocket connection", it.connectBlocking(5, TimeUnit.SECONDS))
        }
        try {
            server.start()
            val organizer = connect()
            organizer.request("party_create")
            val created = organizer.await("party_created")
            val code = created.getString("code")
            val key = created.getString("token")
            val player = connect()
            val rival = connect()
            player.request("party_join", "code" to code, "name" to "Maya")
            val joined = player.await("party_joined")
            val token = joined.getString("token")
            val memberId = joined.getString("id")
            rival.request("party_join", "code" to code, "name" to "Ravi")
            val rivalToken = rival.await("party_joined").getString("token")
            val tv = connect()
            tv.request("party_watch", "code" to code)
            tv.await("party_state") { it.getBoolean("tvConnected") && it.getJSONArray("members").length() == 2 }
            assertEquals("asset:party-modes.html", http("/party-modes.html?code=$code"))
            assertTrue(http("/party-join-qr.svg?code=$code").startsWith("<svg"))
            assertTrue(http("/tv-discovery.json").contains("cinema-party"))
            http("/unpublished-private.json", 404)

            // Reconnecting must retain identity and not add another lobby member.
            player.closeBlocking()
            val returned = connect()
            returned.request("party_join", "code" to code, "name" to joined.getString("name"), "token" to token)
            assertEquals(memberId, returned.await("party_joined").getString("id"))
            returned.request("party_switch", "game" to "bid", "token" to token)
            returned.await("error")
            tv.request("party_tv_switch", "game" to "bid")
            tv.await("error")

            fun switch(game: String, round: Int): Client {
                organizer.request("party_switch", "game" to game, "token" to key)
                tv.await("party_state") { it.getString("game") == game && it.getInt("round") == round && !it.getBoolean("ready") }
                return connect()
            }
            fun publicState(game: String): JSONObject {
                val state = tv.await("party_state") { it.getString("game") == game && it.getBoolean("ready") }
                val polled = http("/tv-state.json?mode=party&code=$code")
                assertEquals(game, JSONObject(polled).getString("game"))
                assertFalse(polled.contains(key))
                assertFalse(polled.contains(token))
                assertFalse(polled.contains(rivalToken))
                assertEquals(2, state.getJSONArray("members").length())
                return state.getJSONObject("display")
            }
            val bid = switch("bid", 1)
            bid.request("create", "partyToken" to key, "partyRound" to 1)
            assertEquals(code, bid.await("created").getString("code"))
            val bidder = connect()
            bidder.request("join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
            assertEquals(memberId, bidder.await("joined").getString("id"))
            publicState("bid")

            val trivia = switch("trivia", 2)
            trivia.request("trivia_create", "partyToken" to key, "partyRound" to 2,
                "industry" to "tollywood", "difficulty" to "expert")
            assertEquals(code, trivia.await("trivia_created").getString("code"))
            val answerer = connect()
            answerer.request("trivia_join", "code" to code, "partyRound" to 1, "partyMemberToken" to token)
            answerer.await("error")
            answerer.request("trivia_join", "code" to code, "partyRound" to 2, "partyMemberToken" to token)
            assertEquals(token, answerer.await("trivia_joined").getString("token"))
            assertFalse(publicState("trivia").has("yourAnswer"))

            val codewords = switch("codewords", 3)
            codewords.request("code_create", "partyToken" to key, "partyRound" to 3,
                "names" to JSONArray(List(25) { "Card ${it + 1}" }))
            assertEquals(code, codewords.await("code_created").getString("code"))
            val captain = connect()
            captain.request("code_join", "code" to code, "partyRound" to 3, "partyMemberToken" to token)
            assertEquals(token, captain.await("code_joined").getString("token"))
            assertTrue(publicState("codewords").getJSONArray("cards").getJSONObject(0).isNull("color"))
            organizer.request("party_end", "token" to key)
            tv.await("room_ended")
            http("/tv-state.json?mode=party&code=$code", 404)
        } finally {
            clients.forEach { runCatching { it.close() } }
            server.stop()
        }
    }
}
