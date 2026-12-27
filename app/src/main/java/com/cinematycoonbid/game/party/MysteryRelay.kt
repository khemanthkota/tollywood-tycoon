package com.cinematycoonbid.game

import org.java_websocket.WebSocket
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cinema Mystery during a Wi-Fi party. The game itself runs in the host's own page (scripts/mystery/engine). This class only
 * decides who may speak and who may listen: an action carries the seat of the connection that sent it, a private view goes to
 * its own player, and TVs receive the public view. All calls hold the party server's lock.
 */
internal class MysteryRelay(private val send: (WebSocket?, JSONObject) -> Unit) {
    var room = ""; private set
    var host: WebSocket? = null; private set
    private val connections = linkedMapOf<WebSocket, String>()
    private val seats = linkedMapOf<String, String>()
    private var public: JSONObject? = null
    private var publicAt = 0L
    private val views = linkedMapOf<String, JSONObject>()
    /** The host page's own record. It holds every secret, so it is only ever sent back to the host page. */
    private var record: JSONObject? = null
    /** Actions that arrived while the host page was away. */
    private val waiting = ArrayDeque<JSONObject>()

    val inProgress get() = public?.optString("phase").let { it != null && it != "lobby" && it != "reveal" }
    val finished get() = public?.optString("phase") == "reveal"
    val winner get() = public?.optJSONObject("result")?.optString("winner").orEmpty()
    fun display(): JSONObject? = if (host == null) null else current()
    /** The clock in the public view is the time left when the host sent it. */
    private fun current(): JSONObject? = public?.let {
        if (it.isNull("left") || it.optBoolean("paused")) it
        else JSONObject(it.toString()).put("left", maxOf(0L, it.getLong("left") - (System.currentTimeMillis() - publicAt)))
    }
    fun holds(c: WebSocket) = c == host || c in connections

    fun open(c: WebSocket, code: String) {
        if (room != code) reset()
        room = code; host = c
        send(c, JSONObject().put("type", "mystery_created").put("code", code).put("relay", true).put("record", record ?: JSONObject.NULL)
            .put("seats", JSONArray(seats.map { JSONObject().put("id", it.key).put("name", it.value) })))
        while (waiting.isNotEmpty()) send(c, waiting.removeFirst())
    }
    fun join(c: WebSocket, id: String, name: String) {
        check(room.isNotEmpty()) { "Room not found" }
        connections.entries.removeAll { it.value == id }
        connections[c] = id
        send(c, JSONObject().put("type", "mystery_joined").put("id", id))
        if (seats.put(id, name) != name) tell(JSONObject().put("type", "mystery_seat").put("id", id).put("name", name))
        else if (public != null) deliver(c, id)
    }
    private fun tell(message: JSONObject) { if (host != null) send(host, message) else { if (waiting.size >= 200) waiting.removeFirst(); waiting.addLast(message) } }
    fun act(c: WebSocket, action: JSONObject?) {
        val id = connections[c] ?: error("Join as a player first")
        requireNotNull(action) { "Invalid action" }
        tell(JSONObject().put("type", "mystery_from").put("id", id).put("action", action))
    }
    /** Returns whether the TV picture changed. */
    fun publish(c: WebSocket, m: JSONObject): Boolean {
        check(c == host) { "Host only" }
        m.optJSONObject("record")?.let { record = it }
        val next = m.optJSONObject("public")
        next?.let { public = it; publicAt = System.currentTimeMillis() }
        m.optJSONObject("views")?.let { sent -> for (id in sent.keys()) if (id in seats) views[id] = sent.getJSONObject(id) }
        connections.forEach { (socket, id) -> if (next != null || m.optJSONObject("views")?.has(id) == true) deliver(socket, id) }
        return next != null
    }
    /** A refused action is explained to the player who sent it, and to nobody else. */
    fun refuse(c: WebSocket, m: JSONObject) {
        check(c == host) { "Host only" }
        val error = JSONObject().put("type", "error").put("message", m.optString("message").take(160))
        connections.forEach { (socket, id) -> if (id == m.optString("id")) send(socket, error) }
    }
    private fun deliver(c: WebSocket, id: String) = send(c, JSONObject().put("type", "mystery_state").put("public", current()).put("me", views[id] ?: JSONObject()))
    fun drop(c: WebSocket): Boolean {
        connections.remove(c)
        if (c != host) return false
        host = null; return true
    }
    fun end(message: JSONObject) { send(host, message); connections.keys.forEach { send(it, message) }; reset() }
    fun reset() { room = ""; host = null; connections.clear(); seats.clear(); public = null; views.clear(); record = null; waiting.clear() }

    /** Contains secrets. Only for the host phone's private storage. */
    fun save(): JSONObject = JSONObject().put("record", record ?: JSONObject.NULL).put("public", public ?: JSONObject.NULL).put("seats", JSONObject(seats.toMap())).put("views", JSONObject(views.toMap()))
    fun restore(code: String, saved: JSONObject) {
        reset(); room = code; record = saved.optJSONObject("record"); public = saved.optJSONObject("public"); publicAt = System.currentTimeMillis()
        saved.getJSONObject("seats").let { for (id in it.keys()) seats[id] = it.getString(id) }
        saved.getJSONObject("views").let { for (id in it.keys()) views[id] = it.getJSONObject(id) }
    }
}
