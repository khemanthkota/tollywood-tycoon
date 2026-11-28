package com.khemanthkota.tollywoodtycoon.empire

object EmpireShootingEvents {
    val catalog = listOf(
        ProductionEvent("shoot_1", EventStage.SHOOTING, "Camera failure", listOf(
            EventChoice("invest", "Rent a matching camera today", 10, 2, 0),
            EventChoice("adapt", "Wait for the repair technician", 3, 1, 2),
            EventChoice("continue", "Finish the setup on the backup camera", 0, -3, 0)
        )),
        ProductionEvent("shoot_2", EventStage.SHOOTING, "Lighting failure", listOf(
            EventChoice("invest", "Bring in a replacement lighting rig", 9, 3, 0),
            EventChoice("adapt", "Relight the scene for a smaller rig", 3, 1, 1),
            EventChoice("continue", "Keep the scene in natural light", 0, -2, 0)
        )),
        ProductionEvent("shoot_3", EventStage.SHOOTING, "Lead actor illness", listOf(
            EventChoice("invest", "Hold the booked set until the lead recovers", 14, 2, 3),
            EventChoice("adapt", "Bring forward scenes without the lead", 4, 1, 1),
            EventChoice("continue", "Rewrite the scene for the supporting cast", 0, -4, 0)
        )),
        ProductionEvent("shoot_4", EventStage.SHOOTING, "Stunt injury", listOf(
            EventChoice("invest", "Book an insured double and rehearsal", 12, 3, 2),
            EventChoice("adapt", "Simplify the shot with the stunt coordinator", 5, 1, 1),
            EventChoice("continue", "Tell the action through an off-screen reaction", 0, -3, 0)
        )),
        ProductionEvent("shoot_5", EventStage.SHOOTING, "Rain interruption", listOf(
            EventChoice("invest", "Rent a covered stage for the exterior", 12, 2, 0),
            EventChoice("adapt", "Wait out the forecast and shoot inserts", 3, 2, 2),
            EventChoice("continue", "Rewrite the sequence as a rainy scene", 0, -2, 0)
        )),
        ProductionEvent("shoot_6", EventStage.SHOOTING, "Location cancellation", listOf(
            EventChoice("invest", "Move the unit to a matching site", 16, 4, 2),
            EventChoice("adapt", "Redress a smaller location nearby", 7, 1, 1),
            EventChoice("continue", "Stage the conversation on the existing set", 0, -3, 0)
        )),
        ProductionEvent("shoot_7", EventStage.SHOOTING, "Unexpected crowd", listOf(
            EventChoice("invest", "Hire crowd marshals and work the full frame", 12, 3, 1),
            EventChoice("adapt", "Frame tightly away from the spectators", 3, 1, 0),
            EventChoice("continue", "Move to a quiet side street", 0, -1, 2)
        )),
        ProductionEvent("shoot_8", EventStage.SHOOTING, "Continuity error", listOf(
            EventChoice("invest", "Recall the cast to match the earlier take", 13, 4, 3),
            EventChoice("adapt", "Film a cutaway to cover the mismatch", 4, 2, 0),
            EventChoice("continue", "Keep the visible continuity error", 0, -3, 0)
        )),
        ProductionEvent("shoot_9", EventStage.SHOOTING, "Sound interference", listOf(
            EventChoice("invest", "Book a quieter location for a retake", 15, 4, 2),
            EventChoice("adapt", "Capture clean dialogue after the scene", 5, 2, 1),
            EventChoice("continue", "Use the noisy location audio", 0, -4, 0)
        )),
        ProductionEvent("shoot_10", EventStage.SHOOTING, "Power outage", listOf(
            EventChoice("invest", "Rent a generator and resume the setup", 8, 2, 0),
            EventChoice("adapt", "Swap the call sheet to daylight scenes", 3, 1, 1),
            EventChoice("continue", "Wrap the unit until power returns", 0, 0, 2)
        )),
        ProductionEvent("shoot_11", EventStage.SHOOTING, "Costume damage", listOf(
            EventChoice("invest", "Rebuild the torn hero costume", 9, 3, 2),
            EventChoice("adapt", "Repair the damage and frame around it", 3, 1, 1),
            EventChoice("continue", "Use an unmatched spare wardrobe piece", 0, -2, 0)
        )),
        ProductionEvent("shoot_12", EventStage.SHOOTING, "Set damage", listOf(
            EventChoice("invest", "Rebuild the damaged portion of the set", 16, 4, 3),
            EventChoice("adapt", "Redress the surviving section", 6, 1, 1),
            EventChoice("continue", "Block the scene away from the damage", 0, -3, 0)
        )),
        ProductionEvent("shoot_13", EventStage.SHOOTING, "Transport delay", listOf(
            EventChoice("invest", "Book a replacement shuttle fleet", 9, 1, 0),
            EventChoice("adapt", "Film close-ups with the actors on site", 3, 1, 1),
            EventChoice("continue", "Move the call to tomorrow", 0, 0, 1)
        )),
        ProductionEvent("shoot_14", EventStage.SHOOTING, "Crew shortage", listOf(
            EventChoice("invest", "Book a local union relief crew", 12, 3, 0),
            EventChoice("adapt", "Split the day into smaller setups", 4, 1, 1),
            EventChoice("continue", "Drop the least important angles", 0, -3, 0)
        )),
        ProductionEvent("shoot_15", EventStage.SHOOTING, "Overtime dispute", listOf(
            EventChoice("invest", "Settle owed overtime and reschedule calls", 13, 2, 0),
            EventChoice("adapt", "Negotiate shorter days across the week", 5, 2, 2),
            EventChoice("continue", "End the shift and cut the remaining inserts", 0, -3, 0)
        )),
        ProductionEvent("shoot_16", EventStage.SHOOTING, "Director disagreement", listOf(
            EventChoice("invest", "Shoot both interpretations before deciding", 12, 5, 2),
            EventChoice("adapt", "Rehearse and agree on a single approach", 4, 3, 1),
            EventChoice("continue", "Use the first filmed version", 0, -2, 0)
        )),
        ProductionEvent("shoot_17", EventStage.SHOOTING, "Improvised performance", listOf(
            EventChoice("invest", "Shoot matching angles for the improvised take", 8, 4, 1),
            EventChoice("adapt", "Capture a reaction shot to support the take", 3, 2, 0),
            EventChoice("continue", "Keep the scripted performance", 0, 0, 0)
        )),
        ProductionEvent("shoot_18", EventStage.SHOOTING, "Exceptional stunt take", listOf(
            EventChoice("invest", "Capture inserts to complete the standout take", 10, 5, 1),
            EventChoice("adapt", "Save the take for the wide shot only", 3, 2, 0),
            EventChoice("continue", "Use the previously matched coverage", 0, 0, 0)
        )),
        ProductionEvent("shoot_19", EventStage.SHOOTING, "Golden hour opportunity", listOf(
            EventChoice("invest", "Hold the full unit for the sunset", 9, 4, 1),
            EventChoice("adapt", "Send a skeleton unit for silhouette inserts", 4, 2, 0),
            EventChoice("continue", "Shoot the scene in existing daylight", 0, 0, 0)
        )),
        ProductionEvent("shoot_20", EventStage.SHOOTING, "Guest cameo", listOf(
            EventChoice("invest", "Build the guest a short featured scene", 11, 5, 2),
            EventChoice("adapt", "Film a walk-on cameo with the second unit", 4, 2, 0),
            EventChoice("continue", "Keep the sequence focused on the leads", 0, 0, 0)
        )),
        ProductionEvent("shoot_21", EventStage.SHOOTING, "Choreography revision", listOf(
            EventChoice("invest", "Bring back the choreographer for a full reset", 12, 4, 2),
            EventChoice("adapt", "Simplify the chorus steps before filming", 4, 2, 1),
            EventChoice("continue", "Shoot the rehearsed steps in wider frames", 0, -1, 0)
        )),
        ProductionEvent("shoot_22", EventStage.SHOOTING, "Animal handler delay", listOf(
            EventChoice("invest", "Rebook a qualified handler for this block", 10, 3, 1),
            EventChoice("adapt", "Film the animal-free angles first", 4, 2, 2),
            EventChoice("continue", "Rewrite the beat around a prop", 0, -2, 0)
        )),
        ProductionEvent("shoot_23", EventStage.SHOOTING, "Prop malfunction", listOf(
            EventChoice("invest", "Rush a working duplicate from the prop shop", 11, 3, 0),
            EventChoice("adapt", "Show only the usable side of the prop", 4, 1, 0),
            EventChoice("continue", "Tell the beat through actor reactions", 0, -2, 0)
        )),
        ProductionEvent("shoot_24", EventStage.SHOOTING, "Drone permit issue", listOf(
            EventChoice("invest", "Hire a permitted aerial unit for the sequence", 14, 4, 2),
            EventChoice("adapt", "Use a crane from the cleared courtyard", 7, 2, 1),
            EventChoice("continue", "Replace aerial footage with a ground wide shot", 0, -1, 0)
        )),
        ProductionEvent("shoot_25", EventStage.SHOOTING, "Memory card corruption", listOf(
            EventChoice("invest", "Recall the actors and reshoot the lost takes", 15, 4, 2),
            EventChoice("adapt", "Recover the best takes from camera proxies", 5, 1, 1),
            EventChoice("continue", "Cut the scene down to its surviving coverage", 0, -4, 0)
        )),
        ProductionEvent("shoot_26", EventStage.SHOOTING, "Makeup allergy", listOf(
            EventChoice("invest", "Replace the product and redo the makeup test", 10, 3, 1),
            EventChoice("adapt", "Rest the affected actor and shoot alternate angles", 4, 1, 2),
            EventChoice("continue", "Switch the scene to a makeup-free look", 0, -1, 0)
        )),
        ProductionEvent("shoot_27", EventStage.SHOOTING, "Background artist shortage", listOf(
            EventChoice("invest", "Book and rehearse more background performers", 13, 4, 2),
            EventChoice("adapt", "Block the crowd into tighter pockets", 4, 1, 0),
            EventChoice("continue", "Turn the scene into a sparse gathering", 0, -2, 0)
        )),
        ProductionEvent("shoot_28", EventStage.SHOOTING, "Dialogue revision", listOf(
            EventChoice("invest", "Bring the writer in for a scene rewrite", 8, 4, 1),
            EventChoice("adapt", "Record two alternate lines on set", 3, 2, 0),
            EventChoice("continue", "Keep the original dialogue", 0, -1, 0)
        )),
        ProductionEvent("shoot_29", EventStage.SHOOTING, "Second unit opportunity", listOf(
            EventChoice("invest", "Send a second unit for original establishing shots", 12, 4, 0),
            EventChoice("adapt", "Hire a small unit for the single key location", 5, 2, 0),
            EventChoice("continue", "Reuse establishing shots from the main unit", 0, 0, 0)
        )),
        ProductionEvent("shoot_30", EventStage.SHOOTING, "Early scene completion", listOf(
            EventChoice("invest", "Use the spare call to film alternate coverage", 9, 4, 0),
            EventChoice("adapt", "Pick up close-ups on the standing set", 3, 2, 0),
            EventChoice("continue", "Wrap the unit at the earlier time", 0, 0, 0)
        ))
    )
}
