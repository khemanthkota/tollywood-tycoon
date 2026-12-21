package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Test

class CineCreditsTest {
    @Test fun displaysEquivalentAmountsAcrossGames() {
        assertEquals("1K CC", CineCredits.lakh(1))
        assertEquals("100K CC", CineCredits.crore(1))
        assertEquals(CineCredits.lakh(100L), CineCredits.crore(1))
        assertEquals("-25K CC", CineCredits.lakh(-25))
        assertEquals("1.50 CC", CineCredits.ticket(150.0))
        assertEquals("—", CineCredits.lakh(null))
    }
}
