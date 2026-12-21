package com.khemanthkota.tollywoodtycoon.empire

internal fun FilmResult.posterBackdrop(): EmpirePosterBackdrop {
    // Orbital and period artwork takes precedence over story text.
    if (posterGenre == StoryGenre.SCI_FI || posterGenre == StoryGenre.HISTORICAL)
        return posterBackdrop(posterGenre, "", null)
    return posterBackdrop(posterGenre, (posterStory?.premise ?: posterPremise).orEmpty(), posterStory?.genre ?: genre)
}
