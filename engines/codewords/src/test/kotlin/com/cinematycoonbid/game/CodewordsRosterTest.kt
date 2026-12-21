package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class CodewordsRosterTest {
    @Test fun assignmentsAreBalancedAndCaptainsUnique() {
        val roster=CodewordsRoster()
        roster.register("a","A",true)
        roster.register("b","B",true)
        roster.register("c","C",true)
        assertEquals("redCaptain",roster.role("a"))
        assertEquals("blueCaptain",roster.role("b"))
        assertEquals("red",roster.role("c"))
        assertTrue(runCatching{roster.assign("c","redCaptain")}.isFailure)
        assertTrue(runCatching{roster.assign("x","blue")}.isFailure)
        roster.assign("a","red")
        roster.assign("c","redCaptain")
        val members=roster.publicMembers{it=="c"}
        assertEquals(3,members.size)
        assertTrue(members.last().online)
        assertFalse(members.first().online)
        roster.reset()
        assertEquals(0,roster.size)
        assertNull(roster.role("a"))
    }
}
