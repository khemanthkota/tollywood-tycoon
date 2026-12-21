package com.khemanthkota.tollywoodtycoon.empire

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
