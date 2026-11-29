package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

data class FilmCredits(val leadActor: Talent?, val leadActress: Talent?, val director: Director)

internal object FilmCreditsPersistence {
    fun encode(credits: FilmCredits?): JSONObject? = credits?.let {
        JSONObject().put("leadActor", it.leadActor?.name)
            .put("leadActress", it.leadActress?.name)
            .put("director", it.director.name)
    }

    fun decode(saved: JSONObject?): FilmCredits? {
        if (saved == null) return null
        val director = Director.entries.firstOrNull { it.name == saved.optString("director") } ?: return null
        val leadActor = Talent.entries.firstOrNull { it.role == LeadRole.ACTOR && it.name == saved.optString("leadActor") }
        val leadActress = Talent.entries.firstOrNull { it.role == LeadRole.ACTRESS && it.name == saved.optString("leadActress") }
        return FilmCredits(leadActor, leadActress, director)
    }
}
