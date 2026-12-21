package com.khemanthkota.tollywoodtycoon.empire

internal fun Save.unattributedStoryRights(script: StoryScript?): Int =
    script?.let { storyLibrary.unallocatedRights[it] } ?: 0

internal fun Save.acquireStory(script: StoryScript, spendableCash: Long): Save? {
    if (!StoryMarketplace.isOffered(script, gameDay)) return null
    val price = marketCost(script.fee, gameDay)
    val updatedLibrary = storyLibrary.acquire(script, minOf(spendableCash, career.cash.toLong()), price) ?: return null
    return copy(
        career = career.copy(cash = career.cash - price),
        accounts = accounts.record(-price.toLong()),
        storyLibrary = updatedLibrary,
    )
}
