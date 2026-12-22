package com.khemanthkota.tollywoodtycoon.empire

/** Display-only schedule snapshot; does not advance the clock or settle a film. */
internal data class ProductionTimelineSnapshot(
    val stage: Int,
    val stageDaysLeft: Int,
    val stageDelayDays: Int,
    val stageFraction: Float,
    val productionFraction: Float,
    val forecastReleaseDay: Int,
    val daysToRelease: Int,
) {
    // Release is a decision/settlement, not elapsed shooting time.
    fun phaseFraction(index: Int): Float = when {
        index < stage -> 1f
        index > stage || index == 3 -> 0f
        else -> stageFraction
    }
}

internal fun Production.timelineSnapshot(stage: Int, readyDay: Int, gameDay: Int, releaseDay: Int?): ProductionTimelineSnapshot {
    val phase = stage.coerceIn(0, 3)
    val planned = (0..3).map { duration(it) }
    val stageEvents = ProductionEventSchedule.stages(phase)
    val delays = eventLedger.decisions.sumOf {
        if (EmpireEventCatalog.find(it.eventId)?.stage in stageEvents) it.delay else 0
    }.coerceAtLeast(0)
    val duration = planned[phase] + delays
    val remaining = (readyDay - gameDay).coerceAtLeast(0)
    val fraction = if (duration == 0) 1f else (duration - remaining).coerceIn(0, duration).toFloat() / duration
    // Production workload excludes the release booking/settlement phase.
    val overall = if (phase == 3) 1f else ((planned.take(phase).sum() + planned[phase] * fraction) /
        planned.take(3).sum().coerceAtLeast(1)).coerceIn(0f, 1f)
    val earliest = maxOf(gameDay, readyDay) + planned.drop(phase + 1).sum()
    val forecast = maxOf(earliest, releaseDay ?: earliest)
    return ProductionTimelineSnapshot(phase, remaining, delays, fraction, overall, forecast,
        (forecast - gameDay).coerceAtLeast(0))
}
