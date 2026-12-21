package com.khemanthkota.tollywoodtycoon.empire

data class Career(val cash: Int = EconomicDifficulty.STANDARD.openingCash, val completed: Int = 0,
    val credibility: Int = 50, val audience: Int = 20, val seed: Int = 1, val rivals: List<RivalStudio> = EmpireMarket.initialRivals, val genreHits: Map<Genre, Int> = emptyMap(),
    val difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD) {
    companion object {
        fun newStudio(seed: Int, difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD): Career =
            Career(cash = difficulty.newStudioCash, seed = seed, difficulty = difficulty)
    }

    val unlocked get() = when {
        completed < 2 -> 1
        completed < 5 -> 2
        completed < 10 -> 3
        completed < 15 -> 4
        else -> 5
    }
}
