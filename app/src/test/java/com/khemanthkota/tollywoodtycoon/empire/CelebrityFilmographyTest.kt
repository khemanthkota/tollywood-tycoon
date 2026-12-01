package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrityFilmographyTest {
    @Test fun monthlyResultsAddCreditsWithoutChangingRivalCash() {
        val studios = EmpireMarket.initialRivals
        val (updated, credits) = StudioEvents.settleRivalMonth(studios, 31, 42)
        assertEquals(studios.size, credits.size)
        studios.zip(updated).zip(credits).forEach { (pair, credit) ->
            val (before, after) = pair
            assertEquals(before.cash + credit.profit, after.cash)
            assertEquals(before.name, credit.studio)
            assertEquals(credit, StudioEvents.settleRivalMonth(studios, 31, 42).second.first { it.studio == before.name })
            val profile = credit.credits.director.profile()
            assertTrue(profile.careerCredits(emptyList(), credits).any { it.day == 31 && it.studio == before.name })
        }
    }

    @Test fun studioLeadAndDirectorAppearAlongsideAnyPriorCredits() {
        val film = FilmResult("Our Test Film", 80, 470, 100, 300, 220, 0, actualReleaseDay = 45,
            genre = Genre.ROMANCE, credits = FilmCredits(Talent.NEWCOMER, Talent.ESTABLISHED, Director.DEBUT))
        for (profile in listOf(Talent.NEWCOMER.profile(), Talent.ESTABLISHED.profile(), Director.DEBUT.profile())) {
            val credit = profile.careerCredits(listOf(film), emptyList()).first()
            assertEquals(film.title, credit.title)
            assertEquals(FilmCommercialOutcome.HIT, credit.verdict)
            assertEquals(Genre.ROMANCE, credit.genre)
        }
    }
}
