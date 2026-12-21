package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.json.JSONArray

fun encodeOtt(offer: RightsOffer?): Any = offer?.let { JSONObject().put("buyer",it.buyer).put("guarantee",it.guaranteedLakh).put("bonus",it.bonusLakh).put("threshold",it.grossThresholdLakh).put("window",it.theatricalWindowDays).put("direct",it.directStreaming) } ?: JSONObject.NULL
fun decodeOtt(j: JSONObject?): RightsOffer? = j?.let { RightsOffer(it.getString("buyer"),RightsCategory.OTT,it.getInt("guarantee"),it.optInt("bonus"),it.optInt("threshold"),it.optInt("window"),it.optBoolean("direct")) }

fun encodeNegotiations(offers: List<RightsNegotiation>): JSONArray = JSONArray().apply {
    offers.forEach { negotiation ->
        put(JSONObject()
            .put("offer", encodeOtt(negotiation.offer))
            .put("rounds", negotiation.rounds)
            .put("status", negotiation.status.name)
            .put("expiresDay", negotiation.expiresDay ?: -1)
            .put("basis", negotiation.basis?.let { basis ->
                JSONObject().put("guarantee", basis.guarantee)
                    .put("valuation", basis.valuation).put("current", basis.currentValuation)
            }))
    }
}
fun decodeNegotiations(arr: JSONArray?): List<RightsNegotiation> = if(arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
    val j = arr.getJSONObject(i)
    val basis = j.optJSONObject("basis")?.let { saved ->
        val guarantee = saved.optInt("guarantee", -1)
        val valuation = saved.optInt("valuation")
        val current = saved.optInt("current", valuation)
        if (guarantee >= 0 && valuation > 0 && current > 0) OttQuoteBasis(guarantee, valuation, current) else null
    }
    decodeOtt(j.optJSONObject("offer"))?.let {
        RightsNegotiation(it, j.optInt("rounds"), DealStatus.valueOf(j.optString("status", "OPEN")),
            j.optInt("expiresDay", -1).takeIf { day -> day >= 0 }, basis)
    }
}
