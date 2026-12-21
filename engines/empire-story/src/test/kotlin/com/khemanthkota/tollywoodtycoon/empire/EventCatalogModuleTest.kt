package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class EventCatalogModuleTest {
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


}
