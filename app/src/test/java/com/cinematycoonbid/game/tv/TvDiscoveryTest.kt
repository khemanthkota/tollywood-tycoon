package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class TvDiscoveryTest {
    @Test fun targetedResponsesIdentifySupportedHints() {
        for ((signature, platform) in listOf(
            "Samsung UPnP" to "samsung", "webOS" to "lg", "roku:ecp" to "roku",
            "Fire TV" to "firetv", "Chromecast" to "googlecast",
            "urn:schemas-upnp-org:device:MediaRenderer:1" to "unknown"
        )) {
            val parsed = TvDiscovery.parseResponse("HTTP/1.1 200 OK\r\nST: $signature\r\n", "192.168.1.20")!!
            assertEquals(platform, parsed.getString("platform"))
            assertEquals("192.168.1.20", parsed.getString("address"))
            assertFalse(parsed.getBoolean("remoteLaunchVerified"))
        }
    }
    @Test fun unrelatedOrInvalidResponsesAreIgnored() {
        assertNull(TvDiscovery.parseResponse("HTTP/1.1 200 OK\r\nST: InternetGatewayDevice\r\n","192.168.1.1"))
        assertNull(TvDiscovery.parseResponse("NOTIFY * HTTP/1.1\r\nST: roku:ecp\r\n","192.168.1.1"))
    }
}
