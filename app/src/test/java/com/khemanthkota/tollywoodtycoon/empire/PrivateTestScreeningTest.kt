package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateTestScreeningTest {
    @Test fun screeningRequiresAReadyRoughCutAndProtectsProductionReserves() {
        val save = roughCut()
        assertNull(PrivateTestScreening.arrange(save.copy(stage = 1), 100))
        assertNull(PrivateTestScreening.arrange(save.copy(gameDay = 79), 100))
        assertNull(PrivateTestScreening.arrange(save.copy(pending = save.pending?.copy(eventLedger = EventLedger())), 100))
        assertNull(PrivateTestScreening.arrange(save, PrivateTestScreening.FEE.toLong() - 1))
        val arranged = checkNotNull(PrivateTestScreening.arrange(save, PrivateTestScreening.FEE.toLong()))
        val movie = checkNotNull(arranged.pending)
        assertEquals(checkNotNull(save.pending).eventLedger.totalCost + PrivateTestScreening.FEE, movie.eventLedger.totalCost)
        assertTrue(PrivateTestScreening.wasBooked(movie))
        assertNull(PrivateTestScreening.arrange(arranged, 100))
        assertEquals(100, EmpireEventCatalog.all.size)
    }

    @Test fun screeningAndQueuedFeedbackSurviveExistingSaveFormat() {
        val arranged = checkNotNull(PrivateTestScreening.arrange(roughCut(), 100))
        val movie = checkNotNull(arranged.pending)
        val restored = EmpireEventPersistence.decode(EmpireEventPersistence.encode(movie.eventLedger))
        assertEquals(movie.eventLedger, restored)
        val reviewId = checkNotNull(restored.pendingId)
        assertEquals("Screening feedback: pacing", EmpireEventCatalog.find(reviewId)?.title)
        assertTrue(checkNotNull(PrivateTestScreening.feedback(reviewId)).contains("climax"))
        val event = checkNotNull(EmpireEventCatalog.find(reviewId))
        val keep = event.choices.first { it.cost == 0 }
        val noRevision = arranged.resolveProductionEvent(event, keep, 0)
        assertEquals(arranged.stageReadyDay, noRevision.stageReadyDay)
        assertNull(PrivateTestScreening.arrange(noRevision, 100))
    }

    @Test fun revisionUsesExistingCashScheduleAndRightsMechanics() {
        val offer = RightsOffer("StreamVista", RightsCategory.OTT, 150)
        val original = roughCut().copy(ottOffers = listOf(RightsNegotiation(offer)))
        val arranged = checkNotNull(PrivateTestScreening.arrange(original, 100))
        val queued = checkNotNull(arranged.pending)
        val feedback = checkNotNull(EmpireEventCatalog.find(checkNotNull(queued.eventLedger.pendingId)))
        val revision = feedback.choices.maxBy { it.cost }
        assertTrue(runCatching { arranged.resolveProductionEvent(feedback, revision, revision.cost - 1) }.isFailure)
        val revised = arranged.resolveProductionEvent(feedback, revision, revision.cost)
        val completed = checkNotNull(revised.pending)
        assertEquals(original.stageReadyDay + revision.delay, revised.stageReadyDay)
        assertEquals(original.releaseDay?.plus(revision.delay), revised.releaseDay)
        assertTrue(revised.ottOffers.single().offer.guaranteedLakh > offer.guaranteedLakh)
        val signed = arranged.copy(ottDeal = offer).resolveProductionEvent(feedback, revision, revision.cost)
        assertEquals(offer, signed.ottDeal)
        assertEquals(arranged.ottOffers, signed.ottOffers)

        val before = EmpireEngine.finish(original.career, checkNotNull(original.pending)).second
        val after = EmpireEngine.finish(revised.career, completed).second
        assertEquals(before.cost + PrivateTestScreening.FEE + revision.cost, after.cost)
        assertEquals(before.delay + revision.delay, after.delay)
        assertTrue(after.quality > before.quality)
    }

    private fun roughCut(): Save {
        val production = Production(FilmPlan("Rough Cut", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 200), false, 42)
        val target = EmpireEventFrequency.target(EventStage.POSTPRODUCTION, production.plan.budget, production.seed)
        var ledger = EventLedger()
        repeat(target) { index ->
            val event = checkNotNull(EmpireEventCatalog.next(EventStage.POSTPRODUCTION, ledger, production.seed, 70 + index))
            ledger = ledger.queue(event).resolve(event, event.choices.first { it.cost == 0 }.id, 70 + index, 0)
        }
        return Save(pending = production.copy(eventLedger = ledger), stage = 2, gameDay = 80, stageReadyDay = 80, releaseDay = 83)
    }
}
