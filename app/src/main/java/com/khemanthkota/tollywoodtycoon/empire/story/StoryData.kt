package com.khemanthkota.tollywoodtycoon.empire

internal fun Production.duration(stage: Int): Int {
    val days = script?.detail?.days?.getOrNull(stage)
        ?: return ProductionEventSchedule.plannedStageDuration(stage, plan.creativeControl)
    return (days + if (stage == 0) plan.creativeControl.preproductionDaysAdjustment else 0).coerceAtLeast(1)
}
