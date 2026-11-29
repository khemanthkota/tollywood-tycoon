package com.khemanthkota.tollywoodtycoon.empire

internal fun StoryGenre.unlockAfter() = when (this) {
    StoryGenre.SPORTS, StoryGenre.COLLEGE -> 1
    StoryGenre.HISTORICAL, StoryGenre.HORROR -> 3
    StoryGenre.FANTASY, StoryGenre.SCI_FI -> 5
    else -> 2
}

private fun StoryGenre.audienceGenre() = when (this) {
    StoryGenre.ACTION, StoryGenre.ADVENTURE, StoryGenre.SPORTS, StoryGenre.SCI_FI -> Genre.ACTION
    StoryGenre.COMEDY, StoryGenre.COLLEGE, StoryGenre.FAMILY -> Genre.COMEDY
    StoryGenre.ROMANCE, StoryGenre.MUSICAL -> Genre.ROMANCE
    StoryGenre.THRILLER, StoryGenre.HORROR, StoryGenre.CRIME, StoryGenre.MYSTERY -> Genre.THRILLER
    else -> Genre.DRAMA
}

internal fun HybridFilm.audienceAdjustment(day: Int): Double {
    val additions = genres.drop(1)
    if (additions.isEmpty()) return 1.0
    val main = AudienceTrends.multiplier(primary.audienceGenre(), day)
    val other = additions.map { AudienceTrends.multiplier(it.audienceGenre(), day) }.average()
    return (1.0 + (other - main) * .30).coerceIn(.90, 1.10)
}

internal fun genrePlan(primary: StoryGenre, picks: List<StoryGenre>, completed: Int, scale: ProductionScale): HybridFilm? {
    val unlocked = picks.distinct().filter { it != primary && completed >= it.unlockAfter() }.take(2)
    if (unlocked.isEmpty() && completed < 3) return null
    return HybridFilm(primary, unlocked.firstOrNull(), unlocked.getOrNull(1), scale)
}
