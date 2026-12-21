package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class PublicTvOutputTest {
    @Test fun publicLinksUseLocalServerAndOnlyPublicCredentials() {
        assertEquals("http://127.0.0.1:8080/tv.html?mode=party&code=698617&public=1&joinHost=192.168.12.39&preview=1",
            PublicTvLink.url("party","698617","192.168.12.39",true))
        assertTrue(PublicTvLink.url("trivia","123456","192.168.12.39",false)!!.endsWith("preview=0"))
        assertNull(PublicTvLink.url("private","123456","192.168.12.39",true))
        assertNull(PublicTvLink.url("party","123456&token=secret","192.168.12.39",true))
        assertNull(PublicTvLink.url("party","123456","192.168.12.999",true))
        assertNull(PublicTvLink.url("party","123456","evil.example",true))
    }
    @Test fun onlySinkOrDisplayCategoryIsReportedAsDisplayCandidate() {
        assertTrue(WirelessDisplayDiscovery.displayCandidate(true,1,"1-0050F204-1"))
        assertTrue(WirelessDisplayDiscovery.displayCandidate(true,2,null))
        assertTrue(WirelessDisplayDiscovery.displayCandidate(true,3,null))
        assertTrue(WirelessDisplayDiscovery.displayCandidate(false,null,"7-0050F204-1"))
        assertFalse(WirelessDisplayDiscovery.displayCandidate(true,0,"7-0050F204-1"))
        assertFalse(WirelessDisplayDiscovery.displayCandidate(false,null,"1-0050F204-1"))
        assertFalse(WirelessDisplayDiscovery.displayCandidate(false,null,null))
    }
    @Test fun permissionMatchesPlatformVersion() {
        assertEquals("android.permission.ACCESS_FINE_LOCATION",WirelessDisplayDiscovery.permission(32))
        assertEquals("android.permission.NEARBY_WIFI_DEVICES",WirelessDisplayDiscovery.permission(33))
        assertEquals("android.permission.NEARBY_WIFI_DEVICES",WirelessDisplayDiscovery.permission(37))
    }
}
