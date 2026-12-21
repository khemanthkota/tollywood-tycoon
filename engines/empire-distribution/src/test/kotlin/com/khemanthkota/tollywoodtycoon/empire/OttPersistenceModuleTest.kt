package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.json.JSONArray

import org.junit.Assert.*
import org.junit.Test

class OttPersistenceModuleTest {
    @Test fun negotiatedTermsAndValuationBasisRoundTrip() {
        val offer = RightsOffer("CinemaPlus", RightsCategory.OTT, 100, 50, 300, 28)
        val choices = listOf(RightsNegotiation(offer, 2, DealStatus.WALKED_AWAY),
            RightsNegotiation(offer, 1, expiresDay = 42, basis = OttQuoteBasis(100, 120, 125)))
        assertEquals(choices, decodeNegotiations(JSONArray(encodeNegotiations(choices).toString())))
        assertEquals(offer, decodeOtt(encodeOtt(offer) as JSONObject))
        assertEquals(JSONObject.NULL, encodeOtt(null))
        assertNull(decodeOtt(null))
    }

    @Test fun legacyMissingTermsKeepTheOriginalDefaults() {
        val offer = decodeOtt(JSONObject().put("buyer", "Network").put("guarantee", 80))
        assertEquals(RightsOffer("Network", RightsCategory.OTT, 80), offer)
        assertTrue(decodeNegotiations(null).isEmpty())
        val legacy = JSONArray().put(JSONObject().put("offer", encodeOtt(offer))
            .put("basis", JSONObject().put("guarantee", 80).put("valuation", 0)))
        assertEquals(RightsNegotiation(requireNotNull(offer)), decodeNegotiations(legacy).single())
    }
}
