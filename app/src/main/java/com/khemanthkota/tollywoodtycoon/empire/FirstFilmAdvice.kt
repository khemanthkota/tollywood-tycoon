package com.khemanthkota.tollywoodtycoon.empire

private const val BEGINNER_INCIDENT_ALLOWANCE = 10

internal fun ProductionEvent.affordableFirstFilmChoice(availableCash: Int): EventChoice? =
    choices.filter { it.cost <= minOf(availableCash, BEGINNER_INCIDENT_ALLOWANCE) }
        .maxByOrNull { it.quality * 3 - it.cost - it.delay * 3 }
