package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class CastPickerStatusTest {
    @Test fun aReadyTvAlwaysWins() {
        assertEquals("Choose your TV.", CastPickerStatus.text(1, listOf("Bedroom"), vpn = true, searchedLong = true))
    }
    @Test fun aTvThatCannotOpenTheGameIsNamedWithAnotherWay() {
        val text = CastPickerStatus.text(0, listOf("Living Room"), vpn = false, searchedLong = false)
        assertTrue(text.contains("Living Room") && text.contains("Smart View") && text.contains("TV link"))
    }
    @Test fun anEmptySearchExplainsItself() {
        assertTrue(CastPickerStatus.text(0, emptyList(), vpn = true, searchedLong = false).contains("VPN"))
        assertEquals("Searching for Cast TVs…", CastPickerStatus.text(0, emptyList(), vpn = false, searchedLong = false))
        assertTrue(CastPickerStatus.text(0, emptyList(), vpn = false, searchedLong = true).contains("TV link"))
    }
}
