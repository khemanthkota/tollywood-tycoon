package com.khemanthkota.tollywoodtycoon.empire

internal data class CareerRequirement(val label: String, val progress: Int, val target: Int) {
    val earned get() = progress >= target
}

internal data class CareerAwardProgress(val id: String, val title: String, val requirements: List<CareerRequirement>) {
    val earned get() = requirements.all { it.earned }
}

internal fun Save.careerAwards(): List<CareerAwardProgress> {
    val settled = history.filter { it.exhibition?.complete != false }
    val profitable = settled.count { it.revenue.toLong() > it.fullMovieCost }
    val blockbusters = settled.count { it.isBlockbuster() }
    val films = career.completed
    return listOf(
        CareerAwardProgress("first_profit", "First profitable film", listOf(CareerRequirement("Profitable films", profitable, 1))),
        CareerAwardProgress("five_profits", "Reliable producer", listOf(CareerRequirement("Profitable films", profitable, 5))),
        CareerAwardProgress("blockbuster", "Box office breakthrough", listOf(CareerRequirement("Blockbuster or industry hit", blockbusters, 1))),
        CareerAwardProgress("cinematography", "Cinematography recognition", listOf(
            CareerRequirement("Films released", films, 8), CareerRequirement("Films rated 75 or higher", history.count { it.quality >= 75 }, 3))),
        CareerAwardProgress("technical", "Technical recognition", listOf(
            CareerRequirement("Films released", films, 10), CareerRequirement("Films rated 80 or higher", history.count { it.quality >= 80 }, 3))),
        CareerAwardProgress("genre_specialist", "Genre specialist", listOf(
            CareerRequirement("Hits in one genre", career.genreHits.values.maxOrNull() ?: 0, Mastery.SPECIALIST.hits)))
    )
}

internal fun Save.technologyAchievements(): Set<String> =
    careerAwards().filter { it.earned && it.id in setOf("cinematography", "technical") }.map { it.id }.toSet()

internal fun Save.hasNewCareerAward(previous: Save): Boolean {
    val alreadyEarned = previous.careerAwards().filter { it.earned }.map { it.id }.toSet()
    return careerAwards().any { it.earned && it.id !in alreadyEarned }
}
