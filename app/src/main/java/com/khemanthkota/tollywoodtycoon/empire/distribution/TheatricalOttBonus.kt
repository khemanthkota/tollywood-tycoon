package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

data class TheatricalOttBonus(val buyer: String, val threshold: Int, val amount: Int, val dueDay: Int) {
    init { require(buyer.isNotBlank() && threshold > 0 && amount > 0 && dueDay >= 0) }

    internal fun encode() = JSONObject().put("buyer", buyer).put("threshold", threshold)
        .put("amount", amount).put("due", dueDay)

    companion object {
        internal fun decode(saved: JSONObject?): TheatricalOttBonus? = saved?.let {
            TheatricalOttBonus(it.getString("buyer"), it.getInt("threshold"), it.getInt("amount"), it.getInt("due"))
        }

        internal fun from(offer: RightsOffer?, releaseDay: Int): TheatricalOttBonus? =
            offer?.takeIf { !it.directStreaming && it.bonusLakh > 0 && it.grossThresholdLakh > 0 }?.let {
                TheatricalOttBonus(it.buyer, it.grossThresholdLakh, it.bonusLakh,
                    Math.addExact(releaseDay, it.theatricalWindowDays))
            }
    }
}

internal data class OttBonusRecognition(val film: FilmResult, val payment: StreamingPayment? = null)

internal fun FilmResult.recognizeTheatricalOttBonus(): OttBonusRecognition {
    val run = exhibition ?: return OttBonusRecognition(this)
    val bonus = run.ottBonus ?: return OttBonusRecognition(this)
    if (gross < bonus.threshold) return OttBonusRecognition(
        if (run.complete) copy(exhibition = run.copy(ottBonus = null)) else this,
    )
    return OttBonusRecognition(copy(
        rights = Math.addExact(rights, bonus.amount),
        revenue = Math.addExact(revenue, bonus.amount),
        exhibition = run.copy(ottBonus = null),
    ), StreamingPayment(title, bonus.buyer, bonus.dueDay, bonus.amount))
}
