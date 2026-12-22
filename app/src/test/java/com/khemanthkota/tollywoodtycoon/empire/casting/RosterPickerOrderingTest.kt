package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Test

class RosterPickerOrderingTest {
    @Test fun currentQuotesOrderAvailablePerformersBeforeLockedOrBookedOnes() {
        val entries = listOf(
            RosterPickerEntry(Talent.NEWCOMER, Talent.NEWCOMER.profile(), 0),
            RosterPickerEntry(Talent.ESTABLISHED, Talent.ESTABLISHED.profile(), 0),
            RosterPickerEntry(Talent.STAR, Talent.STAR.profile(), 5),
            RosterPickerEntry(Talent.VIHAN_RAYAPUDI, Talent.VIHAN_RAYAPUDI.profile(), 0, bookedTitle = "Another film")
        )
        val quotes = mapOf(Talent.NEWCOMER to 150, Talent.ESTABLISHED to 30, Talent.STAR to 1, Talent.VIHAN_RAYAPUDI to 2)
        val sorted = sortedRosterEntries(entries, 0, null, RosterOrder.LOWEST_FEE) { quotes[it] }
        assertEquals(listOf(Talent.ESTABLISHED, Talent.NEWCOMER, Talent.STAR, Talent.VIHAN_RAYAPUDI), sorted.map { it.person })
        val recommendation = sortedRosterEntries(entries, 0, Talent.ESTABLISHED, RosterOrder.RECOMMENDED) { quotes[it] }
        assertEquals(Talent.ESTABLISHED, recommendation.first().person)
        assertEquals(entries.size, recommendation.size)
    }
}
