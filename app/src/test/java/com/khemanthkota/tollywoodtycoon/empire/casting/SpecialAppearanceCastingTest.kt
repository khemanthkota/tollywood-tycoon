package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpecialAppearanceCastingTest {
    @Test fun retiredPerformersCanReturnForNonLeadRolesOnly() {
        val roster = GenerationalRoster(
            performers = listOf(Talent.NEWCOMER),
            directors = listOf(Director.DEBUT),
            specialAppearances = listOf(Talent.STAR),
        )
        assertTrue(roster.canCastSupporting(SupportingRole.CO_LEAD, Talent.NEWCOMER))
        assertTrue(roster.canCastSupporting(SupportingRole.SUPPORTING, Talent.STAR))
        assertTrue(roster.canCastSupporting(SupportingRole.ANTAGONIST, Talent.STAR))
        assertFalse(roster.canCastSupporting(SupportingRole.CO_LEAD, Talent.STAR))
        assertFalse(roster.canCastSupporting(SupportingRole.SUPPORTING, Talent.ESTABLISHED))
    }
}
