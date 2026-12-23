package com.cinematycoonbid.game

import java.lang.reflect.Proxy
import org.java_websocket.WebSocket
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AuctionLanProtocolTest {
    private class Connection {
        val received = mutableListOf<JSONObject>()
        val socket = Proxy.newProxyInstance(WebSocket::class.java.classLoader, arrayOf(WebSocket::class.java)) { proxy, call, args ->
            when (call.name) {
                "isOpen" -> true
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.get(0)
                "send" -> received.add(JSONObject(args[0].toString()))
                else -> null
            }
        } as WebSocket

        fun state(): JSONObject = received.last().getJSONObject("state")
    }

    @Test
    fun auctionRejectsStaleBidsAndResumesOnlyWithPrivateTokens() {
        val server = LocalPartyServer { error("Auction protocol does not read assets") }
        val host = Connection()
        val player = Connection()
        val rival = Connection()
        val tv = Connection()
        val guest = Connection()
        fun send(connection: Connection, type: String, vararg fields: Pair<String, Any>) {
            val message = JSONObject().put("type", type)
            fields.forEach { (key, value) -> message.put(key, value) }
            server.handleAuctionMessage(connection.socket, message)
        }
        fun rejected(request: () -> Unit) {
            assertThrows(IllegalStateException::class.java) { request() }
        }

        send(host, "create")
        val room = host.received.first().getString("code")
        val hostToken = host.received.first().getString("token")
        rejected { send(host, "movies") }
        send(player, "join", "code" to room, "name" to "Player")
        send(rival, "join", "code" to room, "name" to "Rival")
        val joined = player.received.first()
        send(tv, "watch", "code" to room)
        val compatibility = server.publicTvState("bid", room)!!
        assertEquals("state", compatibility.getString("type"))
        org.junit.Assert.assertFalse(compatibility.toString().contains(hostToken))
        org.junit.Assert.assertFalse(compatibility.toString().contains(joined.getString("token")))
        org.junit.Assert.assertNull(server.publicTvState("bid", "invalid"))
        rejected { send(tv, "start") }
        send(host, "tv_control", "enabled" to true)
        send(tv, "start")
        rejected { send(guest, "join", "code" to room) }
        rejected { send(guest, "join", "code" to room, "token" to joined.getString("id")) }

        send(host, "lot", "kind" to "actor", "name" to "Lead", "rating" to 97, "traits" to "action")
        listOf(host, player, tv).forEach { org.junit.Assert.assertFalse(it.received.last().toString().contains("rating")) }
        val lot = host.state().getJSONObject("lot").getString("id")
        send(player, "bid", "lotId" to lot, "amount" to 1)
        rejected { send(player, "bid", "lotId" to lot, "amount" to 2) }
        rejected { send(rival, "bid", "lotId" to lot, "amount" to 1) }
        send(rival, "bid", "lotId" to lot, "amount" to 2)

        send(guest, "join", "code" to room, "token" to joined.getString("token"))
        assertEquals(joined.getString("id"), guest.received.first().getString("id"))

        val returnedHost = Connection()
        rejected { send(returnedHost, "resume_host", "code" to room, "token" to room) }
        send(returnedHost, "resume_host", "code" to room, "token" to hostToken)
        rejected { send(host, "close") }
        repeat(2) { send(returnedHost, "close") }
        val settled = returnedHost.state()
        assertEquals(1, settled.getJSONArray("history").length())
        assertEquals(98, settled.getJSONArray("players").getJSONObject(1).getInt("budget"))
        send(returnedHost, "movies")
        assertEquals("movies", returnedHost.state().getString("phase"))
        // Nobody can make a movie here. The host can still finish the game.
        rejected { send(returnedHost, "results") }
        send(returnedHost, "results", "final" to true)
        val results = returnedHost.state().getJSONArray("results")
        assertEquals("Rival", results.getJSONObject(1).getString("name"))
        assertEquals(-2.0, results.getJSONObject(1).getDouble("profit"), 0.0)
    }
}
