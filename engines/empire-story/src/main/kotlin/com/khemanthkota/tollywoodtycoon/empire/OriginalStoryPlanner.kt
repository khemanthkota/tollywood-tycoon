package com.khemanthkota.tollywoodtycoon.empire

/** Shared production inputs: bought scripts and original briefs use the same cost model. */
interface StoryWorkloadDetail {
    val runtime: Int
    val work: List<Int>
    val importance: Map<FilmCraft, Int>
    val locations: Int
    val days: List<Int>
    val needs: Set<FilmCraft>
    val roles: List<String>
    val major: List<Boolean>
    val background: Int
}

/** A locked planning estimate, not a generated screenplay or prediction of audience ratings. */
data class OriginalStoryBrief(
    val genre: Genre,
    val scope: StoryProductionScope,
    override val runtime: Int,
    override val work: List<Int>,
    override val locations: Int,
    override val days: List<Int>,
    override val needs: Set<FilmCraft>,
    override val roles: List<String>,
    override val background: Int,
    val signals: List<String>,
) : StoryWorkloadDetail {
    override val major get() = roles.indices.map { it < 2 }
    override val importance get() = FilmCraft.entries.associateWith { if (it in needs) 85 else 60 }
    init {
        require(runtime in 60..210 && locations in 1..20 && background in 0..200)
        require(work.size == 9 && work.all { it in 0..200 } && work[7] > 0)
        require(days.size == 3 && days.all { it in 1..180 })
        require(roles.size in 3..12 && roles.all { it.isNotBlank() && it.length <= 120 })
        require(signals.size <= 12 && signals.all { it.isNotBlank() && it.length <= 80 })
    }
    val brief: String get() = "${days[0]} days prep · ${days[1]} shooting · ${days[2]} post\n" +
        "$locations locations · ${roles.size} named supporting · $background background performers\n" +
        "${work[7]} estimated crew · ${work[0]} set builds · ${work[1]} stunt blocks · ${work[3]} VFX workload units"
}

/** Optional production requirements supplied by the selected, unlocked genre blend. */
enum class OriginalStoryFeature { ACTION, VFX, PERIOD, CROWD, MUSIC, TRAVEL, SETS, LIGHTING }

