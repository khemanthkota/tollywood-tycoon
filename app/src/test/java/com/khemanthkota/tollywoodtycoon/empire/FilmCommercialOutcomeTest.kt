package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilmCommercialOutcomeTest {
    @Test fun theatricalVerdictWaitsUntilTheLastCollectionDay() {
        val forecast = FilmResult("Theatrical film", 72, 500, 0, 220, 180, 0, actualReleaseDay = 100)
        val opening = ExhibitionRun.open(forecast)
        val run = requireNotNull(opening.exhibition)
        val penultimate = run.collect(opening, 100 + ExhibitionRun.DURATION - 2)
        val ended = run.collect(opening, 100 + ExhibitionRun.DURATION - 1)

        assertNull(opening.commercialOutcome)
        assertNull(penultimate.commercialOutcome)
        assertEquals(FilmCommercialOutcome.HIT, ended.commercialOutcome)
        assertEquals(
            listOf(2),
            orderedMovieIndices(listOf(opening, penultimate, ended), null, MovieLibraryOrder.RECENT, FilmCommercialOutcome.HIT)
        )
    }

    @Test fun filmsWithoutAnActiveTheatricalRunKeepTheirImmediateVerdict() {
        val direct = FilmResult("Streaming film", 68, 0, 300, 300, 150, 0)
        val legacy = FilmResult("Legacy film", 72, 600, 100, 250, 250, 0)
        assertEquals(FilmCommercialOutcome.BLOCKBUSTER, direct.commercialOutcome)
        assertEquals(FilmCommercialOutcome.BREAK_EVEN, legacy.commercialOutcome)
    }
}
