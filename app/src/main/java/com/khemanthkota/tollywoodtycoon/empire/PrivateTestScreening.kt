package com.khemanthkota.tollywoodtycoon.empire

internal object PrivateTestScreening {
    const val FEE = 8

    private val booking = ProductionEvent(
        "screening_booking",
        EventStage.POSTPRODUCTION,
        "Private test screening",
        listOf(EventChoice("screen", "Screen rough cut for a private panel", FEE, 0, 0)),
    )

    private data class Review(val event: ProductionEvent, val feedback: String)

    private val pacing = Review(
        ProductionEvent("screening_pacing", EventStage.POSTPRODUCTION, "Screening feedback: pacing", listOf(
            EventChoice("keep", "Keep the current cut", 0, 0, 0),
            EventChoice("trim", "Trim the slow approach to the climax", 7, 2, 1),
            EventChoice("rebuild", "Rebuild the final sequence and rescore its transitions", 20, 5, 3),
        )),
        "The panel followed the plot but felt the tension flatten before the climax.",
    )
    private val character = Review(
        ProductionEvent("screening_character", EventStage.POSTPRODUCTION, "Screening feedback: character", listOf(
            EventChoice("keep", "Keep the current cut", 0, 0, 0),
            EventChoice("restore", "Restore a scene that explains the lead's decision", 8, 2, 1),
            EventChoice("recut", "Rework the lead's turning point with alternate takes", 19, 5, 3),
        )),
        "The lead's final choice surprised the panel because the rough cut left their motivation unclear.",
    )
    private val comicTiming = Review(
        ProductionEvent("screening_timing", EventStage.POSTPRODUCTION, "Screening feedback: comic timing", listOf(
            EventChoice("keep", "Keep the current cut", 0, 0, 0),
            EventChoice("tighten", "Tighten pauses in the key exchanges", 6, 2, 1),
            EventChoice("reedit", "Re-edit the ensemble scenes and remix reaction audio", 18, 5, 3),
        )),
        "The panel liked the ensemble, but several punchlines landed before viewers had caught up.",
    )
    private val reviews = listOf(pacing, character, comicTiming).associateBy { it.event.id }

    fun find(id: String): ProductionEvent? = if (id == booking.id) booking else reviews[id]?.event

    fun feedback(id: String): String? = reviews[id]?.feedback

    fun wasBooked(production: Production): Boolean =
        production.eventLedger.decisions.any { it.eventId == booking.id }

    fun arrange(save: Save, spendableCash: Long): Save? {
        val movie = save.pending ?: return null
        if (save.stage != 2 || save.gameDay < save.stageReadyDay || movie.eventLedger.pendingId != null ||
            !ProductionEventSchedule.complete(save.stage, movie) || wasBooked(movie) ||
            minOf(spendableCash, save.career.cash.toLong()) < FEE
        ) return null
        val review = when (movie.plan.genre) {
            Genre.ACTION, Genre.THRILLER -> pacing
            Genre.DRAMA, Genre.ROMANCE -> character
            Genre.COMEDY -> comicTiming
        }
        val ledger = movie.eventLedger.queue(booking).resolve(booking, "screen", save.gameDay, FEE)
        return save.copy(pending = movie.copy(eventLedger = ledger.queue(review.event)))
    }
}
