package com.cinematycoonbid.game

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** mDNS advertisements are hints, not proof that our receiver app can launch. */
internal object CastDiscovery {
    fun scan(context: Context): JSONArray {
        val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return JSONArray()
        val found = ConcurrentHashMap<Pair<String, String>, String>()
        val services = listOf("_googlecast._tcp." to "googlecast", "_airplay._tcp." to "airplay")
        val done = CountDownLatch(services.size)
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()
        try {
            for ((type, platform) in services) {
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(serviceType: String) {}
                    override fun onDiscoveryStopped(serviceType: String) { done.countDown() }
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { done.countDown() }
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) { done.countDown() }
                    override fun onServiceFound(service: NsdServiceInfo) {
                        if (service.serviceName.isNotBlank()) found[platform to service.serviceName] = service.serviceName
                    }
                    override fun onServiceLost(service: NsdServiceInfo) { found.remove(platform to service.serviceName) }
                }
                try {
                    manager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
                    listeners.add(listener)
                } catch (_: Exception) { done.countDown() }
            }
            done.await(4, TimeUnit.SECONDS)
            val snapshot = found.keys.sortedWith(compareBy({ it.first }, { it.second })).take(64)
            return JSONArray().apply {
                snapshot.forEach { (platform, name) ->
                    put(JSONObject().put("description", name).put("address", "")
                        .put("platform", platform).put("remoteLaunchVerified", false))
                }
            }
        } finally {
            listeners.forEach { listener -> runCatching { manager.stopServiceDiscovery(listener) } }
        }
    }
}
