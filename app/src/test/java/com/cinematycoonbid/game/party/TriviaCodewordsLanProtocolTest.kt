package com.cinematycoonbid.game

import java.lang.reflect.Proxy
import org.java_websocket.WebSocket
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TriviaCodewordsLanProtocolTest {
    private class Connection {
        private val received = mutableListOf<JSONObject>()
        val socket = Proxy.newProxyInstance(WebSocket::class.java.classLoader, arrayOf(WebSocket::class.java)) { value, call, args ->
            when (call.name) {
                "isOpen" -> true
                "hashCode" -> System.identityHashCode(value)
                "equals" -> value === args?.get(0)
                "send" -> received.add(JSONObject(args[0].toString()))
                else -> null
            }
        } as WebSocket

        fun latest(type: String): JSONObject = received.last { it.optString("type") == type }

        fun send(server: LocalPartyServer, type: String, vararg fields: Pair<String, Any>) {
            val message = JSONObject().put("type", type)
            fields.forEach { (key, value) -> message.put(key, value) }
            server.handlePartyMessage(socket, message)
        }
    }

    @Test
    fun codewordsUsesPrivateReconnectCredentialsAndGatesTeamActions() {
        val server = LocalPartyServer { error("Codewords does not need an asset") }
        val host = Connection()
        val captain = Connection()
        val viewer = Connection()
        val returning = Connection()
        val guest = Connection()
        host.send(server, "code_create", "autoAssign" to false, "names" to JSONArray(List(25) { "Card ${it + 1}" }))
        val room = host.latest("code_created").getString("code")
        captain.send(server, "code_join", "code" to room, "name" to "Captain")
        guest.send(server, "code_join", "code" to room, "name" to "Guest")
        val privateToken = captain.latest("code_joined").getString("token")
        val memberId = host.latest("code_state").getJSONArray("members").getJSONObject(0).getString("id")
        assertNotEquals(memberId, privateToken)
        viewer.send(server, "code_watch", "code" to room)
        val public = viewer.latest("code_state")
        assertFalse(public.toString().contains(privateToken))
        assertTrue(public.getJSONArray("cards").getJSONObject(0).isNull("color"))
        val compatibility = server.publicTvState("code", room)!!
        assertTrue(compatibility.getJSONArray("cards").getJSONObject(0).isNull("color"))
        assertFalse(compatibility.toString().contains(privateToken))
        org.junit.Assert.assertNull(server.publicTvState("trivia", room))
        assertThrows(IllegalStateException::class.java) {
            guest.send(server, "code_guess", "index" to 0, "turn" to "red", "revealSeq" to 0)
        }

        host.send(server, "code_assign", "id" to memberId, "role" to "redCaptain")
        assertEquals(privateToken, captain.latest("code_joined").getString("token"))
        assertFalse(captain.latest("code_state").getJSONArray("cards").getJSONObject(0).isNull("color"))
        assertThrows(IllegalStateException::class.java) {
            returning.send(server, "code_join", "code" to room, "name" to "Captain", "token" to memberId)
        }
        returning.send(server, "code_join", "code" to room, "name" to "Captain", "token" to privateToken)
        assertEquals("redCaptain", returning.latest("code_joined").getString("role"))
        assertThrows(IllegalStateException::class.java) { captain.send(server, "code_end", "turn" to "red", "revealSeq" to 0) }
        returning.send(server, "code_end", "turn" to "red", "revealSeq" to 0)
        assertEquals("blue", viewer.latest("code_state").getString("turn"))
    }

    @Test
    fun bothCaptainsSeeRedAndBlueSelectionsWithoutExposingUnselectedColors() {
        val server = LocalPartyServer { error("No asset needed") }
        val host = Connection()
        val redCaptain = Connection()
        val blueCaptain = Connection()
        val red = Connection()
        val blue = Connection()
        val viewer = Connection()
        host.send(server, "code_create", "autoAssign" to false, "names" to JSONArray(List(25) { "Card ${it + 1}" }))
        val room = host.latest("code_created").getString("code")
        listOf(redCaptain to "redCaptain", blueCaptain to "blueCaptain", red to "red", blue to "blue").forEach { (connection, role) ->
            connection.send(server, "code_join", "code" to room, "name" to role)
            val members = host.latest("code_state").getJSONArray("members")
            val id = (0 until members.length()).map { members.getJSONObject(it) }.first { it.getString("name") == role }.getString("id")
            host.send(server, "code_assign", "id" to id, "role" to role)
        }
        viewer.send(server, "code_watch", "code" to room)
        val key = redCaptain.latest("code_state").getJSONArray("cards")
        val redIndex = (0 until 25).first { key.getJSONObject(it).getString("color") == "red" }
        val blueIndex = (0 until 25).first { key.getJSONObject(it).getString("color") == "blue" }
        val blackIndex = (0 until 25).first { key.getJSONObject(it).getString("color") == "assassin" }
        red.send(server, "code_guess", "index" to redIndex, "turn" to "red", "revealSeq" to 0)
        redCaptain.send(server, "code_end", "turn" to "red", "revealSeq" to 1)
        blue.send(server, "code_guess", "index" to blueIndex, "turn" to "blue", "revealSeq" to 1)
        listOf(redCaptain, blueCaptain, red, blue, viewer).forEach { connection ->
            val board = connection.latest("code_state").getJSONArray("cards")
            assertTrue(board.getJSONObject(redIndex).getBoolean("open"))
            assertTrue(board.getJSONObject(blueIndex).getBoolean("open"))
            assertFalse(board.getJSONObject(blackIndex).getBoolean("open"))
            if (connection == redCaptain || connection == blueCaptain) {
                assertEquals("assassin", board.getJSONObject(blackIndex).getString("color"))
            } else {
                assertTrue(board.getJSONObject(blackIndex).isNull("color"))
            }
        }
    }

    @Test
    fun triviaRejectsStaleSubmissionsAndKeepsExactlyOneScoreAfterRejoin() {
        val history = TriviaHistoryStore.InMemory()
        val server = LocalPartyServer(history, openAsset = TriviaTestAssets::open)
        val host = Connection()
        val player = Connection()
        val tv = Connection()
        val returning = Connection()

        host.send(server, "trivia_create", "industry" to "tollywood", "difficulty" to "expert")
        val room = host.latest("trivia_created").getString("code")
        player.send(server, "trivia_join", "code" to room, "name" to "Player")
        val token = player.latest("trivia_joined").getString("token")
        tv.send(server, "trivia_watch", "code" to room)
        host.send(server, "trivia_next")
        val question = player.latest("trivia_state")
        assertTrue(question.isNull("correct"))
        assertTrue(question.getLong("remainingMs") > 0)
        assertFalse(tv.latest("trivia_state").toString().contains(token))
        val compatibility = server.publicTvState("trivia", room)!!
        assertTrue(compatibility.isNull("correct"))
        assertFalse(compatibility.toString().contains(token))
        assertFalse(compatibility.has("yourAnswer"))
        val options = question.getJSONArray("options")
        val correct = (0 until options.length()).first { options.getString(it).startsWith("Arun") }
        assertThrows(IllegalStateException::class.java) {
            player.send(server, "trivia_answer", "answer" to correct, "index" to 1)
        }
        player.send(server, "trivia_answer", "answer" to correct, "index" to 0)
        assertThrows(IllegalStateException::class.java) {
            player.send(server, "trivia_answer", "answer" to correct, "index" to 0)
        }
        host.send(server, "trivia_reveal")
        assertThrows(IllegalStateException::class.java) { host.send(server, "trivia_reveal") }
        returning.send(server, "trivia_join", "code" to room, "name" to "Player", "token" to token)
        val resumed = returning.latest("trivia_state")
        assertEquals(correct, resumed.getInt("yourAnswer"))
        assertEquals(100, resumed.getJSONArray("players").getJSONObject(0).getInt("score"))
        // Host, player and TV all received the same question, option order and category.
        for (field in listOf("question", "options", "category", "index")) {
            assertEquals(question.get(field).toString(), tv.latest("trivia_state").get(field).toString())
            assertEquals(question.get(field).toString(), host.latest("trivia_state").get(field).toString())
        }
        assertEquals(10, history.load().seen.size)
    }
}
