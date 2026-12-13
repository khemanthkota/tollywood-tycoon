package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

data class FilmCredits(
    val leadActor: Talent?, val leadActress: Talent?, val director: Director,
    val actorFeeLakh: Int? = null, val actressFeeLakh: Int? = null,
    val priceBasis: Int = 0,
) {
    internal fun paidLeadFee(talent: Talent): Int? = when (talent) {
        leadActor -> actorFeeLakh
        leadActress -> actressFeeLakh
        else -> null
    }
}

internal object FilmCreditsPersistence {
    fun encode(credits: FilmCredits?): JSONObject? = credits?.let {
        JSONObject().put("leadActor", it.leadActor?.name)
            .put("leadActress", it.leadActress?.name)
            .put("director", it.director.name)
            .put("basis",it.priceBasis).put("actorFeeLakh", it.actorFeeLakh).put("actressFeeLakh", it.actressFeeLakh)
    }

    fun decode(saved: JSONObject?): FilmCredits? {
        if (saved == null) return null
        val director = Director.entries.firstOrNull { it.name == saved.optString("director") } ?: return null
        val leadActor = Talent.entries.firstOrNull { it.role == LeadRole.ACTOR && it.name == saved.optString("leadActor") }
        val leadActress = Talent.entries.firstOrNull { it.role == LeadRole.ACTRESS && it.name == saved.optString("leadActress") }
        return FilmCredits(leadActor, leadActress, director,
            saved.optInt("actorFeeLakh", -1).takeIf { it >= 0 },
            saved.optInt("actressFeeLakh", -1).takeIf { it >= 0 }, saved.optInt("basis"))
    }
}

internal fun Save.lastPaidLeadFee(talent: Talent): Int? = previousFee(talent,false)
internal fun Save.leadFeeInBaseYear(talent: Talent): Int? = previousFee(talent,marketEconomy)
private fun Save.previousFee(talent: Talent, real:Boolean): Int? {
    val player = history.asSequence().mapNotNull { film ->
        val credits = film.credits ?: return@mapNotNull null
        if (talent != credits.leadActor && talent != credits.leadActress) return@mapNotNull null
        val invoice = film.performance?.costItems.orEmpty()
        val recorded = credits.paidLeadFee(talent) ?: invoice.entries.singleOrNull {
            "Talent agreement discounts" !in invoice && it.key.startsWith("Lead ") &&
                it.key.endsWith(" · ${talent.displayName}")
        }?.value
        recorded?.let { nominal ->
            val basis = credits.priceBasis
            val amount = if (real && basis>0) ((nominal*1000000L+basis/2)/basis).toInt() else nominal
            film.actualReleaseDay to amount
        }
    }
    val rivals = rivalFilmCredits.asSequence().mapNotNull { film ->
        film.credits.paidLeadFee(talent)?.let { film.day to it }
    }
    return (rivals + player).sortedBy { it.first }.lastOrNull()?.second
}
