package com.khemanthkota.tollywoodtycoon.empire

internal enum class EmpirePosterBackdrop { CITY, MARKET, COUNTRYSIDE, ORBIT, PERIOD }

private val marketSettings = Regex("""\b(market|bazaar|shop|festival|wedding)\b""", RegexOption.IGNORE_CASE)
private val ruralSettings = Regex("""\b(river|forest|village|mountain|coast|farm|ferry|quarry)\b""", RegexOption.IGNORE_CASE)

internal fun FilmResult.posterBackdrop(): EmpirePosterBackdrop {
    when (posterGenre) {
        StoryGenre.SCI_FI -> return EmpirePosterBackdrop.ORBIT
        StoryGenre.HISTORICAL -> return EmpirePosterBackdrop.PERIOD
        else -> Unit
    }
    val premise = (posterStory?.premise ?: posterPremise).orEmpty()
    return when {
        marketSettings.containsMatchIn(premise) -> EmpirePosterBackdrop.MARKET
        ruralSettings.containsMatchIn(premise) -> EmpirePosterBackdrop.COUNTRYSIDE
        (posterStory?.genre ?: genre) == Genre.COMEDY -> EmpirePosterBackdrop.MARKET
        else -> EmpirePosterBackdrop.CITY
    }
}
