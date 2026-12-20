package com.cinematycoonbid.game

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import java.net.Inet4Address
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** Advertise only the public HTTP listener, never room codes or player credentials. */
internal object PartyLanDiscovery {
    private const val TYPE = "_cinemaparty._tcp."
    class Registration(private val manager: NsdManager) : NsdManager.RegistrationListener {
        private val closed = AtomicBoolean(false)
        override fun onServiceRegistered(info: NsdServiceInfo) { if (closed.get()) runCatching { manager.unregisterService(this) } }
        override fun onRegistrationFailed(info: NsdServiceInfo, error: Int) {}
        override fun onServiceUnregistered(info: NsdServiceInfo) {}
        override fun onUnregistrationFailed(info: NsdServiceInfo, error: Int) {}
        fun close() { if (closed.compareAndSet(false, true)) runCatching { manager.unregisterService(this) } }
    }
    fun advertise(context: Context?): Registration? = runCatching {
        val manager = context?.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return null
        val listener = Registration(manager)
        val info = NsdServiceInfo().apply { serviceName = "Cinema Party"; serviceType = TYPE; port = 8080 }
        manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        listener
    }.getOrNull()

    fun discover(context: Context): List<String> {
        val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return emptyList()
        val lock = runCatching {
            (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)
                ?.createMulticastLock("cinema-organizer-discovery")?.apply { setReferenceCounted(false); acquire() }
        }.getOrNull()
        val services = ConcurrentHashMap<String, NsdServiceInfo>()
        val done = CountDownLatch(1)
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) { done.countDown() }
            override fun onStartDiscoveryFailed(type: String, code: Int) { done.countDown() }
            override fun onStopDiscoveryFailed(type: String, code: Int) { done.countDown() }
            override fun onServiceFound(info: NsdServiceInfo) { services[info.serviceName] = info }
            override fun onServiceLost(info: NsdServiceInfo) { services.remove(info.serviceName) }
        }
        val found = linkedSetOf<String>()
        try {
            manager.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
            done.await(3, TimeUnit.SECONDS)
            runCatching { manager.stopServiceDiscovery(listener) }
            // Resolve serially for older Android NSD implementations.
            for (service in services.values.take(6)) {
                val resolved = CountDownLatch(1)
                val address = java.util.concurrent.atomic.AtomicReference<String?>(null)
                val resolveListener = object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, code: Int) { resolved.countDown() }
                    override fun onServiceResolved(info: NsdServiceInfo) {
                        val host = info.host
                        if (info.port == 8080 && host is Inet4Address && host.isSiteLocalAddress) address.set(host.hostAddress)
                        resolved.countDown()
                    }
                }
                if (runCatching { manager.resolveService(service, resolveListener) }.isFailure) continue
                resolved.await(750, TimeUnit.MILLISECONDS)
                address.get()?.let { found.add(it) }
            }
        } catch (_: Exception) {
            // Manual address and bounded HTTP probes remain available.
        } finally {
            runCatching { manager.stopServiceDiscovery(listener) }
            runCatching { if (lock?.isHeld == true) lock.release() }
        }
        return found.toList()
    }
}
