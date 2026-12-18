package com.khemanthkota.tollywoodtycoon.empire

internal data class StudioDialogue(val speaker: String, val line: String)

private val Production.dialogueTitle: String
    get() = plan.title.ifBlank { script?.title.orEmpty() }.takeIf { it.isNotBlank() }
        ?.let { "“$it”" } ?: "this film"

internal fun Production.crewDialogue(
    roles: List<FilmCraft>,
    market: CraftQuoteMarket,
    recommendation: CraftInvestment?,
): StudioDialogue {
    val speaker = when (roles.singleOrNull()) {
        FilmCraft.WRITING -> "Screenwriter"
        FilmCraft.CINEMATOGRAPHY, FilmCraft.CAMERA_OPERATIONS, FilmCraft.LIGHTING -> "Camera department"
        FilmCraft.VISUAL_EFFECTS, FilmCraft.PRACTICAL_EFFECTS -> "Effects supervisor"
        FilmCraft.EDITING, FilmCraft.COLOR_GRADING -> "Post-production supervisor"
        FilmCraft.MUSIC, FilmCraft.SINGING -> "Music coordinator"
        FilmCraft.PUBLICITY -> "Publicist"
        FilmCraft.DISTRIBUTION -> "Distribution coordinator"
        FilmCraft.PRODUCTION_MANAGEMENT, FilmCraft.TRANSPORTATION -> "Production coordinator"
        else -> "${plan.director.displayName} · Director"
    }
    val story = script?.let { "our adaptation of “${it.title}”" } ?: dialogueTitle
    val line = when {
        roles.isEmpty() -> "Here’s where we can review the crew for $story. Check the quote details before committing changes."
        roles.all { it in contractedTalentCrafts } && market.itemized ->
            "The signed cast or director agreement already covers this work on $story."
        roles.size == 1 && roles.single() in market.exemptions && market.requiresOwnedCrew ->
            "The current story plan leaves room to skip this job. You can still compare crew options."
        roles.size > 1 ->
            "A department booking makes sense if all these jobs need the same source. Compare the total before making the call."
        recommendation != null && roles.single() in market.genreNeeds ->
            "This job is a priority for $story. I’d compare the ${recommendation.sourceLabel.lowercase()} option first."
        recommendation != null ->
            "I’d start with ${recommendation.sourceLabel.lowercase()} for this job. Check the fee and other available sources before you decide."
        roles.single() in market.genreNeeds ->
            "This job matters to our ${plan.genre.name.lowercase()} production. Take a look at the crew we can actually book."
        else ->
            "Check that the crew can cover this job for $story and that the quote fits our remaining cash."
    }
    val vision = if (roles.size == 1 && recommendation != null && roles.single() !in contractedTalentCrafts && !(market.requiresOwnedCrew && roles.single() in market.exemptions)) {
        val directorAdvice = when (plan.director) {
            Director.DEBUT -> "Compare the fee carefully so we can protect our remaining budget."
            else -> "Compare the crew’s ability to deliver the intended look with the fee and schedule."
        }
        "\n${plan.director.displayName} · Director: $directorAdvice"
    } else ""
    return StudioDialogue(speaker, line + vision)
}

internal fun CraftSourcingPlan.changedJobsSince(previous: CraftSourcingPlan, roles: List<FilmCraft> = FilmCraft.entries): List<FilmCraft> =
    roles.filter { role ->
        previous.assignments[role] != assignments[role] ||
            previous.fees[role] != fees[role] || previous.suppliers[role] != suppliers[role]
    }

internal fun Production.crewReaction(before: CraftSourcingPlan, after: CraftSourcingPlan): StudioDialogue? {
    val count = after.changedJobsSince(before).size
    if (count == 0) return null
    val difference = after.cost.toLong() - before.cost
    val cost = when {
        difference > 0 -> "That raises the quoted crew total by ${CineCredits.lakh(difference)}."
        difference < 0 -> "That brings the quoted crew total down by ${CineCredits.lakh(-difference)}."
        else -> "The quoted crew total stays the same."
    }
    val confirmation = if (count == 1) "I’ve updated one crew choice." else "I’ve updated $count crew choices."
    val next = when {
        difference > 0 -> "🎬 Check the remaining film budget before confirming."
        difference < 0 -> "👍 We have more room in the crew budget. Check that the booking still meets the film’s needs."
        else -> "✓ Review the booking details before confirming."
    }
    return StudioDialogue("${plan.director.displayName} · Director", "$confirmation $cost $next")
}

