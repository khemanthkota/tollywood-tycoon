package com.khemanthkota.tollywoodtycoon.empire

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
