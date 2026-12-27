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
    private var online: Runnable? = null
    fun stop() { online?.let(main::removeCallbacks); online = null; val old = watcher; watcher = null; old?.close() }
    /** [origin] is the online party server, or null for the party on this phone. */
    fun start(session: CastSession, mode: String, code: String, origin: String? = null) {
        require(mode in setOf("bid", "code", "trivia", "party") && code.matches(Regex("[0-9]{6}")))
        stop()
        val client = object : WebSocketClient(URI(if (origin == null) "ws://127.0.0.1:3000/ws" else origin.replaceFirst("http", "ws") + "/ws?code=" + code)) {
            override fun onOpen(handshake: ServerHandshake?) {
                send(JSONObject().put("type", when(mode) { "party" -> "party_watch"; "code" -> "code_watch"; "trivia" -> "trivia_watch"; else -> "watch" }).put("code", code).toString())
            }
            override fun onMessage(message: String?) {
                val state = runCatching { JSONObject(message ?: "") }.getOrNull() ?: return
                if (state.optString("type") !in setOf("state", "code_state", "trivia_state", "party_state", "room_ended", "error")) return
                main.post {
                    if (watcher === this && session.isConnected) session.sendMessage("urn:x-cast:com.cinematycoonbid.game", JSONObject().put("mode", mode).put("code", code).put("state", state).toString())
                    // The online party is over. Without this, the phone would ask for it again and again.
                    val over = state.optString("type") == "room_ended" || state.optString("message").contains("not found", ignoreCase = true)
                    if (watcher === this && origin != null && over) stop()
                }
            }
            override fun onClose(code: Int, reason: String?, remote: Boolean) {}
            override fun onError(ex: Exception?) {}
        }
        watcher = client
        client.connect()
        if (origin != null) keepOnline(client, session, mode, code, origin)
    }
    /** The internet can drop: ask twice a minute, and connect again if the line is gone. */
    private fun keepOnline(client: WebSocketClient, session: CastSession, mode: String, code: String, origin: String) {
        val check = object : Runnable {
            override fun run() {
                if (watcher !== client || online !== this) return
                if (client.isOpen) { client.send("ping"); main.postDelayed(this, 30_000) }
                else if (session.isConnected) start(session, mode, code, origin)
            }
        }
        online = check
        main.postDelayed(check, 15_000)
    }
}
