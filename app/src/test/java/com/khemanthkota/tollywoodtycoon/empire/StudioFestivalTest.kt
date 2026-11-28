package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudioFestivalTest {
    private val film = FilmResult("Hillside", 90, 400, 0, 180, 100, 0, actualReleaseDay = 80)

    @Test fun entriesRespectWindowFundsAndOneEntryPerYear() {
        assertNull(StudioFestival.submit(249, film, emptyList(), 12))
        assertNull(StudioFestival.submit(250, film, emptyList(), 11))
        assertNull(StudioFestival.submit(250, film.copy(quality = 49), emptyList(), 12))
        assertNull(StudioFestival.submit(615, film, emptyList(), 12))
        val entered = requireNotNull(StudioFestival.submit(250, film, emptyList(), 12))
        assertNull(StudioFestival.submit(251, film, listOf(entered), 12))
        assertNull(StudioFestival.submit(306, film, emptyList(), 12))
    }

    @Test fun ceremonyIsDeterministicAndAResolvedEntryCannotBeReawarded() {
        val entered = requireNotNull(StudioFestival.submit(280, film, emptyList(), 12))
        assertEquals(entered, StudioFestival.resolve(329, entered))
        val result = StudioFestival.resolve(330, entered)
        assertEquals(FestivalResult.WINNER, result.result)
        assertEquals(result, StudioFestival.resolve(700, result))
        assertEquals(result, StudioFestival.resolve(365, entered))
        val weak = entered.copy(juryScore = 50)
        assertEquals(FestivalResult.NOT_SELECTED, StudioFestival.resolve(330, weak).result)
    }
}
