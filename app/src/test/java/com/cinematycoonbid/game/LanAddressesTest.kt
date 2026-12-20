package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class LanAddressesTest {
    @Test fun knownWifiWinsEvenWhenVpnAndCellularAppearFirst() {
        val values = listOf(
            LanAddresses.Candidate("tun0","10.8.0.2",24),
            LanAddresses.Candidate("rmnet_data0","10.2.0.2",24),
            LanAddresses.Candidate("wlan0","192.168.1.35",24),
            LanAddresses.Candidate("ap0","192.168.43.1",24)
        )
        assertEquals(listOf("192.168.1.35","192.168.43.1"), LanAddresses.rank(values).map { it.ip })
    }
    @Test fun hotspotModePrefersExplicitApWithoutChangingRegularWifiRanking() {
        val wifi = LanAddresses.Candidate("wlan0","192.168.1.35",24)
        val ap = LanAddresses.Candidate("ap0","192.168.43.1",24)
        val samsung = LanAddresses.Candidate("swlan0","192.168.50.1",24)
        val cellular = LanAddresses.Candidate("rmnet0","10.2.0.1",24)
        assertEquals(listOf(ap, samsung), LanAddresses.hotspotCandidates(listOf(wifi, ap, samsung, cellular)))
        assertEquals(wifi, LanAddresses.rank(listOf(wifi, ap, samsung, cellular), setOf("wlan0")).first())
    }
    @Test fun actualEthernetNetworkOutranksInterfaceHeuristic() {
        val wifi = LanAddresses.Candidate("wlan0","192.168.1.35",24)
        val ethernet = LanAddresses.Candidate("eth0","10.10.1.2",24)
        assertEquals(ethernet, LanAddresses.rank(listOf(wifi,ethernet),setOf("eth0")).first())
    }
    @Test fun fallbackScanRespectsSmallSubnetAndExcludesOwnAddress() {
        val targets = LanAddresses.scanTargets(LanAddresses.Candidate("wlan0","192.168.10.130",25))
        assertEquals(125, targets.size)
        assertEquals("192.168.10.129", targets.first())
        assertEquals("192.168.10.254", targets.last())
        assertFalse(targets.contains("192.168.10.130"))
        assertTrue(LanAddresses.scanTargets(LanAddresses.Candidate("wlan0","192.168.10.130",16)).size<=254)
    }
    @Test fun ignoresMalformedPublicAndLoopbackAddresses() {
        assertTrue(LanAddresses.rank(listOf(
            LanAddresses.Candidate("wlan0","8.8.8.8",24),
            LanAddresses.Candidate("lo","127.0.0.1",8),
            LanAddresses.Candidate("wlan0","192.168.1.999",24)
        )).isEmpty())
    }
}
