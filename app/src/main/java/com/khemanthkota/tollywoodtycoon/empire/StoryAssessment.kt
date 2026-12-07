package com.khemanthkota.tollywoodtycoon.empire

internal val StoryScript.scriptQuality: Int
    get() = when (this) {
        StoryScript.LAST_CONVOY -> 78
        StoryScript.THIRD_FLOOR -> 82
        StoryScript.RETURN_TICKET -> 84
        StoryScript.SIGNAL_ROOM -> 80
        StoryScript.RIVER_HOUSE -> 86
        // Unrated scripts receive a stable reader assessment independent of rights price.
        else -> 64 + Math.floorMod(name.hashCode(), 29)
    }

internal val StoryScript.productionQualityAdjustment: Int
    get() = (scriptQuality - 75) / 4

// Stable premise-derived requirements, independent of purchase price and reader score.
// Defaults are conservative; explicit premise signals increase the relevant craft demand.
internal fun StoryScript.craftImportance(craft: FilmCraft): Int {
    val description = premise.lowercase(java.util.Locale.ROOT)
    fun mentions(vararg terms: String) = terms.any { description.contains(it) }
    return when (craft) {
        FilmCraft.WRITING, FilmCraft.DIRECTION -> 95
        FilmCraft.ACTING, FilmCraft.CASTING -> if (genre == Genre.DRAMA || genre == Genre.ROMANCE) 95 else 80
        FilmCraft.VISUAL_EFFECTS, FilmCraft.PRACTICAL_EFFECTS -> when {
            mentions("supernatural", "spaceship", "magic", "monster", "explosion", "battle") -> 90
            genre == Genre.ACTION -> 55
            else -> 15
        }
        FilmCraft.STUNTS -> when {
            mentions("battle", "chase", "fight", "warrior", "rescue") -> 90
            genre == Genre.ACTION -> 75
            genre == Genre.THRILLER -> 45
            else -> 15
        }
        FilmCraft.ART_DIRECTION, FilmCraft.SET_CONSTRUCTION, FilmCraft.COSTUME, FilmCraft.PROPS, FilmCraft.MAKEUP ->
            if (mentions("kingdom", "palace", "historical", "ancient", "period drama")) 95 else 50
        FilmCraft.CHOREOGRAPHY, FilmCraft.SINGING ->
            if (mentions("dance", "musical", "singer", "concert")) 90 else if (genre == Genre.ROMANCE) 60 else 20
        FilmCraft.MUSIC -> if (genre == Genre.ROMANCE || genre == Genre.DRAMA) 85 else 65
        FilmCraft.EDITING -> if (genre == Genre.ACTION || genre == Genre.THRILLER) 95 else 80
        else -> 70
    }
}
