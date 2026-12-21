package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Test
import org.junit.Assert.*

class EmpireEventCoverageTest {
    @Test fun everyCatalogChoiceResolvesExactlyOnce() {
        assertEquals(100, EmpireEventCatalog.all.size)
        assertEquals(300, EmpireEventCatalog.all.flatMap { it.choices }.map { it.label }.toSet().size)
        for (event in EmpireEventCatalog.all) {
            assertEquals(3, event.choices.map { Triple(it.cost, it.quality, it.delay) }.toSet().size)
            assertTrue(event.choices.any { it.cost == 0 })
            for (choice in event.choices) {
                val queued = EventLedger().queue(event)
                val resolved = queued.resolve(event, choice.id, 12, choice.cost)
                assertNull(resolved.pendingId)
                assertEquals(choice.cost, resolved.totalCost)
                assertEquals(choice.quality, resolved.qualityDelta)
                assertEquals(choice.delay, resolved.delayDays)
                assertEquals(event.id, resolved.decisions.single().eventId)
                assertTrue(runCatching { resolved.queue(event) }.isFailure)
                if (choice.cost > 0) {
                    assertTrue(runCatching {
                        queued.resolve(event, choice.id, 12, choice.cost - 1)
                    }.isFailure)
                }
            }
        }
    }

    @Test fun stageFrequencyCanBeExhaustedWithoutRepeatingEvents() {
        val counts = listOf(20, 30, 20, 15, 15)
        EventStage.values().forEachIndexed { index, stage ->
            assertEquals(counts[index], EmpireEventCatalog.all.count { it.stage == stage })
            for (seed in 0..20) {
                var ledger = EventLedger()
                val target = EmpireEventFrequency.target(stage, 800, seed)
                repeat(target) { day ->
                    val event = requireNotNull(EmpireEventCatalog.next(stage, ledger, seed, day))
                    assertEquals(stage, event.stage)
                    ledger = ledger.queue(event)
                    assertNull(EmpireEventCatalog.next(stage, ledger, seed, day))
                    ledger = ledger.resolve(event, event.choices.minByOrNull { it.cost }!!.id, day, 800)
                }
                assertEquals(0, EmpireEventFrequency.remaining(stage, ledger, 800, seed))
                assertEquals(target, ledger.decisions.map { it.eventId }.toSet().size)
            }
        }
    }

    @Test fun schedulingRequiresMultipleDecisionsAndSeparatesReleaseStages() {
        var movie = Production(FilmPlan("Schedule", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 800), false, 42)
        assertNull(ProductionEventSchedule.due(0, movie, 0, 15))
        for ((stage, deadline) in listOf(15, 60, 80, 80).withIndex()) {
            var readyDay = deadline
            while (!ProductionEventSchedule.complete(stage, movie)) {
                val event = requireNotNull(ProductionEventSchedule.due(stage, movie, readyDay, readyDay, readyDay))
                if (event.stage == EventStage.DISTRIBUTION) {
                    assertNull(ProductionEventSchedule.due(stage, movie, readyDay, readyDay))
                    assertNull(ProductionEventSchedule.due(stage, movie, readyDay, readyDay, readyDay + 1))
                }
                val queued = movie.copy(eventLedger = movie.eventLedger.queue(event))
                assertNull(ProductionEventSchedule.due(stage, queued, readyDay + 1, readyDay, readyDay))
                val choice = event.choices.first()
                movie = queued.copy(eventLedger = queued.eventLedger.resolve(event, choice.id, readyDay, 800))
                readyDay += choice.delay
            }
            assertNull(ProductionEventSchedule.due(stage, movie, readyDay, readyDay, readyDay))
        }
        val stages = movie.eventLedger.decisions.map { EmpireEventCatalog.find(it.eventId)!!.stage }
        assertEquals(stages.sortedBy { it.ordinal }, stages)
        EventStage.values().forEach { stage -> assertTrue(stages.count { it == stage } > 1) }
    }

