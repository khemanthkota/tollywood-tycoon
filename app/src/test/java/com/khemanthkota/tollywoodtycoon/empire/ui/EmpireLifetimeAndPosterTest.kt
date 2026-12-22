package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Test
import org.junit.Assert.*

class EmpireLifetimeAndPosterTest {
    @Test fun careerAwardsUseSettledResultsAndFullCosts() {
        val live = FilmResult("Live", 90, 800, 0, 500, 100, 0,
            exhibition = ExhibitionRun(800, 500, daysCollected = 1))
        val first = live.copy(title = "Settled", exhibition = null, revenue = 101)
        val loss = first.copy(title = "Loss", revenue = 102,
            performance = FilmPerformance(100, 50, null, null, null, null, null, null, false, 45, prepaidStoryRights = 10))
        val base = Save(career = Career(completed = 7), history = listOf(live, loss))
        fun earned(save: Save, id: String) = save.careerAwards().first { it.id == id }.earned
        assertFalse(earned(base, "first_profit"))
        assertFalse(earned(base, "blockbuster"))
        assertTrue(base.technologyAchievements().isEmpty())
        val released = base.copy(history = base.history + first, career = base.career.copy(completed = 8))
        assertTrue(earned(released, "first_profit"))
        assertEquals(setOf("cinematography"), released.technologyAchievements())
        assertTrue(released.hasNewCareerAward(base))
        assertFalse(released.hasNewCareerAward(released))
        val veteran = released.copy(career = released.career.copy(completed = 10, genreHits = mapOf(Genre.ACTION to 3)))
        assertEquals(setOf("cinematography", "technical"), veteran.technologyAchievements())
        assertTrue(earned(veteran, "genre_specialist"))
        val settled = released.copy(history = listOf(live.copy(exhibition = null), loss, first))
        assertTrue(earned(settled, "blockbuster"))
    }

    @Test fun finalExhibitionSettlementUnlocksAwardAndSurvivesReload() {
        val run = ExhibitionRun(280, 140)
        val film = run.collect(FilmResult("Career regression", 90, 0, 0, 0, 100, 0,
            actualReleaseDay = 0, genre = Genre.ACTION, exhibition = run), 26)
        val before = Save(career = Career(cash = 1000, completed = 1, seed = 42),
            history = listOf(film), gameDay = 26)
        assertFalse(before.careerAwards().first { it.id == "first_profit" }.earned)
        val restored = CareerSaveCodec.decode(CareerSaveCodec.encode(before, CashJournal())).save
        assertEquals(before.careerAwards(), restored.careerAwards())
        val settlement = checkNotNull(restored.settleStudioDay(27))
        val settled = settlement.save
        assertTrue(settled.history.single().exhibition!!.complete)
        assertEquals(280, settled.history.single().gross)
        assertEquals(140, settled.history.single().revenue)
        assertEquals(restored.career.cash.toLong() + settlement.cashMovements.sumOf { it.second }, settled.career.cash.toLong())
        assertTrue(settled.hasNewCareerAward(restored))
        val afterReload = CareerSaveCodec.decode(CareerSaveCodec.encode(settled, CashJournal())).save
        assertEquals(settled.careerAwards(), afterReload.careerAwards())
        assertFalse(afterReload.hasNewCareerAward(settled))
    }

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
