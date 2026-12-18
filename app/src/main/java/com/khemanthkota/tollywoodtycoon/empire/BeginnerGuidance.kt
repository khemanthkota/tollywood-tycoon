package com.khemanthkota.tollywoodtycoon.empire

internal fun nextProductionClockDay(stage: Int, gameDay: Int, stageReadyDay: Int, releaseDay: Int?): Int? {
    val nextDay = if (stage == 3) maxOf(stageReadyDay, releaseDay ?: return null) else stageReadyDay
    return nextDay.takeIf { it > gameDay }
}

internal fun clockOptionHelp(speed: Int): String = when (speed) {
    0 -> "Stop time while you plan."
    1 -> "Let the calendar advance at normal speed."
    2 -> "Move faster through short waits."
    5 -> "Move quickly through longer stages."
    10 -> "Move through long waits at the fastest speed."
    else -> error("Unsupported clock speed: $speed")
}

internal fun beginnerNextAction(tab: String, save: Save, speed: Int = 0, pausedDeadline: SimulationDeadline? = null): String {
    val movie = save.pending
    val liveRun = save.history.any { it.exhibition?.complete == false }
    if (movie != null && save.hasBlockingProductionEvent()) {
        return "The clock is paused for a production decision. Review the cost and delay, then choose a response."
    }
    if (pausedDeadline != null) return "The clock is paused for ${pausedDeadline.title}. Review the deadline before advancing."
    if (movie != null) {
        val fundingGap = save.productionFundingGap()
        if (save.stage == 3 && fundingGap > 0 && (save.releaseDay ?: save.gameDay) <= save.gameDay) {
            return "Premiere needs ${CineCredits.lakh(fundingGap)} more. Review financing or asset sales in Studio, or choose a later date."
        }
        if (tab != "Produce") return "Open Produce to continue ${movie.plan.title}."
        if (save.stage == 3 && save.releaseDay == null) return "Choose a premiere date and review any streaming offers before committing."
        if (nextProductionClockDay(save.stage, save.gameDay, save.stageReadyDay, save.releaseDay) != null) {
            if (save.stage == 3) return if (speed == 0) "Resume at 1× to advance toward the booked premiere."
                else "Let the clock run toward the booked premiere."
            return if (speed == 0) "Resume at 1× to reach the next work day." else "Let the clock run until the next stage decision."
        }
        return when (save.stage) {
            0 -> "Check the pre-production crew, then confirm the plan and start shooting."
            1 -> "Review the shooting assignments and complete principal photography."
            2 -> "Finish the edit, sound and other post-production work."
            else -> "Premiere the film, then follow collections and payments in Career."
        }
    }
    return when (tab) {
        "Produce" -> if (save.slots.movies.isNotEmpty()) "Choose a parked movie to resume, or name a new movie and pick its story."
            else "Name your film, choose a story, cast the leads and director, then compare crew costs before starting production."
        "Market" -> "Compare audience demand around your expected premiere and review available story rights."
        "Assets" -> "Check the price now and the monthly cost before buying or leasing."
        "Career" -> if (liveRun) "Open the movie library for daily collections and OTT payments."
            else "Open a movie card to review its results and cash receipts."
        else -> when {
            save.slots.movies.isNotEmpty() -> "Resume a parked film in Produce. Its cast and budget are still booked."
            liveRun -> "Open Career to follow daily collections during the theatrical run."
            else -> "Open Produce to plan your next movie."
        }
    }
}
