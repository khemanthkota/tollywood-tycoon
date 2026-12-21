package com.khemanthkota.tollywoodtycoon.empire

internal enum class LearningLevel(val title: String) {
    BEGINNER("Beginner"), INTERMEDIATE("Intermediate"), ADVANCED("Advanced")
}

internal enum class PracticeDelivery { THEATRICAL, STREAMING }

internal data class PracticeChoice(
    val title: String,
    val rationale: String,
    val cost: Int = 0,
    val quality: Int = 0,
    val reach: Int = 0,
    val days: Int = 0,
    val guarantee: Int = 0,
    val delivery: PracticeDelivery? = null,
    val requiresDelivery: PracticeDelivery? = null
)

internal data class PracticeStep(
    val title: String,
    val situation: String,
    val choices: List<PracticeChoice>
)

internal data class PracticeScenario(
    val level: LearningLevel,
    val title: String,
    val goal: String,
    val budget: Int,
    val minimumQuality: Int,
    val minimumReach: Int,
    val deadline: Int,
    val steps: List<PracticeStep>
)

internal data class PracticeRun(
    val scenario: PracticeScenario,
    val decisions: List<PracticeChoice> = emptyList()
) {
    val cash: Int get() = scenario.budget - decisions.sumOf { it.cost }
    val quality: Int get() = (45 + decisions.sumOf { it.quality }).coerceIn(0, 100)
    val reach: Int get() = (35 + decisions.sumOf { it.reach }).coerceIn(0, 100)
    val days: Int get() = decisions.sumOf { it.days }
    val guarantee: Int get() = decisions.sumOf { it.guarantee }
    val currentStep: PracticeStep? get() = scenario.steps.getOrNull(decisions.size)
    val availableChoices: List<PracticeChoice>
        get() {
            val delivery = decisions.lastOrNull { it.delivery != null }?.delivery
            return currentStep?.choices.orEmpty().filter { it.requiresDelivery == null || it.requiresDelivery == delivery }
        }
    val metGoal: Boolean get() =
        currentStep == null && quality >= scenario.minimumQuality && reach >= scenario.minimumReach && days <= scenario.deadline

    fun select(step: PracticeStep, choice: PracticeChoice): PracticeRun? {
        if (step != currentStep || choice !in availableChoices || choice.cost > cash) return null
        return copy(decisions = decisions + choice)
    }
}

