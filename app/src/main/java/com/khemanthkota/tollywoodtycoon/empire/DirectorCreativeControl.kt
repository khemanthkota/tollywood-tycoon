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

    fun qualityAdjustment(director: Director, genre: Genre): Int = when (this) {
        PRODUCER -> if (director.favors(genre)) -5 else 1
        SHARED -> 0
        DIRECTOR -> if (director.favors(genre)) 3 + (director.skill - Director.DEBUT.skill) / 7 else -4
    }

    fun approach(director: Director, genre: Genre): String = when (this) {
        PRODUCER -> if (director.favors(genre)) "May limit the director's strengths" else "Tighter oversight for an unfamiliar genre"
        SHARED -> "Joint approval on creative changes"
        DIRECTOR -> if (director.favors(genre)) "Room to build on the director's strengths" else "Extra creative risk in an unfamiliar genre"
    }

    companion object {
        fun fromSave(id: String): DirectorCreativeControl = entries.firstOrNull { it.name == id } ?: SHARED
    }
}

private fun Director.favors(genre: Genre): Boolean = when (this) {
    Director.DEBUT -> genre == Genre.DRAMA || genre == Genre.ROMANCE
    Director.EXPERIENCED -> genre == Genre.COMEDY || genre == Genre.THRILLER
    Director.PREMIUM -> genre == Genre.ACTION || genre == Genre.DRAMA
}
