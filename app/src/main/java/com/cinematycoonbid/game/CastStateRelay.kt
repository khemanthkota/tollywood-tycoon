package com.cinematycoonbid.game

import android.os.Handler
import android.os.Looper
import com.google.android.gms.cast.framework.CastSession
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.URI

internal class CastStateRelay {
    private val main = Handler(Looper.getMainLooper())
    private var watcher: WebSocketClient? = null
    fun stop() { val old = watcher; watcher = null; old?.close() }
    fun start(session: CastSession, mode: String, code: String) {
        require(mode in setOf("bid", "code", "trivia", "party") && code.matches(Regex("[0-9]{6}")))
        stop()
        val client = object : WebSocketClient(URI("ws://127.0.0.1:3000/ws")) {
            override fun onOpen(handshake: ServerHandshake?) {
                send(JSONObject().put("type", when(mode) { "party" -> "party_watch"; "code" -> "code_watch"; "trivia" -> "trivia_watch"; else -> "watch" }).put("code", code).toString())
            }
            override fun onMessage(message: String?) {
                val state = runCatching { JSONObject(message ?: "") }.getOrNull() ?: return
                if (state.optString("type") !in setOf("state", "code_state", "trivia_state", "party_state", "room_ended", "error")) return
                main.post {
                    if (watcher === this && session.isConnected) session.sendMessage("urn:x-cast:com.cinematycoonbid.game", JSONObject().put("mode", mode).put("code", code).put("state", state).toString())
                }
            }
            override fun onClose(code: Int, reason: String?, remote: Boolean) {}
            override fun onError(ex: Exception?) {}
        }
        watcher = client
        client.connect()
    }
}