internal val practiceScenarios = listOf(
    PracticeScenario(
        LearningLevel.BEGINNER, "Open your first film",
        "Make a small film ready for an opening weekend. Keep enough mock cash for the campaign and the booking.",
        budget = 80, minimumQuality = 65, minimumReach = 60, deadline = 22,
        steps = listOf(
            PracticeStep("Prepare the script", "The table read exposed an unclear ending.", listOf(
                PracticeChoice("Workshop the ending", "A focused rewrite buys clarity without committing the whole budget.", 25, quality = 23, days = 6),
                PracticeChoice("Reshoot the full ending", "The extra quality is real, but the production consumes most of your cash before marketing.", 55, quality = 33, days = 12),
                PracticeChoice("Keep the first draft", "You preserve cash and days. The audience may still struggle with the final act.", 0, quality = 4, days = 2)
            )),
            PracticeStep("Find an audience", "Research points to a clear audience for a modest targeted campaign.", listOf(
                PracticeChoice("Run a targeted trailer", "The matched audience responds well and leaves room in the budget for screens.", 25, reach = 25, days = 5),
                PracticeChoice("Buy national promotion", "The reach is higher, but the cost can leave no money for a worthwhile booking.", 50, reach = 35, days = 7),
                PracticeChoice("Post only to studio channels", "Organic attention costs little, but the audience grows slowly.", 0, reach = 6, days = 3)
            )),
            PracticeStep("Book the opening", "A rival has locked up the biggest screens this weekend.", listOf(
                PracticeChoice("Book next weekend", "The extra week gives your film more screens and reduces head-to-head competition.", 20, reach = 12, days = 7),
                PracticeChoice("Share this weekend", "You open sooner and spend less, but the rival takes most of the attention.", 10, reach = 2, days = 2),
                PracticeChoice("Take a weekday slot", "The cheapest reservation preserves cash and has the smallest audience.", 0, reach = -4, days = 1)
            ))
        )
    ),
    PracticeScenario(
        LearningLevel.INTERMEDIATE, "Recover a delayed production",
        "Rescue a delayed shoot and meet the delivery date while keeping the audience interested.",
        budget = 105, minimumQuality = 68, minimumReach = 61, deadline = 19,
        steps = listOf(
            PracticeStep("Replace lost shoot days", "A rain delay removed the outdoor location from the schedule.", listOf(
                PracticeChoice("Move scenes indoors", "A controlled set preserves the story and recovers most of the schedule.", 30, quality = 15, days = 5),
                PracticeChoice("Wait for the location", "The intended shots look great, but the extra wait consumes your delivery buffer.", 15, quality = 24, days = 14),
                PracticeChoice("Cut the location sequence", "A fast cut protects the calendar but leaves a gap the editor must repair.", 0, quality = -4, days = 2)
            )),
            PracticeStep("Staff the edit", "You can use your in-house team or rent an external finishing suite.", listOf(
                PracticeChoice("Assign your trained editor", "The team knows the footage and can repair continuity without an outside handoff.", 20, quality = 13, days = 6),
                PracticeChoice("Rent a premium suite", "The premium suite improves the cut, but the finishing bill reduces campaign cash.", 50, quality = 20, days = 5),
                PracticeChoice("Use the rough cut", "Delivery is fast and cheap, with little time to improve continuity.", 0, quality = 2, days = 3)
            )),
            PracticeStep("Rebuild anticipation", "The delay weakened public interest. You have footage ready for a revised trailer.", listOf(
                PracticeChoice("Relaunch to your target audience", "A focused trailer restores interest within the remaining delivery window.", 40, reach = 30, days = 6),
                PracticeChoice("Run a multi-city tour", "The tour reaches more people, but its travel time can miss the delivery commitment.", 45, reach = 40, days = 12),
                PracticeChoice("Keep the original campaign", "You save cash and time but recover little of the attention lost in the delay.", 0, reach = 8, days = 2)
            ))
        )
    ),
    PracticeScenario(
        LearningLevel.ADVANCED, "Negotiate a release window",
        "Prepare a film for delivery without overspending on a bid that sacrifices its audience.",
        budget = 125, minimumQuality = 70, minimumReach = 65, deadline = 23,
        steps = listOf(
            PracticeStep("Finish for both markets", "The distributor wants a theatrical cut and the streamer wants updated deliverables.", listOf(
                PracticeChoice("Finish one cut to both specs", "A shared workflow preserves the film and gives both bidders usable deliverables.", 42, quality = 23, days = 7),
                PracticeChoice("Commission two separate cuts", "Separate cuts improve quality, but cost and schedule leave less room for negotiating.", 74, quality = 33, days = 12),
                PracticeChoice("Deliver the rough master", "You retain bargaining cash but provide a cut that is harder to sell.", 12, quality = 8, days = 4)
            )),
            PracticeStep("Choose a rights structure", "A streamer offers a high guarantee for giving up the theatrical opening.", listOf(
                PracticeChoice("Keep a short theatrical window", "You retain an opening and a smaller streaming guarantee. Booking and delivery still cost cash.", 22, reach = 19, days = 6, guarantee = 45, delivery = PracticeDelivery.THEATRICAL),
                PracticeChoice("Accept a direct-streaming offer", "The larger guarantee covers part of the spending, but this deal does not create a theatrical audience.", 8, reach = 2, days = 4, guarantee = 68, delivery = PracticeDelivery.STREAMING),
                PracticeChoice("Keep theatrical rights exclusively", "You preserve exhibition reach but receive no guaranteed streaming payment.", 35, reach = 26, days = 8, delivery = PracticeDelivery.THEATRICAL)
            )),
            PracticeStep("Commit the release plan", "Your remaining cash and days determine how much of the final plan you can deliver.", listOf(
                PracticeChoice("Book targeted screenings and press", "Focused press and screenings reinforce opening demand while remaining affordable.", 30, quality = 4, reach = 17, days = 7, requiresDelivery = PracticeDelivery.THEATRICAL),
                PracticeChoice("Launch a wide premiere tour", "The wide tour brings more reach but can exhaust the remaining schedule and cash.", 58, quality = 2, reach = 32, days = 12, requiresDelivery = PracticeDelivery.THEATRICAL),
                PracticeChoice("Launch a streaming discovery campaign", "The platform premiere gains a targeted digital audience without buying theatrical bookings.", 48, quality = 3, reach = 32, days = 8, requiresDelivery = PracticeDelivery.STREAMING),
                PracticeChoice("Use the organic campaign", "You avoid a new commitment and gain a little reach from existing interest.", 0, quality = 2, reach = 6, days = 3)
            ))
        )
    )
)
