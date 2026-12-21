package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class TalentModuleTest {
    @Test fun persistedRosterIdsAndGenreOrderStayStable() {
        assertEquals(0, Talent.valueOf("NEWCOMER").ordinal)
        assertEquals(6, Talent.valueOf("KIRAN_TELAGAM").ordinal)
        assertEquals(2, Director.valueOf("PREMIUM").ordinal)
        assertEquals(listOf("ACTION", "COMEDY", "ROMANCE", "THRILLER", "DRAMA"), Genre.entries.map { it.name })
        assertEquals(50, Talent.entries.take(100).count { it.role == LeadRole.ACTOR })
        assertEquals(50, Talent.entries.take(100).count { it.role == LeadRole.ACTRESS })
    }

    @Test fun skillRatingsAndDirectorTermsRemainBounded() {
        Talent.entries.forEach { talent ->
            val ratings = talent.performanceRatings()
            assertEquals(10, ratings.size)
            assertEquals(talent.skill, ratings.first().score)
            assertEquals(talent.appeal, ratings.last().score)
            assertTrue(ratings.all { it.score in 0..100 })
        }
        Director.entries.forEach { director ->
            assertEquals(6, director.directionRatings().size)
            assertEquals(director.skill, director.directionRatings().first().score)
            assertTrue(director.directionRatings().all { it.score in 0..100 })
        }
        val director = Director.DEBUT
        assertEquals(director.fee * 80 / 100, DirectorCreativeControl.PRODUCER.directorFee(director))
        assertEquals(director.fee * 120 / 100, DirectorCreativeControl.DIRECTOR.directorFee(director))
        assertEquals(DirectorCreativeControl.SHARED, DirectorCreativeControl.fromSave("UNKNOWN"))
    }

    @Test fun contractSigningBookingAndCompletionChargeOnce() {
        val contract = TalentContract("c", "actor", "studio", ContractType.PROFIT_SHARE,
            remainingFilms = 2, fee = 40, advance = 10, profitShare = 10, expiresDay = 100)
        val signed = ContractLedger(mapOf("studio" to 200)).sign(contract, 0)
        assertEquals(190, signed.cash.getValue("studio"))
        val booked = signed.book("c", "film", 5, 20)
        assertEquals(150, booked.cash.getValue("studio"))
        assertTrue(runCatching { booked.book("c", "film2", 6, 21) }.isFailure)
        assertTrue(runCatching { booked.complete("c", "film", 100, 19) }.isFailure)
        val completed = booked.complete("c", "film", 100, 20)
        assertEquals(140, completed.cash.getValue("studio"))
        assertEquals(1, completed.contracts.single().remainingFilms)
        assertNull(completed.contracts.single().activeFilm)
        assertTrue(runCatching { completed.complete("c", "film", 100, 21) }.isFailure)
    }
}
