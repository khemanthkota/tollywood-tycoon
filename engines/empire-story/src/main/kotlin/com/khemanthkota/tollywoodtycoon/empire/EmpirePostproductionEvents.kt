package com.khemanthkota.tollywoodtycoon.empire

object EmpirePostproductionEvents {
    val catalog = listOf(
        ProductionEvent("post_1", EventStage.POSTPRODUCTION, "Editing pacing issue", listOf(
            EventChoice("invest", "Hire an editor to restructure the slow act", 10, 5, 3),
            EventChoice("adapt", "Shorten the longest scenes in-house", 4, 2, 1),
            EventChoice("continue", "Lock the current cut", 0, -3, 0)
        )),
        ProductionEvent("post_2", EventStage.POSTPRODUCTION, "Missing coverage", listOf(
            EventChoice("invest", "Reassemble the cast for missing angles", 15, 5, 4),
            EventChoice("adapt", "Bridge the gap with existing cutaways", 4, 2, 1),
            EventChoice("continue", "Cut the scene with incomplete coverage", 0, -4, 0)
        )),
        ProductionEvent("post_3", EventStage.POSTPRODUCTION, "Color grading revision", listOf(
            EventChoice("invest", "Regrade the full sequence from camera originals", 11, 4, 2),
            EventChoice("adapt", "Match the most obvious shots by hand", 4, 2, 1),
            EventChoice("continue", "Keep the uneven grade", 0, -2, 0)
        )),
        ProductionEvent("post_4", EventStage.POSTPRODUCTION, "Sound mix imbalance", listOf(
            EventChoice("invest", "Remix the film in a calibrated stage", 13, 5, 2),
            EventChoice("adapt", "Rebalance the dialogue stems in-house", 5, 3, 1),
            EventChoice("continue", "Master from the current mix", 0, -4, 0)
        )),
        ProductionEvent("post_5", EventStage.POSTPRODUCTION, "ADR session", listOf(
            EventChoice("invest", "Book the original cast for dialogue replacement", 10, 4, 2),
            EventChoice("adapt", "Clean the location tracks and patch key lines", 4, 2, 1),
            EventChoice("continue", "Keep the original noisy dialogue", 0, -3, 0)
        )),
        ProductionEvent("post_6", EventStage.POSTPRODUCTION, "VFX render delay", listOf(
            EventChoice("invest", "Rent more render capacity for delivery", 14, 3, 0),
            EventChoice("adapt", "Reduce the complexity of background effects", 5, 1, 1),
            EventChoice("continue", "Wait for the existing renders", 0, 2, 4)
        )),
        ProductionEvent("post_7", EventStage.POSTPRODUCTION, "Composer availability", listOf(
            EventChoice("invest", "Reserve the composer's next full recording block", 13, 5, 3),
            EventChoice("adapt", "Commission themes and finish in-house", 6, 3, 1),
            EventChoice("continue", "License tracks from the approved library", 0, -1, 0)
        )),
        ProductionEvent("post_8", EventStage.POSTPRODUCTION, "Test screening feedback", listOf(
            EventChoice("invest", "Run a recut and second audience screening", 13, 5, 3),
            EventChoice("adapt", "Fix the two clearest audience complaints", 5, 3, 1),
            EventChoice("continue", "Lock the cut based on the first screening", 0, -2, 0)
        )),
        ProductionEvent("post_9", EventStage.POSTPRODUCTION, "Continuity correction", listOf(
            EventChoice("invest", "Paint out the mismatch in the affected shots", 9, 3, 2),
            EventChoice("adapt", "Cover the mismatched action with inserts", 3, 1, 0),
            EventChoice("continue", "Leave the continuity jump in the cut", 0, -2, 0)
        )),
        ProductionEvent("post_10", EventStage.POSTPRODUCTION, "Subtitle errors", listOf(
            EventChoice("invest", "Hire a language reviewer for every subtitle", 8, 3, 1),
            EventChoice("adapt", "Correct the flagged lines in-house", 3, 2, 0),
            EventChoice("continue", "Remove the flawed secondary-language track", 0, -2, 0)
        )),
        ProductionEvent("post_11", EventStage.POSTPRODUCTION, "Dubbing schedule", listOf(
            EventChoice("invest", "Reserve an alternate dubbing studio", 12, 4, 0),
            EventChoice("adapt", "Stagger sessions across the original dates", 4, 3, 2),
            EventChoice("continue", "Ship only the original-language master", 0, -2, 0)
        )),
        ProductionEvent("post_12", EventStage.POSTPRODUCTION, "Music clearance", listOf(
            EventChoice("invest", "License the track for all planned territories", 14, 4, 1),
            EventChoice("adapt", "Replace it with a cleared library track", 4, 2, 0),
            EventChoice("continue", "Re-edit the sequence without music", 0, -3, 0)
        )),
        ProductionEvent("post_13", EventStage.POSTPRODUCTION, "Storage failure", listOf(
            EventChoice("invest", "Recover the project on a replacement array", 13, 3, 1),
            EventChoice("adapt", "Rebuild the cut from offline proxies", 4, 1, 2),
            EventChoice("continue", "Finish from the last exported cut", 0, -4, 0)
        )),
        ProductionEvent("post_14", EventStage.POSTPRODUCTION, "Backup recovery", listOf(
            EventChoice("invest", "Bring in a specialist to restore the missing stems", 12, 4, 2),
            EventChoice("adapt", "Recreate the affected effects from the archive", 5, 2, 2),
            EventChoice("continue", "Use the older composite tracks", 0, -3, 0)
        )),
        ProductionEvent("post_15", EventStage.POSTPRODUCTION, "Additional visual effects", listOf(
            EventChoice("invest", "Commission effects for the full sequence", 16, 5, 3),
            EventChoice("adapt", "Polish the two shots that reveal the stunt", 6, 3, 1),
            EventChoice("continue", "Keep the practical footage as cut", 0, -1, 0)
        )),
        ProductionEvent("post_16", EventStage.POSTPRODUCTION, "Opening credits redesign", listOf(
            EventChoice("invest", "Commission an original title sequence", 11, 4, 2),
            EventChoice("adapt", "Animate the existing typography", 4, 2, 1),
            EventChoice("continue", "Keep static opening credits", 0, 0, 0)
        )),
        ProductionEvent("post_17", EventStage.POSTPRODUCTION, "Ending revision", listOf(
            EventChoice("invest", "Bring back the lead for the alternate ending", 16, 5, 4),
            EventChoice("adapt", "Recut the ending using deleted footage", 5, 3, 1),
            EventChoice("continue", "Keep the approved ending", 0, -2, 0)
        )),
        ProductionEvent("post_18", EventStage.POSTPRODUCTION, "Foley recording", listOf(
            EventChoice("invest", "Record a custom Foley pass for every reel", 12, 5, 2),
            EventChoice("adapt", "Record the signature sounds and use the library elsewhere", 5, 3, 1),
            EventChoice("continue", "Stay with the temp effects", 0, -2, 0)
        )),
        ProductionEvent("post_19", EventStage.POSTPRODUCTION, "Mastering issue", listOf(
            EventChoice("invest", "Remaster all format deliverables", 12, 4, 2),
            EventChoice("adapt", "Re-export the failing format only", 5, 2, 1),
            EventChoice("continue", "Drop the failing format from delivery", 0, -3, 0)
        )),
        ProductionEvent("post_20", EventStage.POSTPRODUCTION, "Exceptional soundtrack", listOf(
            EventChoice("invest", "Book live players to expand the strongest cues", 13, 5, 2),
            EventChoice("adapt", "Produce an extended mix in-house", 5, 3, 1),
            EventChoice("continue", "Keep the approved score at its current length", 0, 0, 0)
        ))
    )
}