internal fun Production.eventDialogue(event: ProductionEvent): StudioDialogue {
    val director = "${plan.director.displayName} · Director"
    val performer = "${plan.cast.displayName} · Lead performer"
    val story = script?.let { "“${it.title}”" } ?: dialogueTitle
    return when (event.id) {
        "pre_script" -> StudioDialogue(director, "Before we lock $story, let’s decide how much of the script to revise while there’s still time.")
        "pre_casting" -> StudioDialogue("Casting coordinator", "The call sheet and the lead’s availability clash. Which commitment should we change?")
        "pre_chemistry" -> StudioDialogue(performer, "The read opened up a different way to play these scenes. How far should we take it before shooting?")
        "pre_location" -> StudioDialogue("Location coordinator", "The permit is taking longer than planned. We can rethink the location or give the current booking more time.")
        "pre_table" -> StudioDialogue(performer, "Some of the lines were hard to land at the table read. Let’s decide what to rewrite before the shoot.")
        "pre_supplier" -> StudioDialogue("Production coordinator", "The supplier has changed the price. I need a call before I revise the bookings for $dialogueTitle.")
        "shoot_1" -> StudioDialogue("Camera department", "Our main camera is down. We can rent a match, wait for repair, or finish on the backup.")
        "shoot_3" -> StudioDialogue("Production coordinator", "Our lead needs time to recover. I can hold the set, call other scenes forward, or send the sequence back for a rewrite.")
        "shoot_4" -> StudioDialogue("Stunt coordinator", "We’re resetting the stunt after an injury. Decide how to restage the action or tell that beat another way.")
        "shoot_5" -> StudioDialogue("Location coordinator", "Rain has stopped the exterior. We can move under cover, work on inserts, or build the weather into the scene.")
        "shoot_17" -> StudioDialogue(performer, "That improvised take opened up something new. We’ll need matching coverage if it’s going into the cut.")
        "shoot_25" -> StudioDialogue("Camera department", "A memory card is corrupt. We need to choose how much time and money to put into recovering the footage.")
        "post_1" -> StudioDialogue("Editor", "The cut is dragging. I can rework the sequence or make a smaller trim with the time we have.")
        "post_8" -> StudioDialogue(director, "We have the test-screening notes for $dialogueTitle. Decide what is worth changing before we lock the cut.")
        "post_12" -> StudioDialogue("Music coordinator", "The current cue needs clearance. We can keep pursuing it or cut the scene to a replacement.")
        "market_2" -> StudioDialogue("Publicist", "The artwork is ready for its first outing. Decide how much of the campaign to put behind the poster.")
        "market_11" -> StudioDialogue("Publicist", "Another trailer is landing near ours. We can protect the same window or choose a quieter moment.")
        "dist_1" -> StudioDialogue("Distribution coordinator", "The opening screen allocation is in dispute. Let’s choose which placements deserve the most attention.")
        "dist_5" -> StudioDialogue("Premiere coordinator", "The venue has changed. I need a decision on how to host the premiere for $dialogueTitle.")
        "dist_14" -> StudioDialogue("Exhibition coordinator", "There’s an opening for an accessible screening. Choose the support we can arrange for that show.")
        else -> when (event.stage) {
            EventStage.PREPRODUCTION -> StudioDialogue(director, "We’re still shaping $story. Some of these options take more of the budget or preparation time.")
            EventStage.SHOOTING -> StudioDialogue("Production coordinator", "I need a decision for the call sheet on $dialogueTitle. Check the cost and time before I move the crew.")
            EventStage.POSTPRODUCTION -> StudioDialogue("Post-production supervisor", "There’s room to make a change before we deliver $dialogueTitle. Compare the extra work against the delivery date.")
            EventStage.MARKETING -> StudioDialogue("Publicist", "I need your decision on how we present $dialogueTitle. Check what each option asks of our campaign.")
            EventStage.DISTRIBUTION -> StudioDialogue("Distribution coordinator", "This affects our release plans for $dialogueTitle. Compare what we can arrange and the time it takes.")
        }
    }
}

