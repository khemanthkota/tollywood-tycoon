package com.khemanthkota.tollywoodtycoon.empire

internal fun Save.resourceMarket(movie: Production): CraftQuoteMarket {
    val starts = mutableMapOf<CraftStage, Int>()
    if (pending == null) starts[CraftStage.PRE_PRODUCTION] = gameDay
    var next = if (pending == null) gameDay + movie.duration(0)
        else maxOf(gameDay, stageReadyDay)
    for (index in stage + 1..CraftStage.entries.lastIndex) {
        starts[CraftStage.entries[index]] = next
        next += movie.duration(index)
    }
    val needs = productionCraftNeeds(movie)
    val genres = movie.plan.hybrid?.genres.orEmpty().toSet() + StoryGenre.valueOf(movie.plan.genre.name)
    val exemptions = buildSet {
        if (genres.none { it in setOf(StoryGenre.ACTION, StoryGenre.ADVENTURE, StoryGenre.SPORTS, StoryGenre.CRIME) }) add(FilmCraft.STUNTS)
        if (genres.none { it in setOf(StoryGenre.ROMANCE, StoryGenre.MUSICAL) }) {
            add(FilmCraft.CHOREOGRAPHY)
            add(FilmCraft.SINGING)
        }
        if (genres.none { it in setOf(StoryGenre.FANTASY, StoryGenre.SCI_FI, StoryGenre.HORROR, StoryGenre.HISTORICAL) }) add(FilmCraft.VISUAL_EFFECTS)
    } - needs
    val bookings = slots.movies.flatMap { slot ->
        slot.crafts.filter { (role, source) ->
            source == CraftInvestment.IN_HOUSE && role.stage.ordinal >= slot.stage
        }.keys
    }
    val stageEnds = CraftStage.entries.drop(stage).associateWith { phase ->
        val start = starts[phase]
        if (start == null) maxOf(gameDay + 1, stageReadyDay)
        else start + movie.duration(phase.ordinal)
    }
    val packages = movie.storyWorkload?.takeIf { movie.plan.pricing>0 || movie.originalBrief != null }?.let {
        storyPackages(movie,it,gameDay,conditionedAssets,bookings + craftAssets.busyRoles(gameDay),
            slots.movies.flatMap { slot -> slot.production.craftSuppliers.values }.toSet())
    }
    return CraftQuoteMarket.forProduction(gameDay, movie).copy(
        parkedBookings = bookings + craftAssets.busyRoles(gameDay),
        requiresOwnedCrew = requiresOwnedCrew,
        craftAssets = conditionedAssets,
        packages = packages,
        exemptions = packages?.optional?.toSet() ?: exemptions,
        specialists = craftStaff.availableFor(stageEnds),
        stageStarts = starts,
        directorSkill = movie.plan.director.skill,
        genreNeeds = needs,
        supplierRelationships = relationships,
        allowPartialSavings = pending == movie,
    )
}

internal fun Save.blockedCrewRoles(): Set<FilmCraft> {
    val movie = pending ?: return emptySet()
    if (crafts.none { (role, source) -> role.stage.ordinal == stage && source == CraftInvestment.IN_HOUSE }) return emptySet()
    val market = resourceMarket(movie)
    return crafts.filter { (role, source) ->
        role.stage.ordinal == stage && source == CraftInvestment.IN_HOUSE && market.conflictsWithBookings(role, crafts)
    }.keys
}

internal fun Save.reserveStageCrew(): Save {
    val movie = pending ?: return this
    val phase = CraftStage.entries[stage]
    if (phase == CraftStage.RELEASE) return this
    val existing = CraftSourcingPlan(crafts, movie.craftFees, movie.craftSuppliers)
    val planned = existing.reserveInHouse(phase, existing.cost.toLong(), resourceMarket(movie))
    return copy(crafts = planned.assignments, pending = movie.copy(craftFees = planned.fees, craftSuppliers = planned.suppliers))
}

internal fun productionCraftNeeds(movie: Production): Set<FilmCraft> = movie.storyWorkload?.needs.orEmpty() + when (movie.plan.genre) {
        Genre.ACTION -> setOf(FilmCraft.STUNTS, FilmCraft.PRACTICAL_EFFECTS, FilmCraft.CINEMATOGRAPHY)
        Genre.COMEDY -> setOf(FilmCraft.WRITING, FilmCraft.ACTING, FilmCraft.EDITING)
        Genre.ROMANCE -> setOf(FilmCraft.MUSIC, FilmCraft.CHOREOGRAPHY, FilmCraft.COSTUME)
        Genre.THRILLER -> setOf(FilmCraft.LIGHTING, FilmCraft.PRODUCTION_SOUND, FilmCraft.EDITING)
        Genre.DRAMA -> setOf(FilmCraft.ACTING, FilmCraft.WRITING, FilmCraft.DIRECTION)
    } + when (movie.script) {
        StoryScript.LAST_CONVOY -> setOf(FilmCraft.TRANSPORTATION, FilmCraft.SET_CONSTRUCTION)
        StoryScript.SIGNAL_ROOM -> setOf(FilmCraft.LIGHTING, FilmCraft.SOUND_DESIGN)
        else -> emptySet()
    } + if (StoryGenre.SCI_FI in movie.plan.hybrid?.genres.orEmpty()) setOf(FilmCraft.VISUAL_EFFECTS) else emptySet()
