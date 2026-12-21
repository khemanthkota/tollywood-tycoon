package com.khemanthkota.tollywoodtycoon.empire

object EmpirePreproductionEvents {
    val catalog = listOf(
        ProductionEvent("pre_script", EventStage.PREPRODUCTION, "Script rewrite", listOf(
            EventChoice("invest", "Commission a full rewrite", 12, 5, 3),
            EventChoice("adapt", "Rewrite the weakest act in-house", 4, 2, 1),
            EventChoice("continue", "Shoot from the approved draft", 0, -3, 0)
        )),
        ProductionEvent("pre_casting", EventStage.PREPRODUCTION, "Lead casting conflict", listOf(
            EventChoice("invest", "Buy out the conflicting dates", 18, 3, 0),
            EventChoice("adapt", "Move the lead's scenes to the final block", 4, 1, 4),
            EventChoice("continue", "Rewrite the lead as an ensemble role", 0, -4, 2)
        )),
        ProductionEvent("pre_location", EventStage.PREPRODUCTION, "Location permit delay", listOf(
            EventChoice("invest", "Expedite the original location permit", 12, 3, 1),
            EventChoice("adapt", "Use a permitted backlot", 6, 1, 2),
            EventChoice("continue", "Reblock the scenes indoors", 0, -2, 0)
        )),
        ProductionEvent("pre_chemistry", EventStage.PREPRODUCTION, "Unexpected cast chemistry", listOf(
            EventChoice("invest", "Write a new scene for the pair", 6, 4, 2),
            EventChoice("adapt", "Give the pair an extra rehearsal", 2, 2, 0),
            EventChoice("continue", "Keep their scenes as written", 0, 0, 0)
        )),
        ProductionEvent("pre_storyboard", EventStage.PREPRODUCTION, "Storyboard revision", listOf(
            EventChoice("invest", "Reboard the entire sequence", 8, 4, 2),
            EventChoice("adapt", "Sketch just the key transitions", 2, 2, 1),
            EventChoice("continue", "Take the original boards to set", 0, -2, 0)
        )),
        ProductionEvent("pre_research", EventStage.PREPRODUCTION, "Historical research opportunity", listOf(
            EventChoice("invest", "Commission an archival researcher", 8, 4, 3),
            EventChoice("adapt", "Ask a local historian to review the draft", 3, 2, 1),
            EventChoice("continue", "Leave the period details broad", 0, -1, 0)
        )),
        ProductionEvent("pre_costume", EventStage.PREPRODUCTION, "Costume concept mismatch", listOf(
            EventChoice("invest", "Rebuild the principal costumes", 11, 4, 2),
            EventChoice("adapt", "Alter the rented wardrobe", 4, 2, 1),
            EventChoice("continue", "Revise the color palette on paper", 0, -2, 0)
        )),
        ProductionEvent("pre_crew", EventStage.PREPRODUCTION, "Experienced crew available", listOf(
            EventChoice("invest", "Hire the veteran crew for the full shoot", 14, 5, 0),
            EventChoice("adapt", "Bring in their leads for the first week", 7, 3, 0),
            EventChoice("continue", "Promote the existing assistants", 0, 1, 2)
        )),
        ProductionEvent("pre_schedule", EventStage.PREPRODUCTION, "Director schedule clash", listOf(
            EventChoice("invest", "Buy out the director's conflicting booking", 13, 2, 0),
            EventChoice("adapt", "Move table reads around the booking", 3, 1, 3),
            EventChoice("continue", "Hand early rehearsals to the assistant director", 0, -2, 1)
        )),
        ProductionEvent("pre_sets", EventStage.PREPRODUCTION, "Set design revision", listOf(
            EventChoice("invest", "Build the redesigned hero set", 16, 5, 4),
            EventChoice("adapt", "Redress one side of the existing set", 6, 3, 2),
            EventChoice("continue", "Rewrite the scene for the old layout", 0, -1, 1)
        )),
        ProductionEvent("pre_insurance", EventStage.PREPRODUCTION, "Insurance coverage gap", listOf(
            EventChoice("invest", "Add the missing coverage to the policy", 10, 2, 0),
            EventChoice("adapt", "Move the risky scene to an insured location", 4, 1, 2),
            EventChoice("continue", "Cut the uncovered scene", 0, -3, 0)
        )),
        ProductionEvent("pre_audition", EventStage.PREPRODUCTION, "Breakthrough audition", listOf(
            EventChoice("invest", "Book a screen test and write a featured role", 7, 4, 2),
            EventChoice("adapt", "Offer the performer a supporting scene", 3, 2, 0),
            EventChoice("continue", "Keep their audition for the next film", 0, 0, 0)
        )),
        ProductionEvent("pre_music", EventStage.PREPRODUCTION, "Composer concept session", listOf(
            EventChoice("invest", "Commission three themes for the script", 8, 4, 2),
            EventChoice("adapt", "Record a single piano sketch", 3, 2, 1),
            EventChoice("continue", "Use temp tracks through preproduction", 0, 0, 0)
        )),
        ProductionEvent("pre_stunt", EventStage.PREPRODUCTION, "Stunt rehearsal requirement", listOf(
            EventChoice("invest", "Book a supervised rehearsal day", 12, 4, 2),
            EventChoice("adapt", "Stage a simpler version with the same team", 5, 2, 1),
            EventChoice("continue", "Replace the stunt with reaction shots", 0, -2, 0)
        )),
        ProductionEvent("pre_weather", EventStage.PREPRODUCTION, "Seasonal location risk", listOf(
            EventChoice("invest", "Hold a covered backup location", 10, 2, 0),
            EventChoice("adapt", "Reorder exterior and interior days", 3, 1, 2),
            EventChoice("continue", "Remove the weather-sensitive setup", 0, -2, 0)
        )),
        ProductionEvent("pre_rights", EventStage.PREPRODUCTION, "Story rights clearance", listOf(
            EventChoice("invest", "Option the original story rights", 15, 4, 2),
            EventChoice("adapt", "License only the key passage", 6, 2, 1),
            EventChoice("continue", "Replace the borrowed material", 0, -2, 2)
        )),
        ProductionEvent("pre_table", EventStage.PREPRODUCTION, "Table read reveals weak dialogue", listOf(
            EventChoice("invest", "Workshop the dialogue with the full cast", 8, 5, 2),
            EventChoice("adapt", "Rewrite the worst lines with the leads", 3, 3, 1),
            EventChoice("continue", "Trim the awkward exchanges", 0, -1, 0)
        )),
        ProductionEvent("pre_supplier", EventStage.PREPRODUCTION, "Supplier price increase", listOf(
            EventChoice("invest", "Lock the current supplier's revised rate", 10, 2, 0),
            EventChoice("adapt", "Split the order with a local vendor", 4, 1, 2),
            EventChoice("continue", "Drop the custom items from the order", 0, -2, 0)
        )),
        ProductionEvent("pre_camera", EventStage.PREPRODUCTION, "Camera test opportunity", listOf(
            EventChoice("invest", "Rent a test stage and compare camera packages", 9, 4, 2),
            EventChoice("adapt", "Run a one-lens test at the office", 3, 2, 1),
            EventChoice("continue", "Use the team's familiar package", 0, 0, 0)
        )),
        ProductionEvent("pre_consultant", EventStage.PREPRODUCTION, "Genre consultant available", listOf(
            EventChoice("invest", "Book the consultant through the first draft", 9, 4, 2),
            EventChoice("adapt", "Ask for notes on the outline", 4, 2, 1),
            EventChoice("continue", "Have the studio team review the genre beats", 0, 0, 0)
        ))
    )
}