object OriginalStoryPlanner {
    /** Transparent offline keyword/genre estimate. Scope is adjustable; explicit needs are retained. */
    fun generate(premise: String, genre: Genre, scopeOverride: StoryProductionScope? = null,
                 features: Set<OriginalStoryFeature> = emptySet()): OriginalStoryBrief {
        require(premise.isNotBlank() && premise.length <= 240)
        val words = Regex("[\\p{L}\\p{N}]+").findAll(premise.lowercase(java.util.Locale.ROOT))
            .map { it.value }.toSet()
        fun has(vararg tags: String) = tags.any { it in words }
        val action = OriginalStoryFeature.ACTION in features || has("fight", "fights", "chase", "chases", "battle", "battles", "war", "explosion", "stunt", "stunts", "rescue", "combat")
        val spectacle = OriginalStoryFeature.VFX in features || has("space", "spaceship", "spaceships", "alien", "aliens", "planet", "magic", "dragon", "dragons", "superhero", "superheroes", "futuristic", "monster", "monsters")
        val historical = OriginalStoryFeature.PERIOD in features || has("historical", "ancient", "kingdom", "palace", "medieval", "empire", "period")
        val crowds = OriginalStoryFeature.CROWD in features || has("crowd", "crowds", "festival", "wedding", "stadium", "protest", "army", "audience", "concert", "parade")
        val music = OriginalStoryFeature.MUSIC in features || has("song", "songs", "dance", "dancing", "dancer", "music", "musical", "concert", "band", "singer", "singing")
        val travel = OriginalStoryFeature.TRAVEL in features || has("journey", "travel", "road", "roads", "train", "trains", "ferry", "car", "cars", "mountain", "desert", "flight", "airplane")
        val specialSets = OriginalStoryFeature.SETS in features
        val locationsFound = listOf(
            "Residential location" to has("home", "house", "apartment", "family", "village"),
            "Industrial location" to has("factory", "workshop", "garage", "mine", "laboratory", "engine"),
            "Public venue" to has("theater", "theatre", "school", "hospital", "market", "stadium", "court"),
            "Outdoor location" to has("forest", "river", "mountain", "desert", "ocean", "beach", "farm"),
            "Transport location" to travel,
            "Special set" to (spectacle || historical || specialSets),
        ).filter { it.second }.map { it.first }
        val signals = buildList {
            if (action) add("Action sequences")
            if (spectacle) add("Visual effects")
            if (historical) add("Period sets and costumes")
            if (crowds) add("Crowd scenes")
            if (music) add("Music and performance")
            if (travel) add("Travel and transport")
            addAll(locationsFound)
        }
        val complexity = listOf(action, spectacle, historical, crowds, music, travel).count { it }
        val recommended = when {
            spectacle || complexity >= 3 -> StoryProductionScope.AMBITIOUS
            complexity > 0 || locationsFound.size >= 2 || genre == Genre.ACTION || genre == Genre.THRILLER -> StoryProductionScope.STANDARD
            else -> StoryProductionScope.LEAN
        }
        val scope = scopeOverride ?: recommended
        val level = scope.quoteWeight
        val locations = maxOf(1 + level * 2, locationsFound.size).coerceAtMost(12)
        val needs = buildSet {
            add(FilmCraft.WRITING)
            add(FilmCraft.CINEMATOGRAPHY)
            add(FilmCraft.PRODUCTION_SOUND)
            if (action || genre == Genre.ACTION) addAll(listOf(FilmCraft.STUNTS, FilmCraft.PRACTICAL_EFFECTS))
            if (spectacle) add(FilmCraft.VISUAL_EFFECTS)
            if (historical || spectacle || specialSets) addAll(listOf(FilmCraft.SET_CONSTRUCTION, FilmCraft.COSTUME, FilmCraft.ART_DIRECTION, FilmCraft.PROPS))
            if (music) addAll(listOf(FilmCraft.MUSIC, FilmCraft.SINGING, FilmCraft.CHOREOGRAPHY))
            if (travel) add(FilmCraft.TRANSPORTATION)
            if (OriginalStoryFeature.LIGHTING in features) add(FilmCraft.LIGHTING)
            if (genre == Genre.ROMANCE) addAll(listOf(FilmCraft.MUSIC, FilmCraft.CHOREOGRAPHY, FilmCraft.COSTUME))
            if (genre == Genre.COMEDY) addAll(listOf(FilmCraft.ACTING, FilmCraft.EDITING))
            if (genre == Genre.THRILLER) addAll(listOf(FilmCraft.LIGHTING, FilmCraft.EDITING))
            if (genre == Genre.DRAMA) addAll(listOf(FilmCraft.ACTING, FilmCraft.DIRECTION))
            if (crowds) add(FilmCraft.CASTING)
        }
        val roles = buildList {
            add(if (action) "Opponent driving the action" else if (genre == Genre.THRILLER) "Person withholding information" else "Rival or source of conflict")
            add(if (travel) "Companion on the journey" else "Close ally of the lead")
            add(if (locationsFound.contains("Industrial location")) "Technician or colleague" else "Supporting character linked to the lead's goal")
            if (music) add("Performer or music collaborator")
            if (historical) add("Period authority or adviser")
            if (spectacle) add("Special-world guide or scientist")
            if (crowds) add("Event organizer")
            if (travel) add("Driver or local guide")
        }
        val sets = (level + (if (historical || spectacle) 3 else if (specialSets) 2 else 0) + (if (locationsFound.size > 2) 1 else 0))
        val stunts = if (action) 2 + level * 2 else if (genre == Genre.ACTION) 1 + level else 0
        val vfx = if (spectacle) 3 + level * 3 else 0
        val crowdDays = if (crowds) 2 + level else 0
        val background = if (crowds) 20 + level * 30 else 2 + level * 4
        val crew = 10 + level * 14 + complexity * 3
        val shoot = 12 + level * 12 + locations + stunts * 2 + vfx + crowdDays
        val days = listOf(7 + level * 6 + sets + complexity, shoot, 9 + level * 7 + vfx * 2)
        val runtime = 90 + level * 15
        val work = listOf(sets, stunts, if (action || genre == Genre.ACTION) 1 + level else 0, vfx, if (music) 3+level else 1, if (music) 2+level else if (genre == Genre.ROMANCE) 1 else 0,
            crowdDays, crew, if (travel) 35 + level * 10 else 10)
        return OriginalStoryBrief(genre, scope, runtime, work, locations, days, needs, roles, background, signals)
    }
}
