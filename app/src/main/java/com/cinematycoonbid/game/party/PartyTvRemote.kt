package com.cinematycoonbid.game

import org.java_websocket.WebSocket
import org.json.JSONObject

/**
 * Host controls on a TV in a Wi-Fi party. The TV shows a number, the host phone allows it, and then this class passes the
 * TV's button presses to the host page. The rules are the same as in online-party/tv-remote.mjs.
 */
internal class PartyTvRemote(private val random: (Int) -> Int, private val send: (WebSocket?, JSONObject) -> Unit) {
    private val keys = mutableMapOf<WebSocket, String>()
    private val asks = mutableMapOf<WebSocket, Int>()
    private val approved = linkedSetOf<String>()
    private var panel: JSONObject? = null

    val active get() = approved.isNotEmpty()
    private fun allowed(c: WebSocket) = keys[c]?.let { it in approved } == true
    private fun control(c: WebSocket, on: Boolean, denied: Boolean = false) = send(c, JSONObject().put("type", "party_tv_control").put("on", on).put("denied", denied)
        .put("panel", panel?.takeIf { on } ?: JSONObject.NULL))
    private fun plain(value: JSONObject?, limit: Int) = value?.takeIf { it.toString().length <= limit } ?: throw IllegalArgumentException("Invalid TV message")

    fun clear() { keys.clear(); asks.clear(); approved.clear(); panel = null }
    fun drop(c: WebSocket) { keys.remove(c); asks.remove(c) }
    /** Called for every TV that starts watching. A TV that was allowed before keeps its controls after a reload. */
    fun watch(c: WebSocket, key: String) {
        if (Regex("[A-Za-z0-9-]{16,64}").matches(key)) keys[c] = key
        if (allowed(c)) control(c, true)
    }
    fun ask(c: WebSocket, hosts: List<WebSocket>) {
        requireNotNull(keys[c]) { "Open the TV page again" }
        if (allowed(c)) { control(c, true); return }
        check(hosts.isNotEmpty()) { "The host phone is not connected right now" }
        var number = asks[c] ?: (10 + random(90))
        while (asks.any { it.key != c && it.value == number }) number = 10 + (number - 9) % 90
        asks[c] = number
        send(c, JSONObject().put("type", "party_tv_number").put("number", number))
        hosts.forEach { send(it, JSONObject().put("type", "party_tv_request").put("number", number)) }
    }
    /** Without a number, the host takes the controls away from every TV. */
    fun answer(m: JSONObject, tvs: Collection<WebSocket>) {
        if (!m.has("number")) { approved.clear(); tvs.forEach { control(it, false) }; return }
        val c = asks.entries.firstOrNull { it.value == m.optInt("number") }?.key ?: error("That TV stopped asking")
        val key = keys.getValue(c); val allow = m.optBoolean("allow")
        asks.remove(c)
        if (allow) { approved.remove(key); approved.add(key); while (approved.size > 5) approved.remove(approved.first()) }
        control(c, allow, !allow)
    }
    fun show(next: JSONObject?, tvs: Collection<WebSocket>) {
        panel = plain(next, 7000)
        tvs.filter(::allowed).forEach { send(it, JSONObject().put("type", "party_panel").put("panel", panel)) }
    }
    fun press(c: WebSocket, action: JSONObject?, hosts: List<WebSocket>) {
        check(allowed(c)) { "Ask the host phone to allow this TV first" }
        val checked = plain(action, 400)
        check(hosts.isNotEmpty()) { "The host phone is not connected right now" }
        send(hosts.last(), JSONObject().put("type", "party_remote").put("action", checked))
    }
}
