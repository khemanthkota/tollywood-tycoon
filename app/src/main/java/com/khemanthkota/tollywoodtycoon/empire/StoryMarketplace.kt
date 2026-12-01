package com.khemanthkota.tollywoodtycoon.empire

internal object StoryMarketplace {
    const val ROTATION_DAYS = 14
    private const val storiesPerGenre = 2
    private val catalogue = StoryScript.entries.groupBy { it.genre }

    fun slate(day: Int): List<StoryScript> {
        require(day >= 0)
        val cycle = day / ROTATION_DAYS
        return Genre.entries.flatMap { genre ->
            val stories = catalogue.getValue(genre)
            val first = (cycle.toLong() * storiesPerGenre % stories.size).toInt()
            List(storiesPerGenre.coerceAtMost(stories.size)) { stories[(first + it) % stories.size] }
        }
    }

    fun nextRotation(day: Int): Int =
        ((day.toLong() / ROTATION_DAYS + 1) * ROTATION_DAYS).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    fun isOffered(script: StoryScript, day: Int): Boolean = script in slate(day)

    fun matching(
        scripts: Collection<StoryScript>,
        genre: Genre?,
        scope: StoryProductionScope?,
        search: String,
    ): List<StoryScript> {
        val query = search.trim()
        return scripts.filter {
            (genre == null || it.genre == genre) &&
                (scope == null || it.scope == scope) &&
                (it.title.contains(query, ignoreCase = true) || it.premise.contains(query, ignoreCase = true) ||
                    it.writer.contains(query, ignoreCase = true) || it.lead.contains(query, ignoreCase = true) || it.coLead?.contains(query, ignoreCase = true) == true)
        }.sortedWith(compareBy<StoryScript> { it.fee }.thenBy { it.title })
    }
}

internal fun Save.activeAdaptation(script: StoryScript): String? =
    pending?.takeIf { it.script == script }?.plan?.title
        ?: slots.movies.firstOrNull { it.production.script == script }?.production?.plan?.title

internal fun Save.adaptationCounts(): Map<StoryScript, Int> =
    history.mapNotNull { it.posterStory }.groupingBy { it }.eachCount()

internal val StoryScript.resalePrice: Int get() = fee / 2

internal fun Save.sellStory(script: StoryScript): Save? {
    if (script !in storyLibrary.owned || activeAdaptation(script) != null) return null
    val proceeds = script.resalePrice
    if (career.cash > Int.MAX_VALUE - proceeds) return null
    return copy(
        career = career.copy(cash = career.cash + proceeds),
        accounts = accounts.record(proceeds.toLong()),
        storyLibrary = storyLibrary.copy(owned = storyLibrary.owned - script),
    )
}
