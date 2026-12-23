package com.cinematycoonbid.game

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Handler
import android.os.Looper

/** Public Wi-Fi Direct discovery only. Never joins a group or invokes private Miracast APIs. */
internal class WirelessDisplayDiscovery(private val context: Context) {
    companion object {
        fun permission(sdk: Int = Build.VERSION.SDK_INT): String =
            if (sdk >= 33) Manifest.permission.NEARBY_WIFI_DEVICES else Manifest.permission.ACCESS_FINE_LOCATION
        // WFD role 0 is a source, not a TV receiver. WPS device category 7 means display.
        fun displayCandidate(wfdEnabled: Boolean, wfdRole: Int?, primaryType: String?): Boolean =
            (wfdEnabled && wfdRole in setOf(1, 2, 3)) ||
                (wfdRole == null && primaryType?.substringBefore('-') == "7")
    }
    private val handler = Handler(Looper.getMainLooper())
    private val manager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null
    private var generation = 0
    private var discoveryStarted = false

    @SuppressLint("MissingPermission")
    fun scan(update: (String) -> Unit) {
        stop()
        val attempt = generation
        val service = manager
        if (service == null || !context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)) {
            update("Wi-Fi Direct unavailable on this phone. Use the system Smart View / Cast picker."); return
        }
        if (context.checkSelfPermission(permission()) != PackageManager.PERMISSION_GRANTED) {
            update("Nearby-device permission is required for Wi-Fi Direct scanning. Smart View can still be used."); return
        }
        try {
            val ch = service.initialize(context, Looper.getMainLooper()) {
                if (attempt == generation) { stop(); update("Wi-Fi Direct service disconnected. Try Smart View.") }
            }
            channel = ch
            if (ch == null) { update("Wi-Fi Direct service unavailable. Try Smart View."); return }
            update("Searching for Wi-Fi Direct displays… Wake the TV and enable its screen-sharing mode.")
            service.discoverPeers(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    if (attempt != generation) return
                    discoveryStarted = true
                    for (delay in listOf(1500L, 4000L, 7500L)) {
                        handler.postDelayed({
                            if (attempt == generation) {
                                try {
                                    service.requestPeers(ch) { list ->
                                        if (attempt == generation) {
                                            val peers = list.deviceList.toList()
                                            val displays = peers.filter(::isDisplay).map { it.deviceName.ifBlank { "Unnamed display" } }.distinct()
                                            val message = if (displays.isEmpty())
                                                "No display advertised through the public Wi-Fi Direct API. Smart View may still find TVs."
                                            else "Possible wireless displays:\n" + displays.joinToString("\n") +
                                                "\n\nSelect the device in Smart View or the system Cast picker."
                                            update(message + "\nOther Wi-Fi Direct peers: " + peers.count { !isDisplay(it) } +
                                                if (delay == 7500L) "" else "\nScanning…")
                                            if (delay == 7500L) stop()
                                        }
                                    }
                                } catch (_: Exception) {
                                    if (attempt == generation) { stop(); update("Wi-Fi Direct scan unavailable. Check Wi-Fi, permissions and location services.") }
                                }
                            }
                        }, delay)
                    }
                    handler.postDelayed({
                        if (attempt == generation) { stop(); update("Wi-Fi Direct scan timed out. Use Smart View or the TV browser.") }
                    }, 10000)
                }
                override fun onFailure(reason: Int) {
                    if (attempt != generation) return
                    stop()
                    update(when (reason) {
                        WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct is unsupported. Use the system screen-sharing picker."
                        WifiP2pManager.BUSY -> "Wi-Fi Direct is busy (possibly a current wireless display connection). Use Smart View."
                        else -> "Wi-Fi Direct discovery failed. Check Wi-Fi, permissions and location services."
                    })
                }
            })
        } catch (_: Exception) {
            if (attempt == generation) { stop(); update("Wi-Fi Direct discovery unavailable. Check nearby permission and location services.") }
        }
    }

    private fun isDisplay(device: WifiP2pDevice): Boolean {
        if (Build.VERSION.SDK_INT >= 30) {
            val wfd = device.wfdInfo
            return displayCandidate(wfd?.isEnabled == true, wfd?.deviceType, device.primaryDeviceType)
        }
        return displayCandidate(false, null, device.primaryDeviceType)
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        generation++
        handler.removeCallbacksAndMessages(null)
        val ch = channel
        channel = null
        if (ch != null) {
            if (discoveryStarted) runCatching { manager?.stopPeerDiscovery(ch, null) }
            if (Build.VERSION.SDK_INT >= 27) runCatching { ch.close() }
        }
        discoveryStarted = false
    }
}
