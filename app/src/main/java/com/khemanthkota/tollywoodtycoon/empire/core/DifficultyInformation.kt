package com.khemanthkota.tollywoodtycoon.empire

internal val EconomicDifficulty.playerLabel: String
    get() = when (this) {
        EconomicDifficulty.ACCESSIBLE -> "Easy"
        EconomicDifficulty.STANDARD -> "Normal"
        EconomicDifficulty.EXPERT -> "Expert"
    }

internal val EconomicDifficulty.informationSummary: String
    get() = when (this) {
        EconomicDifficulty.ACCESSIBLE -> "Exact planning ratings, highlighted recommendations and step-by-step help."
        EconomicDifficulty.STANDARD -> "Estimated ranges, general role fit and contextual help."
        EconomicDifficulty.EXPERT -> "Public information, professional judgment and optional help."
    }

internal fun EconomicDifficulty.planningRating(score: Int): String? = when (this) {
    EconomicDifficulty.ACCESSIBLE -> "Quality ${score.coerceIn(0, 100)}/100"
    EconomicDifficulty.STANDARD -> {
        val low = (score - 5).coerceIn(0, 90) / 5 * 5
        "Estimated quality $low–${low + 10}/100"
    }
    EconomicDifficulty.EXPERT -> null
}

internal fun EconomicDifficulty.castingFit(fit: CharacterSuitability): String? = when (this) {
    EconomicDifficulty.ACCESSIBLE -> "${fit.label} · ${fit.qualityDelta.signedQuality()}"
    EconomicDifficulty.STANDARD -> fit.label
    EconomicDifficulty.EXPERT -> null
}

internal fun EconomicDifficulty.eventQuality(quality: Int): String? = when (this) {
    EconomicDifficulty.ACCESSIBLE -> quality.signedQuality()
    EconomicDifficulty.STANDARD -> when {
        quality > 0 -> "May improve quality"
        quality < 0 -> "May reduce quality"
        else -> null
    }
    EconomicDifficulty.EXPERT -> null
}

private fun Int.signedQuality(): String = "Quality ${if (this > 0) "+" else ""}$this"
