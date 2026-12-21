package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TheatricalOttBonusTest {
    private val projection = FilmResult("Screening", 75, 900, 100, 505, 300, 0, actualReleaseDay = 100)
    private val forecast = ReleaseForecast(100, emptyList(), emptyList(), 1.0, 100, .65)
    private val bonus = TheatricalOttBonus("CinemaPlus", 450, 55, 128)

    @Test fun projectionDoesNotTriggerARealPerformanceBonus() {
        var film = ExhibitionRun.open(projection, forecast, bonus)
        assertEquals(100, film.rights)
        assertNull(film.recognizeTheatricalOttBonus().payment)
        for (day in 101..127) {
            val collected = film.exhibition!!.collect(film, day, allocatedScreens = 10).recognizeTheatricalOttBonus()
            assertNull(collected.payment)
            film = collected.film
        }
        assertTrue(film.gross < bonus.threshold)
        assertEquals(100, film.rights)
        assertNull(film.exhibition?.ottBonus)
    }

    @Test fun actualThresholdCrossingSurvivesSaveAndSchedulesExactlyOnePayment() {
        val opening = ExhibitionRun.open(projection, forecast, bonus)
        val storedRun = ExhibitionRun.decode(opening.exhibition!!.encode())
        assertEquals(bonus, storedRun?.ottBonus)
        var film = opening.copy(exhibition = storedRun)
        val scheduled = mutableListOf<StreamingPayment>()
        for (day in 101..127) {
            val collected = film.exhibition!!.collect(film, day, allocatedScreens = 100).recognizeTheatricalOttBonus()
            collected.payment?.let(scheduled::add)
            film = collected.film
        }
        assertTrue(film.gross >= bonus.threshold)
        assertEquals(155, film.rights)
        assertEquals(560, film.revenue)
        assertEquals(1, scheduled.size)
        assertEquals(0, settleStreaming(scheduled, 127).received)
        val atContractDate = settleStreaming(scheduled, 128)
        assertEquals(55, atContractDate.received)
        assertEquals(0, settleStreaming(atContractDate.remaining, 129).received)
        assertNull(film.recognizeTheatricalOttBonus().payment)
    }
}
