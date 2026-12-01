package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DifficultyInformationTest {
    @Test fun planningQualityMovesFromExactScoreToRangeToHidden() {
        assertEquals("Quality 74/100", EconomicDifficulty.ACCESSIBLE.planningRating(74))
        assertEquals("Estimated quality 65–75/100", EconomicDifficulty.STANDARD.planningRating(74))
        assertEquals("Estimated quality 90–100/100", EconomicDifficulty.STANDARD.planningRating(99))
        assertNull(EconomicDifficulty.EXPERT.planningRating(74))
    }

    @Test fun hiddenCastingAndDecisionRatingsDoNotLeakIntoExpertLabels() {
        val fit = CharacterSuitability.STRONG
        assertEquals("Strong fit · Quality +6", EconomicDifficulty.ACCESSIBLE.castingFit(fit))
        assertEquals("Strong fit", EconomicDifficulty.STANDARD.castingFit(fit))
        assertNull(EconomicDifficulty.EXPERT.castingFit(fit))
        assertEquals("Quality -4", EconomicDifficulty.ACCESSIBLE.eventQuality(-4))
        assertEquals("May reduce quality", EconomicDifficulty.STANDARD.eventQuality(-4))
        assertNull(EconomicDifficulty.EXPERT.eventQuality(-4))
    }
}
