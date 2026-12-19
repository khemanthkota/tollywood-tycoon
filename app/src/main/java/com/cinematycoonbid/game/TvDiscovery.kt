package com.cinematycoonbid.game

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import org.json.JSONArray
import org.json.JSONObject

/** Discovery only: an SSDP response does not establish remote-launch capability. */
internal object TvDiscovery {
    fun scan(): JSONArray {
        val devices = linkedMapOf<String, JSONObject>()
        DatagramSocket().use { socket ->
            socket.soTimeout = 350
            val request = ("M-SEARCH * HTTP/1.1\r\n" +
                "HOST: 239.255.255.250:1900\r\n" +
                "MAN: \"ssdp:discover\"\r\n" +
                "MX: 2\r\nST: ssdp:all\r\n\r\n").toByteArray(Charsets.US_ASCII)
            socket.send(DatagramPacket(request, request.size, InetAddress.getByName("239.255.255.250"), 1900))
            val deadline = android.os.SystemClock.elapsedRealtime() + 2500
            while (android.os.SystemClock.elapsedRealtime() < deadline && devices.size < 64) {
                val packet = DatagramPacket(ByteArray(8192), 8192)
                try { socket.receive(packet) } catch (_: SocketTimeoutException) { continue }
                val response = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                if (!response.startsWith("HTTP/1.1 200", ignoreCase = true)) continue
                val headers = response.lineSequence().mapNotNull { line ->
                    val colon = line.indexOf(':')
                    if (colon <= 0) null else line.substring(0, colon).trim().lowercase(java.util.Locale.ROOT) to line.substring(colon + 1).trim()
                }.toMap()
                val signature = listOf(headers["server"], headers["st"], headers["usn"]).joinToString(" ").lowercase(java.util.Locale.ROOT)
                if (listOf("mediarenderer", "webos", "netcast", "samsung", "dial", "roku", "firetv", "amazon", "lge").none { signature.contains(it) }) continue
                val ip = packet.address.hostAddress ?: continue
                val existing = devices[ip]
                val candidate = JSONObject().put("address", ip)
                    .put("description", headers["server"].orEmpty().take(160))
                    .put("platform", when {
                        "webos" in signature || "netcast" in signature || "lge" in signature -> "lg"
                        "samsung" in signature -> "samsung"
                        "roku" in signature -> "roku"
                        "firetv" in signature || "amazon" in signature -> "firetv"
                        else -> "unknown"
                    }).put("remoteLaunchVerified", false)
                if (existing == null || (existing.optString("platform") == "unknown" && candidate.optString("platform") != "unknown")) devices[ip] = candidate
            }
        }
        return JSONArray().apply { devices.values.forEach { put(it) } }
    }
}
