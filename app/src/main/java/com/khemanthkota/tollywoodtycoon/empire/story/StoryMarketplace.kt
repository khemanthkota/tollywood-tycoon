package com.khemanthkota.tollywoodtycoon.empire

internal enum class StoryMarketOrder(val label: String) {
    PRICE("Lowest fee"), TITLE("Title A–Z"), WRITER("Writer A–Z"),
}

internal object StoryMarketplace {
    const val ROTATION_DAYS = 14
    private const val availablePerGenre = 6
    private const val replacedPerGenre = 2
    private val catalogue = StoryScript.entries.groupBy { it.genre to (it.detail != null) }

    private fun openingIndex(cycle: Long, size: Int): Int = (cycle * replacedPerGenre % size).toInt()

    fun slate(day: Int): List<StoryScript> {
        require(day >= 0)
        val cycle = (day / ROTATION_DAYS).toLong()
        return catalogue.values.flatMap { stories ->
            val first = openingIndex(cycle, stories.size)
            List(availablePerGenre.coerceAtMost(stories.size)) { stories[(first + it) % stories.size] }
        }
    }

    fun nextRotation(day: Int): Int =
        ((day.toLong() / ROTATION_DAYS + 1) * ROTATION_DAYS).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    fun isOffered(script: StoryScript, day: Int): Boolean = nextOfferDay(script, day) == day

    fun nextOfferDay(script: StoryScript, day: Int): Int? {
        require(day >= 0)
        val stories = catalogue.getValue(script.genre to (script.detail != null))
        val index = stories.indexOf(script)
        val cycleNow = day.toLong() / ROTATION_DAYS
        for (cycle in cycleNow..cycleNow + stories.size) {
            val first = openingIndex(cycle, stories.size)
            if (Math.floorMod(index - first, stories.size) >= availablePerGenre) continue
            if (cycle == cycleNow) return day
            return (cycle * ROTATION_DAYS).takeIf { it <= Int.MAX_VALUE }?.toInt()
        }
        return null
    }

    fun matching(
        scripts: Collection<StoryScript>,
        genre: Genre?,
        scope: StoryProductionScope?,
        search: String,
        order: StoryMarketOrder = StoryMarketOrder.PRICE,
    ): List<StoryScript> {
        val query = search.trim()
        val comparator: Comparator<StoryScript> = when (order) {
            StoryMarketOrder.PRICE -> compareBy<StoryScript> { it.fee }.thenBy { it.title }
            StoryMarketOrder.TITLE -> compareBy { it.title }
            StoryMarketOrder.WRITER -> compareBy<StoryScript> { it.writer }.thenBy { it.title }
        }
        return scripts.filter {
            (genre == null || it.genre == genre) &&
                (scope == null || it.scope == scope) &&
                (it.title.contains(query, ignoreCase = true) || it.premise.contains(query, ignoreCase = true) ||
                    it.writer.contains(query, ignoreCase = true) || it.lead.contains(query, ignoreCase = true) ||
                    it.coLead?.contains(query, ignoreCase = true) == true)
        }.sortedWith(comparator)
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
    val proceeds = marketCost(script.fee,gameDay) / 2
    if (career.cash > Int.MAX_VALUE - proceeds) return null
    return copy(
        career = career.copy(cash = career.cash + proceeds),
        accounts = accounts.record(proceeds.toLong()),
        storyLibrary = storyLibrary.copy(owned = storyLibrary.owned - script,
            unallocatedRights = storyLibrary.unallocatedRights - script),
    )
}
