package com.khemanthkota.tollywoodtycoon.empire
import org.junit.Assert.*
import org.junit.Test
class RightsContractModuleTest {
    private val offer = RightsOffer("Stream A",RightsCategory.OTT,200,50,500)
    @Test fun guaranteedAndConditionalRevenue() {
        val book = RightsBook().accept(offer)
        assertEquals(200L,book.guaranteedRevenue)
        assertEquals(200L,book.totalRevenue(499))
        assertEquals(250L,book.totalRevenue(500))
    }
    @Test(expected=IllegalArgumentException::class) fun cannotSellSameRightsTwice() {
        RightsBook().accept(offer).accept(offer.copy(buyer="Stream B"))
    }
    @Test fun surprisesAreReproducibleAndVaried() {
        assertEquals(ReleaseSurprises.outcome(42,70),ReleaseSurprises.outcome(42,70))
        assertEquals(AudienceSurprise.values().toSet(),(0..999).map { ReleaseSurprises.outcome(it,70) }.toSet())
    }
    @Test fun counterOfferRetainsValuationAndExpiresOnDueDay() {
        val offer = RightsOffer("Stream A", RightsCategory.OTT, 200)
        val deal = RightsNegotiation(offer, expiresDay = 15, basis = OttQuoteBasis(200, 120, 150))
        assertTrue(deal.isOpenOn(14))
        assertFalse(deal.isOpenOn(15))
        val counter = deal.counter(220, 80)
        assertEquals(220, counter.offer.guaranteedLakh)
        assertEquals(OttQuoteBasis(220, 150), counter.basis)
        val (accepted, book) = counter.accept(RightsBook())
        assertEquals(DealStatus.ACCEPTED, accepted.status)
        assertEquals(220L, book.guaranteedRevenue)
    }

    @Test fun commercialThresholdsAndBonusContractRemainStable() {
        assertNull(FilmCommercialOutcome.classify(0, 0))
        assertEquals(FilmCommercialOutcome.DISASTER, FilmCommercialOutcome.classify(-60, 100))
        assertEquals(FilmCommercialOutcome.FLOP, FilmCommercialOutcome.classify(-30, 100))
        assertEquals(FilmCommercialOutcome.BREAK_EVEN, FilmCommercialOutcome.classify(0, 100))
        assertEquals(FilmCommercialOutcome.HIT, FilmCommercialOutcome.classify(20, 100))
        assertEquals(FilmCommercialOutcome.BLOCKBUSTER, FilmCommercialOutcome.classify(100, 100))
        val bonus = requireNotNull(TheatricalOttBonus.from(RightsOffer("Stream A", RightsCategory.OTT, 200, 50, 500, 56), 100))
        assertEquals(TheatricalOttBonus("Stream A", 500, 50, 156), bonus)
        assertEquals(bonus, TheatricalOttBonus.decode(bonus.encode()))
    }
}
