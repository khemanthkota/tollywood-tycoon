package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** Locked all-in payroll in lakh. No separate agency fee for a directly selected role. */
data class EnsembleQuote(val named: Int, val background: Int, val namedDays: Int,
                         val backgroundDays: Int, val fee: Int) {
    init { require(named >= 0 && background >= 0 && namedDays >= named && backgroundDays >= background && fee >= 0) }
    internal fun encode() = JSONObject().put("n",named).put("b",background)
        .put("nd",namedDays).put("bd",backgroundDays).put("fee",fee)
}

internal fun JSONObject.readEnsemble() = EnsembleQuote(getInt("n"),getInt("b"),getInt("nd"),getInt("bd"),getInt("fee"))

internal val SupportingRole.storyIndex get() = when(this) {
    SupportingRole.ANTAGONIST -> 0
    SupportingRole.CO_LEAD -> 1
    SupportingRole.SUPPORTING -> 2
}

internal fun FilmPlan.ensembleQuote(story: StoryWorkloadDetail): EnsembleQuote {
    val unfilled = story.roles.indices.filterNot { index -> supportingCast.any { it.role.storyIndex == index } }
    val shoot = story.days[1]
    // Call-sheet assumptions until individual scenes have attendance lists.
    val days = unfilled.sumOf { index ->
        val divisor = if(story.major[index]) 4 else 10
        (shoot + divisor - 1) / divisor
    }
    val extraDays = story.background * story.work[6].coerceIn(1,shoot)
    // One pooled invoice, indexed once before rounding. Crowd scenes are calls, not extra people.
    val rupees = days * 8000L + extraDays * 1500L
    val fee = ((rupees * (pricing.takeIf { it > 0 } ?: 1_000_000) + 99999999999L) / 100000000000L).toInt()
    return EnsembleQuote(unfilled.size,story.background,days,extraDays,fee)
}

// Advisory only. Allow one repair plus a practical response for each remaining phase.
internal fun FilmPlan.bufferFor(stage: Int): Int {
    if (ensemble == null || stage >= 3) return 0
    val practical = EmpireEventCatalog.all.mapNotNull { it.practicalResponse(7)?.cost }.filter { it>0 }.sorted()
    return lock(Response.REPAIR.cost + (3-stage)*(practical.getOrNull(practical.size/2) ?: 0))
}
