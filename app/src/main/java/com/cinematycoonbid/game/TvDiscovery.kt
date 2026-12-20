package com.cinematycoonbid.game

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import org.json.JSONArray
import org.json.JSONObject

/** Discovery only: an SSDP response does not establish remote-launch capability. */
internal object TvDiscovery {
    private val targets = listOf(
        "ssdp:all", "urn:schemas-upnp-org:device:MediaRenderer:1",
        "urn:dial-multiscreen-org:service:dial:1", "roku:ecp"
    )

    internal fun parseResponse(response: String, ip: String): JSONObject? {
        if (!response.startsWith("HTTP/1.1 200", ignoreCase = true)) return null
        val headers = response.lineSequence().mapNotNull { line ->
            val colon = line.indexOf(':')
            if (colon <= 0) null else line.substring(0, colon).trim().lowercase(java.util.Locale.ROOT) to line.substring(colon + 1).trim()
        }.toMap()
        val signature = listOf(headers["server"], headers["st"], headers["usn"]).joinToString(" ").lowercase(java.util.Locale.ROOT)
        val platform = when {
            "webos" in signature || "netcast" in signature || "lge" in signature -> "lg"
            "samsung" in signature -> "samsung"
            "roku" in signature -> "roku"
            "firetv" in signature || "fire tv" in signature -> "firetv"
            "googlecast" in signature || "chromecast" in signature -> "googlecast"
            "mediarenderer" in signature || "dial" in signature -> "unknown"
            else -> return null
        }
        return JSONObject().put("address", ip)
            .put("description", headers["server"].orEmpty().take(160))
            .put("platform", platform).put("remoteLaunchVerified", false)
    }

    fun scan(): JSONArray {
        val devices = linkedMapOf<String, JSONObject>()
        DatagramSocket().use { socket ->
            socket.soTimeout = 350
            val destination = InetAddress.getByName("239.255.255.250")
            // Some receivers answer only a targeted request, not ssdp:all.
            for (target in targets) {
                val request = ("M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 2\r\nST: $target\r\n\r\n").toByteArray(Charsets.US_ASCII)
                socket.send(DatagramPacket(request, request.size, destination, 1900))
            }
            val deadline = android.os.SystemClock.elapsedRealtime() + 3500
            while (android.os.SystemClock.elapsedRealtime() < deadline && devices.size < 64) {
                val packet = DatagramPacket(ByteArray(8192), 8192)
                try { socket.receive(packet) } catch (_: SocketTimeoutException) { continue }
                val ip = packet.address.hostAddress ?: continue
                val candidate = parseResponse(String(packet.data, packet.offset, packet.length, Charsets.UTF_8), ip) ?: continue
                val existing = devices[ip]
                if (existing == null || (existing.optString("platform") == "unknown" && candidate.optString("platform") != "unknown")) devices[ip] = candidate
            }
        }
        return JSONArray().apply { devices.values.forEach { put(it) } }
    }
}