internal data class StudioEventReaction(val speaker: String, val decision: String, val effects: List<String>)

internal fun Production.eventReaction(difficulty: EconomicDifficulty): StudioEventReaction? {
    val decision = eventLedger.decisions.lastOrNull() ?: return null
    val event = EmpireEventCatalog.find(decision.eventId) ?: return null
    val choice = event.choices.find { it.id == decision.choiceId } ?: return null
    val time = when (decision.delay) {
        0 -> "Schedule unchanged"
        1 -> "1 day added"
        else -> "${decision.delay} days added"
    }
    return StudioEventReaction(
        eventDialogue(event).speaker,
        choice.label,
        listOfNotNull("${CineCredits.lakh(decision.cost)} committed", time, difficulty.eventQuality(decision.quality)),
    )
}

internal fun FilmCraft.jobExplanation(): String = when (this) {
    FilmCraft.WRITING -> "The writer turns the idea into scenes and lines the actors can perform."
    FilmCraft.DIRECTION -> "The director decides how the scenes should look and feel."
    FilmCraft.CASTING -> "The casting team finds performers who suit the roles."
    FilmCraft.PRODUCTION_MANAGEMENT -> "The production manager organizes people, bookings and the shooting schedule."
    FilmCraft.ART_DIRECTION -> "The art team plans the colors and look of the film’s world."
    FilmCraft.COSTUME -> "The costume team makes or finds clothes that fit the characters and story."
    FilmCraft.LOCATION -> "The location team finds places to film and arranges permission to use them."
    FilmCraft.CINEMATOGRAPHY -> "The cinematographer plans the framing, movement and look of the camera shots."
    FilmCraft.LIGHTING -> "The lighting crew sets up lights and shadows so the scene looks right."
    FilmCraft.ACTING -> "The actors perform the characters and bring the scenes to life."
    FilmCraft.MAKEUP -> "The makeup team prepares faces and effects for the camera."
    FilmCraft.STUNTS -> "The stunt team plans how to film risky action safely."
    FilmCraft.CHOREOGRAPHY -> "The choreographer plans dance steps and other coordinated movement."
    FilmCraft.PRODUCTION_SOUND -> "The sound crew records voices and sounds on set."
    FilmCraft.SET_CONSTRUCTION -> "Builders make the rooms and scenery the camera will see."
    FilmCraft.PROPS -> "The props team finds and looks after the objects used in the scenes."
    FilmCraft.EDITING -> "The editor chooses the shots and joins them in the right order."
    FilmCraft.VISUAL_EFFECTS -> "The effects team adds or changes things in the footage after filming."
    FilmCraft.MUSIC -> "The music team creates the score and songs the film will use."
    FilmCraft.SOUND_DESIGN -> "The sound designer builds the final sound world from recordings and new effects."
    FilmCraft.DUBBING -> "The dubbing team records replacement dialogue or another language."
    FilmCraft.COLOR_GRADING -> "The colorist matches the shots and gives the film its final colors."
    FilmCraft.PUBLICITY -> "The publicity team uses posters, trailers and news to get people interested."
    FilmCraft.DISTRIBUTION -> "The distribution team helps get the movie onto screens and out to audiences."
    FilmCraft.CAMERA_OPERATIONS -> "Camera operators set up and run the cameras during the takes."
    FilmCraft.HAIR_STYLING -> "The hair team prepares each look and keeps it consistent between takes."
    FilmCraft.SINGING -> "Singers perform the vocals that the music team has planned."
    FilmCraft.PRACTICAL_EFFECTS -> "This team makes effects you can film on set, such as rain, smoke or moving scenery."
    FilmCraft.TRANSPORTATION -> "The transport team moves people and equipment to the right place on time."
}
