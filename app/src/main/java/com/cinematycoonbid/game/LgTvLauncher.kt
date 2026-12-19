package com.cinematycoonbid.game

import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import org.json.JSONArray
import java.net.URI
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** Legacy webOS LAN control. Newer TVs may require secure transport or reject this protocol. */
internal object LgTvLauncher {
    fun launch(address: String, url: String): String {
        require(address.matches(Regex("[0-9.]{7,15}")))
        val done = CountDownLatch(1)
        val result = AtomicReference("TV did not respond. Use the browser link.")
        val client = object : WebSocketClient(URI("ws://$address:3000")) {
            override fun onOpen(handshake: ServerHandshake?) {
                val manifest = JSONObject().put("manifestVersion", 1)
                    .put("appVersion", "1.0")
                    .put("permissions", JSONArray().put("LAUNCH").put("LAUNCH_WEBAPP"))
                send(JSONObject().put("id", "register").put("type", "register")
                    .put("payload", JSONObject().put("pairingType", "PROMPT")
                        .put("manifest", manifest)).toString())
            }
            override fun onMessage(message: String?) {
                try {
                    val response = JSONObject(message ?: return)
                    when {
                        response.optString("type") == "registered" -> send(
                            JSONObject().put("id", "open").put("type", "request")
                                .put("uri", "ssap://system.launcher/open")
                                .put("payload", JSONObject().put("target", url)).toString())
                        response.optString("type") == "error" -> {
                            result.set("TV rejected pairing or launch. Use the browser link.")
                            done.countDown()
                        }
                        response.optString("id") == "open" && response.optString("type") == "response" -> {
                            result.set(if (response.optJSONObject("payload")?.optBoolean("returnValue") == true)
                                "TV accepted launch. Check the television." else "TV could not open the game. Use the browser link.")
                            done.countDown()
                        }
                    }
                } catch (_: Exception) { result.set("Unexpected TV response."); done.countDown() }
            }
            override fun onClose(code: Int, reason: String?, remote: Boolean) { done.countDown() }
            override fun onError(ex: Exception?) { done.countDown() }
        }
        try {
            client.connect()
            done.await(35, TimeUnit.SECONDS)
        } finally { client.close() }
        return result.get()
    }
}