    @Test fun everyEventCanSurfaceThroughTheProductionSchedule() {
        val reached = mutableSetOf<String>()
        for (seed in 0 until 120) {
            var movie = Production(
                FilmPlan("Scheduled film", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 800),
                event = false,
                seed = seed
            )
            var deadline = 15
            for (stage in 0..3) {
                var remaining = EmpireEventFrequency.target(
                    ProductionEventSchedule.stages(stage).first(), movie.plan.budget, seed
                )
                if (stage == 3) remaining += EmpireEventFrequency.target(EventStage.DISTRIBUTION, movie.plan.budget, seed)
                repeat(remaining) {
                    val event = requireNotNull(ProductionEventSchedule.due(stage, movie, deadline, deadline, deadline))
                    val choice = event.choices.first { it.cost == 0 }
                    val ledger = movie.eventLedger.queue(event).resolve(event, choice.id, deadline, 0)
                    movie = movie.copy(eventLedger = ledger)
                    deadline += choice.delay
                    reached += event.id
                }
                assertTrue(ProductionEventSchedule.complete(stage, movie))
                deadline += when (stage) { 0 -> 45; 1 -> 20; else -> 0 }
            }
        }
        assertEquals(EmpireEventCatalog.all.map { it.id }.toSet(), reached)
    }

    @Test fun matchingManagerOnlyRecommendsAnAffordableChoice() {
        val event = EmpireEventCatalog.all.first { it.stage == EventStage.SHOOTING }
        val manager = StudioManager("line-producer", Department.PRODUCTION, 80, 80, 10)
        assertNull(event.managerChoice(listOf(manager.copy(department = Department.TALENT)), 20))
        assertEquals(0, requireNotNull(event.managerChoice(listOf(manager), 0)).cost)
        assertTrue(requireNotNull(event.managerChoice(listOf(manager), 5)).cost <= 5)
    }

    @Test fun resolutionChangesUnsignedOffersScheduleAndFinalResult() {
        val event = ProductionEvent("test", EventStage.MARKETING, "Trailer mix", listOf(
            EventChoice("finish", "Remix the trailer", 12, 5, 3)
        ))
        val choice = event.choices.single()
        val movie = Production(FilmPlan("Forecast", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 200), false, 42)
        val offer = RightsOffer("ScreenStream", RightsCategory.OTT, 100, theatricalWindowDays = 28)
        val open = RightsNegotiation(offer)
        val rejected = open.copy(status = DealStatus.WALKED_AWAY)
        val before = Save(pending = movie.copy(eventLedger = movie.eventLedger.queue(event)), stage = 3,
            gameDay = 80, stageReadyDay = 79, releaseDay = 82, ottOffers = listOf(open, rejected))

        assertTrue(runCatching { before.resolveProductionEvent(event, choice, 11) }.isFailure)
        val after = before.resolveProductionEvent(event, choice, 12)
        val completed = requireNotNull(after.pending)
        assertEquals(83, after.stageReadyDay)
        assertEquals(85, after.releaseDay)
        assertEquals(movie.releaseAppeal() + 5, completed.releaseAppeal())
        assertEquals(110, after.ottOffers[0].offer.guaranteedLakh)
        assertEquals(rejected, after.ottOffers[1])
        assertEquals(before.career.cash, after.career.cash)
        assertEquals(212L, ProductionSlot("parked", completed).commitment().total)
        assertTrue(runCatching { after.resolveProductionEvent(event, choice, 12) }.isFailure)

        val withContract = before.copy(ottDeal = offer).resolveProductionEvent(event, choice, 12)
        assertEquals(offer, withContract.ottDeal)
        assertEquals(before.ottOffers, withContract.ottOffers)
        val original = EmpireEngine.finish(before.career, movie).second
        val released = EmpireEngine.finish(after.career, completed).second
        assertEquals(original.cost + 12, released.cost)
        assertEquals(original.quality + 5, released.quality)
        assertEquals(3, released.delay)
        assertEquals(completed.eventLedger.decisions, released.productionDecisions)
    }
}
