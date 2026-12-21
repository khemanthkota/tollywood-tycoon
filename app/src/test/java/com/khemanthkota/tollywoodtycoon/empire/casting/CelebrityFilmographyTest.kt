package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    @Test fun retiredPerformersOnlyAppearAsCameosAndAreCreditedInTheirProfile() {
        val rosterSeed = 42
        val (day, market) = generateSequence(35 * 365) { it + 91 }.take(170)
            .map { it to GenerationalRoster.onDay(it, rosterSeed) }
            .first { (_, roster) -> roster.directors.isNotEmpty() && roster.specialAppearances.any { !it.requiresScouting } }
        val retired = market.specialAppearances.first { !it.requiresScouting }
        val director = market.directors.first()
        val rival = EmpireMarket.initialRivals.first { it.preferredGenre == Genre.COMEDY }
        val credits = requireNotNull(rivalFilmCredit(rival, day, 7, 600, 440, rosterSeed,
            GenerationalRoster(emptyList(), listOf(director), listOf(retired))))

        assertNull(credits.credits.leadActor)
        assertNull(credits.credits.leadActress)
        assertEquals(listOf(RivalSupportingCredit(retired, SupportingRole.SUPPORTING, true)), credits.supportingCast)
        val profileEntry = retired.profile().careerCredits(emptyList(), listOf(credits)).first()
        assertEquals("Special appearance", profileEntry.role)
        assertEquals(day, profileEntry.day)
    }

    @Test fun changingTheLiveCastingPoolCannotRecastTheSharedArchive() {
        val rival = EmpireMarket.initialRivals.first()
        val original = rivalFilmCredit(rival, -18, 821, 300, 315)
        val withLiveRules = rivalFilmCredit(rival, -18, 821, 300, 315, rosterSeed = 42,
            market = GenerationalRoster(emptyList(), emptyList()), form = { 3 })
        assertEquals(original, withLiveRules)
        assertTrue(requireNotNull(original).supportingCast.isEmpty())
    }

    @Test fun seniorPerformersAreEligibleForAnotherLeadWhileWorking() {
        val rosterSeed = 42
        val (day, market) = generateSequence(25 * 365) { it + 91 }.take(140)
            .map { it to GenerationalRoster.onDay(it, rosterSeed) }
            .first { (whenInCareer, roster) ->
                roster.directors.isNotEmpty() && roster.performers.any {
                    it.role == LeadRole.ACTOR && !it.requiresScouting &&
                        careerStage(it, whenInCareer, rosterSeed, 3) == TalentCareerStage.SENIOR
                }
            }
        val senior = market.performers.first {
            it.role == LeadRole.ACTOR && !it.requiresScouting &&
                careerStage(it, day, rosterSeed, 3) == TalentCareerStage.SENIOR
        }
        val rival = EmpireMarket.initialRivals.first()
        val release = requireNotNull(rivalFilmCredit(rival, day, 17, 600, 440, rosterSeed,
            GenerationalRoster(listOf(senior), listOf(market.directors.first())), form = { 3 }))
        assertEquals(senior, release.credits.leadActor)
    }

}
