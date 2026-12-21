package com.khemanthkota.tollywoodtycoon.empire

internal enum class DraftStep(val action: String) {
    TITLE("Name the movie"),
    STORY("Choose a story"),
    LEADS("Review the actors"),
    DIRECTOR("Review the director"),
    BUDGET("Check the budget"),
    CREW("Plan film crew"),
    START("Go to Start Production"),
}

internal data class DraftGuidance(val completed: Int, val next: DraftStep, val message: String) {
    companion object {
        fun from(title: Boolean, story: Boolean, leads: Boolean, director: Boolean,
            budget: Boolean, missing: Int, required: Int, overTarget: Boolean): DraftGuidance {
            val steps = listOf(title, story, leads, director, budget, missing == 0)
            val next = DraftStep.entries[steps.indexOfFirst { !it }.takeIf { it >= 0 } ?: 6]
            val message = when (next) {
                DraftStep.TITLE -> "Every movie needs a name. Type yours to get started."
                DraftStep.STORY -> "Pick a script or write one sentence about what happens in your movie."
                DraftStep.LEADS -> "Choose actors who can work on this movie. A person already making another film may be busy."
                DraftStep.DIRECTOR -> "Choose a director who is available to guide the movie."
                DraftStep.BUDGET -> "Check what the movie will cost and how much cash you have. Adjust the target or look for savings."
                DraftStep.CREW -> "Your cast is ready. Find people for the remaining $missing of $required crew jobs. The crew planner shows which ones."
                DraftStep.START -> if (overTarget) "The jobs are covered. Your movie costs more than the target. Review the new total before you approve it."
                    else "Your movie is ready. Start Production when you’re happy with the plan."
            }
            return DraftGuidance(steps.count { it }, next, message)
        }
    }
}
