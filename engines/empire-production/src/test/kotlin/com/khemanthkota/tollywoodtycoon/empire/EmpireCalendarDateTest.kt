package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Test

class EmpireCalendarDateTest {
    @Test fun savedDayCountersDisplayConsistentCalendarDates() {
        assertEquals("1 Jan 2026", empireCalendarDate(0))
        assertEquals("1 Jan 2027", empireCalendarDate(365))
        assertEquals("29 Feb 2028", empireCalendarDate(789))
        assertEquals("1 Mar 2028", empireCalendarDate(790))
    }
}
