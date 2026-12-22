package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionScheduleTest {
    private fun movie(id: String, day: Int? = null) = ProductionSlot(
        id, Production(FilmPlan(id, Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 150), false, 42),
        stage = 3, releaseDay = day
    )

    @Test fun switchingAndReschedulingDoesNotOverwriteOtherMovies() {
        val initial = ProductionSlots(listOf(movie("A", 14), movie("B", 150), movie("C", 300)), "A")
        val selected = initial.select("C")
        val changed = selected.save(selected.selected!!.copy(releaseDay = 310), 1000, 0)
        assertEquals(14, changed.select("A").selected!!.releaseDay)
        assertEquals(150, changed.select("B").selected!!.releaseDay)
        assertEquals(310, changed.select("C").selected!!.releaseDay)
        assertEquals(300, initial.select("C").selected!!.releaseDay)
    }

    @Test fun completingOneMovieRetainsOtherDates() {
        val remaining = ProductionSlots(listOf(movie("A", 14), movie("B", 150)), "A").remove("A")
        assertEquals(150, remaining.selected!!.releaseDay)
        assertNull(movie("New").releaseDay)
    }

    @Test fun noAvailableScreensMeansNoTheatricalGross() {
        val career = Career()
        val production = movie("A", 14).production
        val forecast = ReleaseMarketCalendar(releases = listOf(AnnouncedRelease("r", "Rival", 14, "Telugu", 90, 100)))
            .forecast(14, "Telugu", production.plan.cast.appeal, 100)
        val result = EmpireEngine.finishWithRights(career, production, null, emptyMap(), null, forecast).second
        assertEquals(0, result.gross)
    }
    @Test fun dashboardTimelineUsesActualStageWorkloadAndReleaseBooking() {
        val premise = "A superhero battles aliens in space."
        val brief = OriginalStoryPlanner.generate(premise, Genre.ACTION)
        val film = Production(FilmPlan("Original", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 2000), false, 42,
            originalPremise = premise, originalBrief = brief)
        val start = film.timelineSnapshot(0, film.duration(0), 0, null)
        assertEquals(0f, start.productionFraction, 0f)
        assertEquals(film.duration(0), start.stageDaysLeft)
        assertEquals(brief.days.sum() + film.plan.creativeControl.preproductionDaysAdjustment, start.forecastReleaseDay)
        val event = EmpireEventCatalog.all.first { it.stage == EventStage.SHOOTING }
        val delayed = film.copy(eventLedger = EventLedger(decisions = listOf(EventDecision(event.id, "fixture", 100, 0, 0, 6))))
        val shootDays = film.duration(1) + 6
        val shooting = delayed.timelineSnapshot(1, 100 + shootDays, 100, null)
        assertEquals(0f, shooting.stageFraction, 0f)
        assertEquals(6, shooting.stageDelayDays)
        assertEquals(1f, shooting.phaseFraction(0), 0f)
        val halfway = delayed.timelineSnapshot(1, 100 + shootDays, 100 + shootDays / 2, null)
        assertTrue(halfway.productionFraction > shooting.productionFraction)
        assertEquals((shootDays / 2).toFloat() / shootDays, halfway.phaseFraction(1), .0001f)
        val release = delayed.timelineSnapshot(3, 200, 200, 240)
        assertEquals(1f, release.productionFraction, 0f)
        assertEquals(0f, release.phaseFraction(3), 0f)
        assertEquals(40, release.daysToRelease)
        assertEquals(240, release.forecastReleaseDay)
        assertEquals(220, delayed.timelineSnapshot(3, 220, 205, 210).forecastReleaseDay)
    }
}
