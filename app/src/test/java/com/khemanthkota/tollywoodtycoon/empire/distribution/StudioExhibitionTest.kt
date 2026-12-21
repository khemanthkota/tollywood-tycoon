package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioExhibitionTest {
    private val theaters = listOf(
        StudioTheater("Purchased cinema", TheaterAcquisition.PURCHASE, 0),
        StudioTheater("New cinema", TheaterAcquisition.BUILD, 120)
    )

    @Test fun openingDatesAndTheatricalBookingsLimitStudioScreens() {
        val theatrical = FilmResult("Premiere", 70, 200, 0, 90, 100, 0, actualReleaseDay = 120)
        val streaming = theatrical.copy(title = "Streaming premiere", gross = 0)
        assertEquals(0, StudioExhibition.availableScreens(120, emptyList(), emptyList(), false))
        assertEquals(1, StudioExhibition.availableScreens(119, theaters, emptyList(), false))
        assertEquals(2, StudioExhibition.availableScreens(120, theaters, listOf(streaming), false))
        assertEquals(0, StudioExhibition.availableScreens(120, theaters, emptyList(), true))
        assertEquals(0, StudioExhibition.availableScreens(120, theaters, listOf(theatrical), false))
        assertEquals(0, StudioExhibition.availableScreens(126, theaters, listOf(theatrical), false))
        assertEquals(2, StudioExhibition.availableScreens(127, theaters, listOf(theatrical), false))
    }

    @Test fun newReleasesCanBookOnlyThePrivateScreensNotAlreadyRequested() {
        val film = FilmResult("Limited premiere", 72, 200, 0, 90, 100, 0, actualReleaseDay = 120)
        val publicOnly = ExhibitionRun.open(film, ReleaseForecast(120, emptyList(), emptyList(), 1.0, 100, .65))
        val mixed = ExhibitionRun.open(film, ReleaseForecast(120, emptyList(), emptyList(), 1.0, 100, .65, 1))
        assertEquals(2, StudioExhibition.availableScreens(120, theaters, listOf(publicOnly), false))
        assertEquals(1, StudioExhibition.availableScreens(120, theaters, listOf(mixed, publicOnly), false))
        assertEquals(0, StudioExhibition.availableScreens(120, theaters, listOf(mixed, mixed), false))
        assertEquals(2, StudioExhibition.availableScreens(127, theaters, listOf(mixed, mixed), false))
    }

    @Test fun reservedScreensKeepTheatricalReleasePossibleWhenPublicScreensAreFull() {
        val day = 5
        val region = "Telugu"
        val calendar = ReleaseMarketCalendar(releases = listOf(
            AnnouncedRelease("rival", "Rival film", day, region, 90, 100)
        ))
        val career = Career()
        val production = EmpireEngine.start(career, FilmPlan("Premiere", Genre.ROMANCE, Talent.STAR, Director.EXPERIENCED, 500))
        val appeal = production.plan.cast.appeal
        val publicForecast = calendar.forecast(day, region, appeal, 100)
        assertEquals(publicForecast, calendar.forecast(day, region, appeal, 100, studioScreens = 0))
        val privateForecast = calendar.forecast(day, region, appeal, 100, studioScreens = 2)
        assertEquals(0, publicForecast.availableScreens)
        assertEquals(2, privateForecast.availableScreens)
        assertEquals(2, privateForecast.studioScreens)
        assertTrue(privateForecast.occupancy > 0)
        val publicRelease = EmpireEngine.finishWithRights(career, production, null, emptyMap(), rightsBook = RightsBook(), forecast = publicForecast).second
        val privateRelease = EmpireEngine.finishWithRights(career, production, null, emptyMap(), rightsBook = RightsBook(), forecast = privateForecast).second
        assertEquals(0, publicRelease.gross)
        assertTrue(privateRelease.gross > 0)
        assertEquals(publicRelease.cost, privateRelease.cost)
        val streaming = RightsBook().accept(RightsOffer("Platform", RightsCategory.OTT, 150, directStreaming = true))
        assertEquals(0, EmpireEngine.finishWithRights(career, production, null, emptyMap(), rightsBook = streaming, forecast = privateForecast).second.gross)
    }
}
