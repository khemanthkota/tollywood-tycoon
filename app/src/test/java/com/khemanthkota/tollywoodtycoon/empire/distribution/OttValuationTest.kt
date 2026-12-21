package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OttValuationTest {
    @Test fun distinctFilmsAndPlatformGenreDemandProduceDifferentQuotes() {
        val action = production(genre = Genre.ACTION, cast = Talent.NEWCOMER)
        val thriller = production(genre = Genre.THRILLER, cast = Talent.STAR)
        val studio = Save(pending = action, stage = 0, stageReadyDay = 80)
        val base = OttValuation.openOffers(studio)
        val other = OttValuation.openOffers(studio.copy(
            pending = thriller, stage = 2, career = studio.career.copy(credibility = 90),
        ))
        assertTrue(other.last().offer.guaranteedLakh > base.last().offer.guaranteedLakh)
        assertTrue(base.last().offer.directStreaming)
        assertTrue(base[0].offer.theatricalWindowDays > 0)
        assertEquals(14, base[0].expiresDay)

        val establishedHistory = studio.copy(relationships = StudioRelationships().change("StreamVista", 50))
        assertTrue(OttValuation.openOffers(establishedHistory)[0].offer.guaranteedLakh > base[0].offer.guaranteedLakh)
        assertEquals(base[1], OttValuation.openOffers(establishedHistory)[1])
    }

    @Test fun liveQuotesRepriceFromStableBasisAndKeepSignedOrExpiredDeals() {
        val starter = Save(pending = production(), gameDay = 80, stageReadyDay = 80)
        val issued = starter.copy(ottOffers = OttValuation.openOffers(starter))
        val revised = OttValuation.reprice(issued.copy(stage = 2, crafts = mapOf(FilmCraft.EDITING to CraftInvestment.OUTSOURCED)))
        assertTrue(revised.ottOffers.first().offer.guaranteedLakh > issued.ottOffers.first().offer.guaranteedLakh)
        val reset = OttValuation.reprice(revised.copy(stage = 0, crafts = emptyMap()))
        assertEquals(issued.ottOffers, reset.ottOffers)
        val expired = OttValuation.reprice(issued.copy(gameDay = 94, stage = 3))
        assertEquals(issued.ottOffers, expired.ottOffers)
        val signedOffer = issued.ottOffers.first().offer
        val signed = issued.copy(ottDeal = signedOffer, stage = 3)
        assertEquals(signed, OttValuation.reprice(signed))
    }

    @Test fun counterTermsStayEffectiveWhenEstimatedProductionValueLaterMoves() {
        val studio = Save(pending = production(), gameDay = 80, stageReadyDay = 80)
        val offer = OttValuation.openOffers(studio).first()
        val agreedWindow = offer.changeTerms(offer.offer.copy(
            theatricalWindowDays = 28,
            guaranteedLakh = offer.offer.guaranteedLakh + 30,
        ))
        val revised = OttValuation.reprice(studio.copy(ottOffers = listOf(agreedWindow), stage = 3))
        assertEquals(28, revised.ottOffers.single().offer.theatricalWindowDays)
        assertTrue(revised.ottOffers.single().offer.guaranteedLakh > agreedWindow.offer.guaranteedLakh)
        val reverted = OttValuation.reprice(revised.copy(stage = 0)).ottOffers.single()
        assertEquals(agreedWindow, reverted)
    }

    @Test fun postTheatricalSaleAndExactDueCollectionCannotRepeat() {
        val film = FilmResult("First Feature", 70, 450, 0, 200, 200, 0, actualReleaseDay = 100, ottSold = false)
        val initial = Save(career = Career(cash = 500), gameDay = 107, history = listOf(film))
        val offer = PostReleaseStreaming.offers(film, 100, 107, false).first()
        val sold = checkNotNull(initial.acceptPostReleaseOtt(0, film, offer))
        assertNull(sold.acceptPostReleaseOtt(0, film, offer))
        assertEquals(500, sold.career.cash)
        assertEquals(offer.guaranteedLakh.toLong(), sold.accounts.taxableProfit)
        val due = sold.streamingPayments.single().dueDay
        assertEquals(156, due)
        assertEquals(0, settleStreaming(sold.streamingPayments, due - 1).received)
        val collection = settleStreaming(sold.streamingPayments, due)
        assertEquals(offer.guaranteedLakh, collection.received)
        val after = sold.copy(streamingPayments = collection.remaining, career = sold.career.copy(cash = sold.career.cash + collection.received))
        assertEquals(0, settleStreaming(after.streamingPayments, due).received)
        assertEquals(0, settleStreaming(after.streamingPayments, due + 1).received)
        assertEquals(sold.accounts, after.accounts)
        assertEquals(sold.history, after.history)
    }

    private fun production(genre: Genre = Genre.ACTION, cast: Talent = Talent.NEWCOMER) =
        Production(FilmPlan("Feature", genre, cast, Director.DEBUT, 440), false, seed = 42)
}
