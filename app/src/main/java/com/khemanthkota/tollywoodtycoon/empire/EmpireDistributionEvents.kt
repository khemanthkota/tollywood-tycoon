package com.khemanthkota.tollywoodtycoon.empire

object EmpireDistributionEvents {
    val catalog = listOf(
        ProductionEvent("dist_1", EventStage.DISTRIBUTION, "Screen allocation dispute", listOf(
            EventChoice("invest", "Book replacement screens in the same region", 13, 5, 1),
            EventChoice("adapt", "Shift the opening shows to smaller venues", 5, 2, 0),
            EventChoice("continue", "Accept the reduced allocation", 0, -4, 0)
        )),
        ProductionEvent("dist_2", EventStage.DISTRIBUTION, "Festival screening", listOf(
            EventChoice("invest", "Prepare a festival master and fly in the cast", 13, 5, 3),
            EventChoice("adapt", "Send a screener and host a remote Q&A", 4, 3, 1),
            EventChoice("continue", "Keep the commercial premiere exclusive", 0, 0, 0)
        )),
        ProductionEvent("dist_3", EventStage.DISTRIBUTION, "Overseas distributor offer", listOf(
            EventChoice("invest", "Localize the master for the overseas rollout", 15, 5, 3),
            EventChoice("adapt", "Offer the subtitled master in one territory", 5, 2, 1),
            EventChoice("continue", "Pass on the overseas window", 0, 0, 0)
        )),
        ProductionEvent("dist_4", EventStage.DISTRIBUTION, "Regional dubbing demand", listOf(
            EventChoice("invest", "Commission the full regional dub", 14, 5, 4),
            EventChoice("adapt", "Create regional subtitles for the opening weekend", 5, 2, 1),
            EventChoice("continue", "Open in the original language", 0, -2, 0)
        )),
        ProductionEvent("dist_5", EventStage.DISTRIBUTION, "Premiere venue change", listOf(
            EventChoice("invest", "Move the premiere to a full-capacity venue", 14, 4, 1),
            EventChoice("adapt", "Host a smaller premiere and stream arrivals", 5, 2, 0),
            EventChoice("continue", "Skip the event and open on schedule", 0, -2, 0)
        )),
        ProductionEvent("dist_6", EventStage.DISTRIBUTION, "Ticket pricing dispute", listOf(
            EventChoice("invest", "Fund discounted opening-week matinees", 12, 4, 0),
            EventChoice("adapt", "Offer a limited block of lower-priced tickets", 4, 2, 0),
            EventChoice("continue", "Keep the distributor's ticket prices", 0, -3, 0)
        )),
        ProductionEvent("dist_7", EventStage.DISTRIBUTION, "Competitor release shift", listOf(
            EventChoice("invest", "Move the opening and rebook key screens", 13, 5, 3),
            EventChoice("adapt", "Keep the date and open in less crowded regions", 5, 2, 0),
            EventChoice("continue", "Share the original weekend with the rival", 0, -4, 0)
        )),
        ProductionEvent("dist_8", EventStage.DISTRIBUTION, "Projection issue", listOf(
            EventChoice("invest", "Hire a projection crew to certify every venue", 12, 5, 1),
            EventChoice("adapt", "Verify the highest-volume venues first", 5, 3, 0),
            EventChoice("continue", "Pull the affected screenings", 0, -3, 0)
        )),
        ProductionEvent("dist_9", EventStage.DISTRIBUTION, "Extra show demand", listOf(
            EventChoice("invest", "Book extra late shows for the opening weekend", 14, 5, 0),
            EventChoice("adapt", "Add one matinee at the busiest venues", 5, 2, 0),
            EventChoice("continue", "Keep the existing showtimes", 0, -1, 0)
        )),
        ProductionEvent("dist_10", EventStage.DISTRIBUTION, "Weather disruption", listOf(
            EventChoice("invest", "Shift the premiere to a covered venue", 11, 4, 0),
            EventChoice("adapt", "Delay the affected sessions by a day", 4, 2, 1),
            EventChoice("continue", "Cancel the outdoor sessions", 0, -3, 0)
        )),
        ProductionEvent("dist_11", EventStage.DISTRIBUTION, "Distributor payment delay", listOf(
            EventChoice("invest", "Secure a replacement exhibitor with verified terms", 12, 4, 2),
            EventChoice("adapt", "Require a deposit before confirming the booking", 3, 2, 1),
            EventChoice("continue", "Open with fewer confirmed venues", 0, -3, 0)
        )),
        ProductionEvent("dist_12", EventStage.DISTRIBUTION, "Unexpected audience turnout", listOf(
            EventChoice("invest", "Book overflow venues for advance ticket sales", 13, 5, 1),
            EventChoice("adapt", "Add capacity at the venues already booked", 5, 3, 0),
            EventChoice("continue", "Close advance sales at current capacity", 0, -2, 0)
        )),
        ProductionEvent("dist_13", EventStage.DISTRIBUTION, "Extended theatrical run", listOf(
            EventChoice("invest", "Reserve an optional second week at launch", 12, 5, 0),
            EventChoice("adapt", "Extend only the highest-demand venues", 4, 2, 0),
            EventChoice("continue", "Keep the original exhibition window", 0, 0, 0)
        )),
        ProductionEvent("dist_14", EventStage.DISTRIBUTION, "Accessibility screening", listOf(
            EventChoice("invest", "Deliver captions and audio description to all venues", 12, 5, 2),
            EventChoice("adapt", "Prioritize accessible formats for the first venue group", 5, 3, 1),
            EventChoice("continue", "Keep the standard delivery package", 0, -2, 0)
        )),
        ProductionEvent("dist_15", EventStage.DISTRIBUTION, "International festival invitation", listOf(
            EventChoice("invest", "Reserve a subtitled festival premiere and delegation", 16, 5, 4),
            EventChoice("adapt", "Submit a subtitled screener and decline travel", 5, 3, 1),
            EventChoice("continue", "Keep the existing premiere plan", 0, 0, 0)
        ))
    )
}
