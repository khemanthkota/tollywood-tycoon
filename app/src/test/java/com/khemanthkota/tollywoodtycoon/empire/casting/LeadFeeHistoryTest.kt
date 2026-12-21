package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Test

class LeadFeeHistoryTest {
    @Test fun mostRecentKnownLeadFeeCapsStandardSupportingQuotes() {
        val actor = Talent.STAR
        val playerFilm = FilmResult("Return Ticket", 80, 500, 0, 250, 200, 0, actualReleaseDay = 24,
            credits = FilmCredits(actor, null, Director.DEBUT, actorFeeLakh = 90))
        val olderRival = RivalFilmCredit(20, "Lotus Films", "The Courtyard", Genre.DRAMA, 300, 500, 10, 80,
            FilmCredits(actor, null, Director.DEBUT, actorFeeLakh = 120))
        val newerUnknown = playerFilm.copy(actualReleaseDay = 26, credits = FilmCredits(actor, null, Director.DEBUT))
        val save = Save(career = Career(seed = 17), gameDay = 28, history = listOf(playerFilm, newerUnknown),
            rivalFilmCredits = listOf(olderRival))

        assertEquals(90, save.lastPaidLeadFee(actor))
        assertEquals(24, save.quoteSupportingCast(SupportingRole.SUPPORTING, actor).feeLakh)
        assertEquals(29, save.quoteSupportingCast(SupportingRole.ANTAGONIST, actor).feeLakh)
        assertEquals(120, save.copy(rivalFilmCredits = listOf(olderRival.copy(day = 27))).lastPaidLeadFee(actor))
    }
}
