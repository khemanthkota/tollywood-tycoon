package com.khemanthkota.tollywoodtycoon.empire

internal data class CelebritySkill(val label: String, val score: Int)

internal fun Talent.performanceSpecialties(): List<Genre> {
    if (specialty != null) return listOfNotNull(specialty, secondarySpecialty)
    return when (this) {
        Talent.NEWCOMER -> listOf(Genre.DRAMA, Genre.COMEDY)
        Talent.ESTABLISHED -> listOf(Genre.COMEDY, Genre.ROMANCE)
        Talent.STAR -> listOf(Genre.ACTION, Genre.THRILLER)
        Talent.ANIKA_VELURI -> listOf(Genre.ROMANCE, Genre.DRAMA)
        Talent.DEV_MARLAPUDI -> listOf(Genre.COMEDY, Genre.DRAMA)
        Talent.MEERA_VANAM -> listOf(Genre.DRAMA, Genre.THRILLER)
        Talent.KIRAN_TELAGAM -> listOf(Genre.THRILLER, Genre.ACTION)
        else -> emptyList()
    }
}

internal fun Talent.originalGenreQuality(genre: Genre): Int {
    val favorites = performanceSpecialties()
    return when (genre) {
        favorites.getOrNull(0) -> 3
        favorites.getOrNull(1) -> 1
        else -> 0
    }
}

internal fun Talent.performanceRatings(): List<CelebritySkill> {
    fun genreRating(label: String, genre: Genre) = rating(label, skill - 8 + originalGenreQuality(genre) * 6, name)
    return listOf(
        CelebritySkill("Acting", skill),
        genreRating("Comedy", Genre.COMEDY),
        genreRating("Emotion", Genre.DRAMA),
        genreRating("Action", Genre.ACTION),
        rating("Dance", skill - 7 + originalGenreQuality(Genre.ROMANCE) * 3, name),
        rating("Dialogue", skill + originalGenreQuality(Genre.COMEDY) * 2, name),
        genreRating("Romance", Genre.ROMANCE),
        rating("Presence", (skill + appeal) / 2 + 9, name),
        rating("Professionalism", skill + 1, name),
        CelebritySkill("Audience", appeal)
    )
}

internal fun Director.directionRatings(): List<CelebritySkill> = listOf(
    CelebritySkill("Storytelling", skill),
    rating("Genre craft", skill + 8, name),
    rating("Budget discipline", 86 - fee / 6, name),
    rating("Creativity", skill + 4, name),
    rating("Schedule management", skill - 2, name),
    rating("Talent direction", skill + 1, name)
)

private fun rating(label: String, base: Int, id: String): CelebritySkill =
    CelebritySkill(label, (base + Math.floorMod("$id:$label".hashCode(), 17) - 8).coerceIn(0, 100))
