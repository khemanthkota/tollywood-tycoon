package com.khemanthkota.tollywoodtycoon.empire

internal fun Production.supplierSkill(role: FilmCraft) = vendors[craftSuppliers[role]]?.skill

internal fun storyPackages(movie: Production, d: CatalogStory, day: Int, assets: CraftAssets,
                           busy: Collection<FilmCraft>, reserved: Set<String>): StoryPackages =
    StoryPackages(StoryPackageWorkload(movie.duration(1), d.work, d.runtime, d.roles.size, d.locations,
        movie.plan.supportingCast.size, d.background, d.days, productionCraftNeeds(movie),
        d.importance, movie.plan.pricing), day, assets, busy, reserved)

// Unindexed lakh quote. Setup, then meals and unit support per crew-day.
// Cast, travel, locations, equipment and department labor already have separate invoice lines.
internal fun FilmPlan.scoped(script: StoryScript?): FilmPlan {
    val d = script?.detail ?: return this
    if(pricing==0 || operationsQuote!=null) return this
    val crewDays = d.work[7].toLong()*d.days[1]
    return copy(ensemble=ensembleQuote(d), operationsQuote=2+((crewDays*400+99999)/100000).toInt())
}
