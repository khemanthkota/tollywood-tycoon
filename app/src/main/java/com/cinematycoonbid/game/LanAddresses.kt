package com.cinematycoonbid.game

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections
import java.util.Locale

/** Never prefer a VPN, cellular or Wi-Fi Direct address over a LAN interface. */
internal object LanAddresses {
    data class Candidate(val name: String, val ip: String, val prefix: Int)

    private fun rejected(name: String): Boolean {
        val n = name.lowercase(Locale.ROOT)
        return listOf("tun", "tap", "ppp", "wg", "ipsec", "rmnet", "ccmni", "pdp", "wwan", "p2p", "v4-rmnet", "clat", "dummy", "lo").any { n.startsWith(it) }
    }
    private fun privateIp(ip: String): Boolean {
        val p = ipv4(ip) ?: return false
        val first = (p ushr 24).toInt()
        val second = ((p ushr 16) and 255).toInt()
        return first == 10 || (first == 172 && second in 16..31) || (first == 192 && second == 168)
    }
    private fun ipv4(ip: String): Long? {
        val parts = ip.split('.')
        if (parts.size != 4) return null
        var value = 0L
        for (part in parts) {
            val digit = part.toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            value = (value shl 8) or digit.toLong()
        }
        return value
    }
    private fun format(ip: Long) = (3 downTo 0).joinToString(".") { ((ip ushr (8 * it)) and 255).toString() }

    /** Android's actual Wi-Fi/Ethernet link properties rank ahead of interface-name heuristics. */
    fun rank(candidates: List<Candidate>, preferred: Set<String> = emptySet()): List<Candidate> =
        candidates.filter { privateIp(it.ip) && !rejected(it.name) && it.prefix in 1..32 }
            .sortedWith(compareBy<Candidate> {
                val n = it.name.lowercase(Locale.ROOT)
                when {
                    it.name in preferred -> 0
                    n.startsWith("wlan") || n.startsWith("wifi") || n.startsWith("swlan") -> 1
                    n.startsWith("ap") || n.startsWith("softap") || n.startsWith("eth") || n.startsWith("en") || n.startsWith("rndis") || n.startsWith("usb") -> 2
                    else -> 3
                }
            }.thenBy { it.name }.thenBy { it.ip }).distinctBy { it.ip }

    /** Hotspot interfaces vary by vendor; only prioritize obvious AP names, leave other addresses selectable. */
    fun hotspotCandidates(candidates: List<Candidate>): List<Candidate> =
        rank(candidates).filter { candidate ->
            val name = candidate.name.lowercase(Locale.ROOT)
            name.startsWith("ap") || name.startsWith("softap") || name.startsWith("swlan")
        }.sortedBy { if (it.name.lowercase(Locale.ROOT).startsWith("swlan")) 1 else 0 }

    fun current(context: Context?): List<Candidate> {
        val preferred = runCatching {
            val cm = context?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.allNetworks.orEmpty().mapNotNull { network ->
                val capabilities = cm?.getNetworkCapabilities(network) ?: return@mapNotNull null
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ||
                    !(capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))) null
                else cm?.getLinkProperties(network)?.interfaceName
            }.toSet()
        }.getOrDefault(emptySet())
        val candidates = runCatching {
            Collections.list(NetworkInterface.getNetworkInterfaces())
                .filter { it.isUp && !it.isLoopback }
                .flatMap { iface -> iface.interfaceAddresses.mapNotNull { entry ->
                    val addr = entry.address as? Inet4Address ?: return@mapNotNull null
                    Candidate(iface.name, addr.hostAddress ?: return@mapNotNull null, entry.networkPrefixLength.toInt())
                } }
        }.getOrDefault(emptyList())
        return rank(candidates, preferred)
    }

    /** Bound fallback probes to the local subnet and at most 254 addresses per interface. */
    fun scanTargets(candidate: Candidate): List<String> {
        val ip = ipv4(candidate.ip) ?: return emptyList()
        if (candidate.prefix !in 1..30 || !privateIp(candidate.ip)) return emptyList()
        val mask = (0xffffffffL shl (32-candidate.prefix)) and 0xffffffffL
        val first = (ip and mask) + 1
        val last = (ip or (mask xor 0xffffffffL)) - 1
        val block = ip and 0xffffff00L
        val from = maxOf(first, block + 1)
        val to = minOf(last, block + 254)
        return if (from > to) emptyList() else (from..to).filter { it != ip }.map(::format)
    }
}
