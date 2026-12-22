package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Test
import org.junit.Assert.*

class EmpireLifetimeAndPosterTest {
    @Test fun openingPeriodGrossUsesOnlyElapsedRecordedDays() {
        val film = FilmResult("Opening", 77, 0, 0, 0, 200, 0,
            exhibition = ExhibitionRun(700, 350))
        assertNull(film.openingPeriodGross(1))
        assertNull(film.commercialOutcome)
        val firstDay = film.copy(gross = 30, exhibition = film.exhibition!!.copy(daysCollected = 1))
        assertEquals(30L, firstDay.openingPeriodGross(1))
        assertNull(firstDay.openingPeriodGross(3))
        val week = film.copy(gross = 100, exhibition = film.exhibition!!.copy(daysCollected = 7,
            recordedDailyGross = listOf(30, 20, 10, 10, 10, 10, 10)))
        assertEquals(30L, week.openingPeriodGross(1))
        assertEquals(60L, week.openingPeriodGross(3))
        assertEquals(100L, week.openingPeriodGross(7))
        val legacy = week.copy(exhibition = week.exhibition!!.copy(recordedDailyGross = listOf(10)))
        assertNull(legacy.openingPeriodGross(1))
        assertNull(legacy.openingPeriodGross(3))
        assertEquals(100L, legacy.openingPeriodGross(7))
        assertNull(week.copy(exhibition = null).openingPeriodGross(1))
    }

    @Test fun lateRightsCanTurnFilmIntoHit() {
        val film = FilmResult("Action", 76, 650, 0, 650, 600, 0, genre = Genre.ACTION)
        assertFalse(EmpireMastery.isHit(film))
        val sold = film.copy(rights = 100, revenue = 750, ottSold = true)
        assertTrue(EmpireMastery.isHit(sold))
        assertEquals(Genre.ACTION, sold.genre)
        assertEquals(150, sold.profit)
        assertFalse(EmpireMastery.isHit(sold.copy(quality = 59)))
    }
    @Test fun finalCostCanChangeHitVerdict() {
        val film = FilmResult("Action", 60, 710, 0, 710, 600, 0)
        assertFalse(EmpireMastery.isHit(film))
        assertTrue(EmpireMastery.isHit(film.copy(cost = 590)))
    }
    @Test fun posterReusesBackdropsBasedOnStoryAndSavedGenre() {
        val film = FilmResult("Action", 77, 300, 100, 235, 200, 0, genre = Genre.ACTION)
        assertEquals(EmpirePosterBackdrop.CITY, film.posterBackdrop())
        assertEquals(EmpirePosterBackdrop.CITY, film.copy(genre = null).posterBackdrop())
        assertEquals(EmpirePosterBackdrop.COUNTRYSIDE,
            film.copy(posterPremise = "A musician returns to the village.").posterBackdrop())
        assertEquals(EmpirePosterBackdrop.MARKET, film.copy(posterStory = StoryScript.FREE_PARKING).posterBackdrop())
        assertEquals(EmpirePosterBackdrop.COUNTRYSIDE, film.copy(posterStory = StoryScript.RIVER_HOUSE).posterBackdrop())
        assertEquals(EmpirePosterBackdrop.ORBIT,
            film.copy(posterGenre = StoryGenre.SCI_FI, posterStory = StoryScript.RIVER_HOUSE).posterBackdrop())
        assertEquals(EmpirePosterBackdrop.PERIOD,
            film.copy(posterGenre = StoryGenre.HISTORICAL, posterStory = StoryScript.FREE_PARKING).posterBackdrop())
    }
}
