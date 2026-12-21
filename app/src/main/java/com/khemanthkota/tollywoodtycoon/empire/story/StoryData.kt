package com.khemanthkota.tollywoodtycoon.empire

internal val Production.storyWorkload: StoryWorkloadDetail? get() = script?.detail ?: originalBrief

internal fun Production.duration(stage: Int): Int {
    val days = storyWorkload?.days?.getOrNull(stage)
        ?: return ProductionEventSchedule.plannedStageDuration(stage, plan.creativeControl)
    return (days + if (stage == 0) plan.creativeControl.preproductionDaysAdjustment else 0).coerceAtLeast(1)
}
