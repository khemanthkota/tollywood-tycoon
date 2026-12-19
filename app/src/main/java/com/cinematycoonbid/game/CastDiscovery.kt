package com.cinematycoonbid.game

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal object CastDiscovery {
    fun scan(context: Context): JSONArray {
        val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return JSONArray()
        val found = ConcurrentHashMap<String, String>()
        val done = CountDownLatch(1)
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onDiscoveryStopped(serviceType: String) { done.countDown() }
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { done.countDown() }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) { done.countDown() }
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceName.isNotBlank()) found[service.serviceName] = service.serviceName
            }
            override fun onServiceLost(service: NsdServiceInfo) { found.remove(service.serviceName) }
        }
        try {
            manager.discoverServices("_googlecast._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
            done.await(3, TimeUnit.SECONDS)
        } finally {
            runCatching { manager.stopServiceDiscovery(listener) }
        }
        return JSONArray().apply {
            found.values.sorted().take(64).forEach { name ->
                put(JSONObject().put("description", name).put("address", "")
                    .put("platform", "googlecast").put("remoteLaunchVerified", false))
            }
        }
    }
}
