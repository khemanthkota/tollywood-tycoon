package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

data class TheatricalOttBonus(val buyer: String, val threshold: Int, val amount: Int, val dueDay: Int) {
    init { require(buyer.isNotBlank() && threshold > 0 && amount > 0 && dueDay >= 0) }

    fun encode() = JSONObject().put("buyer", buyer).put("threshold", threshold)
        .put("amount", amount).put("due", dueDay)

    companion object {
        fun decode(saved: JSONObject?): TheatricalOttBonus? = saved?.let {
            TheatricalOttBonus(it.getString("buyer"), it.getInt("threshold"), it.getInt("amount"), it.getInt("due"))
        }

        fun from(offer: RightsOffer?, releaseDay: Int): TheatricalOttBonus? =
            offer?.takeIf { !it.directStreaming && it.bonusLakh > 0 && it.grossThresholdLakh > 0 }?.let {
                TheatricalOttBonus(it.buyer, it.grossThresholdLakh, it.bonusLakh,
                    Math.addExact(releaseDay, it.theatricalWindowDays))
            }
    }
}

