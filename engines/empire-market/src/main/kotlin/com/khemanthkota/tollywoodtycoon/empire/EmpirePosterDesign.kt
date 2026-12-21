package com.khemanthkota.tollywoodtycoon.empire

enum class EmpirePosterBackdrop { CITY, MARKET, COUNTRYSIDE, ORBIT, PERIOD }

private val marketSettings = Regex("""\b(market|bazaar|shop|festival|wedding)\b""", RegexOption.IGNORE_CASE)
private val ruralSettings = Regex("""\b(river|forest|village|mountain|coast|farm|ferry|quarry)\b""", RegexOption.IGNORE_CASE)

fun posterBackdrop(posterGenre: StoryGenre?, premise: String, genre: Genre?): EmpirePosterBackdrop {
    when (posterGenre) {
        StoryGenre.SCI_FI -> return EmpirePosterBackdrop.ORBIT
        StoryGenre.HISTORICAL -> return EmpirePosterBackdrop.PERIOD
        else -> Unit
    }
    return when {
        marketSettings.containsMatchIn(premise) -> EmpirePosterBackdrop.MARKET
        ruralSettings.containsMatchIn(premise) -> EmpirePosterBackdrop.COUNTRYSIDE
        genre == Genre.COMEDY -> EmpirePosterBackdrop.MARKET
        else -> EmpirePosterBackdrop.CITY
    }
}
