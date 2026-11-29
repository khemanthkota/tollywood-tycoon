package com.khemanthkota.tollywoodtycoon.empire

enum class DirectorCreativeControl(
    val label: String,
    private val directorFeePercent: Int,
    val preproductionDaysAdjustment: Int
) {
    PRODUCER("Producer approval", 80, -2),
    SHARED("Shared approval", 100, 0),
    DIRECTOR("Director's cut", 120, 3);

    fun directorFee(director: Director): Int = director.fee * directorFeePercent / 100

    fun qualityAdjustment(director: Director): Int = when (this) {
        PRODUCER -> -5
        SHARED -> 0
        DIRECTOR -> 3 + (director.skill - Director.DEBUT.skill) / 7
    }

    companion object {
        fun fromSave(id: String): DirectorCreativeControl = entries.firstOrNull { it.name == id } ?: SHARED
    }
}
