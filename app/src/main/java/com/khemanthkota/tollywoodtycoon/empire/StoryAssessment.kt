package com.khemanthkota.tollywoodtycoon.empire

internal val StoryScript.scriptQuality: Int
    get() = detail?.quality ?: when (this) {
        StoryScript.LAST_CONVOY -> 78
        StoryScript.THIRD_FLOOR -> 82
        StoryScript.RETURN_TICKET -> 84
        StoryScript.SIGNAL_ROOM -> 80
        StoryScript.RIVER_HOUSE -> 86
        // Unrated scripts receive a stable reader assessment independent of rights price.
        else -> 64 + Math.floorMod(name.hashCode(), 29)
    }

internal val StoryScript.productionQualityAdjustment: Int
    get() = (scriptQuality - 75) / 4
