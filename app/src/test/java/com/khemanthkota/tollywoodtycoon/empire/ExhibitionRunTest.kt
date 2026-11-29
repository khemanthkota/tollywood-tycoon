package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ExhibitionRunTest {
    @Test fun collectionsGrowAndNeverPayTwice() {
        val projection = FilmResult("Opening", 73, 931, 201, 620, 314, 4, actualReleaseDay = 100)
        val opening = ExhibitionRun.open(projection)
        assertTrue(opening.gross in 1 until projection.gross)
        assertEquals(201, opening.rights)
        val week = opening.exhibition!!.collect(opening, 106)
        assertTrue(week.gross > opening.gross)
        assertEquals(week, week.exhibition!!.collect(week, 106))
        val end = week.exhibition.collect(week, 127)
        assertEquals(projection.gross, end.gross)
        assertEquals(projection.revenue, end.revenue)
        assertTrue(end.exhibition!!.complete)
        assertEquals(end, end.exhibition.collect(end, 250))
    }

    @Test fun directStreamingKeepsImmediateRevenue() {
        val film = FilmResult("Stream", 63, 0, 201, 201, 314, 4, actualReleaseDay = 100)
        assertEquals(film, ExhibitionRun.open(film))
    }
}
