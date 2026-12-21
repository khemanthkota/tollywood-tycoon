package com.khemanthkota.tollywoodtycoon.empire

object EmpireMarketingEvents {
    val catalog = listOf(
        ProductionEvent("market_1", EventStage.MARKETING, "Trailer feedback", listOf(
            EventChoice("invest", "Recut the trailer around the tested hook", 11, 5, 2),
            EventChoice("adapt", "Replace the weakest opening shots", 4, 3, 1),
            EventChoice("continue", "Run the trailer already delivered", 0, -2, 0)
        )),
        ProductionEvent("market_2", EventStage.MARKETING, "Poster reveal", listOf(
            EventChoice("invest", "Commission a new illustrated key art set", 12, 5, 2),
            EventChoice("adapt", "Create social crops from the strongest still", 4, 2, 0),
            EventChoice("continue", "Reveal the existing teaser poster", 0, 0, 0)
        )),
        ProductionEvent("market_3", EventStage.MARKETING, "Viral interview", listOf(
            EventChoice("invest", "License and promote clips from the interview", 9, 4, 0),
            EventChoice("adapt", "Cut a short clip for studio channels", 3, 2, 0),
            EventChoice("continue", "Leave circulation to the original publisher", 0, 0, 0)
        )),
        ProductionEvent("market_4", EventStage.MARKETING, "Press scheduling", listOf(
            EventChoice("invest", "Book a press day around the cast's schedules", 12, 4, 1),
            EventChoice("adapt", "Record individual interviews remotely", 4, 2, 0),
            EventChoice("continue", "Send the outlets a written press pack", 0, -1, 0)
        )),
        ProductionEvent("market_5", EventStage.MARKETING, "Social media backlash", listOf(
            EventChoice("invest", "Replace the campaign cut and brief outlets", 12, 5, 2),
            EventChoice("adapt", "Publish a direct response with new context", 4, 2, 0),
            EventChoice("continue", "Let the existing campaign run", 0, -4, 0)
        )),
        ProductionEvent("market_6", EventStage.MARKETING, "Fan campaign", listOf(
            EventChoice("invest", "Sponsor fan club previews in three cities", 11, 4, 2),
            EventChoice("adapt", "Share approved assets and host a fan chat", 3, 2, 0),
            EventChoice("continue", "Leave the campaign fan-organized", 0, 0, 0)
        )),
        ProductionEvent("market_7", EventStage.MARKETING, "Music launch", listOf(
            EventChoice("invest", "Stage a live soundtrack showcase", 15, 5, 2),
            EventChoice("adapt", "Record an acoustic streaming session", 6, 3, 1),
            EventChoice("continue", "Release the single on the scheduled date", 0, 1, 0)
        )),
        ProductionEvent("market_8", EventStage.MARKETING, "Brand partnership", listOf(
            EventChoice("invest", "Produce a co-branded campaign with review rights", 11, 5, 2),
            EventChoice("adapt", "Limit the partnership to paid placement", 3, 2, 0),
            EventChoice("continue", "Decline the sponsor's creative conditions", 0, 0, 0)
        )),
        ProductionEvent("market_9", EventStage.MARKETING, "Promotional tour", listOf(
            EventChoice("invest", "Organize a multi-city cast tour", 17, 5, 3),
            EventChoice("adapt", "Hold one city event and stream it to others", 6, 3, 1),
            EventChoice("continue", "Keep promotion online only", 0, -1, 0)
        )),
        ProductionEvent("market_10", EventStage.MARKETING, "Festival promotion", listOf(
            EventChoice("invest", "Host a festival reception for media and buyers", 13, 4, 2),
            EventChoice("adapt", "Run a small press roundtable", 4, 2, 0),
            EventChoice("continue", "Rely on the festival program listing", 0, 0, 0)
        )),
        ProductionEvent("market_11", EventStage.MARKETING, "Competitor trailer", listOf(
            EventChoice("invest", "Book new placements around the rival launch", 10, 4, 0),
            EventChoice("adapt", "Release a character clip on a quieter day", 4, 2, 1),
            EventChoice("continue", "Keep the current trailer slot", 0, -3, 0)
        )),
        ProductionEvent("market_12", EventStage.MARKETING, "Influencer opportunity", listOf(
            EventChoice("invest", "Host a creator preview with travel and media access", 12, 5, 2),
            EventChoice("adapt", "Offer a remote Q&A to selected creators", 4, 2, 0),
            EventChoice("continue", "Share the regular press materials", 0, 0, 0)
        )),
        ProductionEvent("market_13", EventStage.MARKETING, "Merchandise demand", listOf(
            EventChoice("invest", "Produce a limited collectible run for launch", 13, 4, 2),
            EventChoice("adapt", "Take preorders before committing to inventory", 4, 3, 1),
            EventChoice("continue", "Skip merchandise this release", 0, 0, 0)
        )),
        ProductionEvent("market_14", EventStage.MARKETING, "Teaser leak", listOf(
            EventChoice("invest", "Replace the leaked teaser with a new cut", 10, 4, 2),
            EventChoice("adapt", "Publish the finished teaser ahead of schedule", 3, 2, 0),
            EventChoice("continue", "Keep the planned reveal date", 0, -3, 0)
        )),
        ProductionEvent("market_15", EventStage.MARKETING, "Audience survey", listOf(
            EventChoice("invest", "Commission research in the two target regions", 12, 5, 3),
            EventChoice("adapt", "Test two taglines with the existing audience", 4, 2, 1),
            EventChoice("continue", "Keep the original audience positioning", 0, -1, 0)
        ))
    )
}
