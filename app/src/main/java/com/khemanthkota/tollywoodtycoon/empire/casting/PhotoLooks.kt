package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** One slot in a person's photo album. [EVERYDAY] is also the picture shown on their profile and casting cards. */
enum class PhotoLook(val label: String, val hint: String) {
    EVERYDAY("Everyday", "Shown on the profile and casting cards"),
    TRADITIONAL("Traditional", "Family stories and dramas"),
    ACTION("Action", "Action, adventure and sports"),
    ROMANTIC("Romantic", "Love stories and musicals"),
    FUN("Fun", "Comedies and college stories"),
    INTENSE("Intense", "Thrillers, crime and horror"),
    PERIOD("Period costume", "History and mythology"),
    FANTASY("Fantasy", "Fantasy and science fiction"),
    EXTRA_1("Extra 1", "Any picture you like"),
    EXTRA_2("Extra 2", "Any picture you like");

    companion object {
        internal fun from(name: String?): PhotoLook? = entries.firstOrNull { it.name == name }
    }
}

/** Looks that suit a genre, best first. */
internal fun StoryGenre?.suitableLooks(): List<PhotoLook> = when (this) {
    null -> emptyList()
    StoryGenre.FAMILY, StoryGenre.DRAMA -> listOf(PhotoLook.TRADITIONAL, PhotoLook.ROMANTIC)
    StoryGenre.ACTION, StoryGenre.ADVENTURE, StoryGenre.SPORTS -> listOf(PhotoLook.ACTION, PhotoLook.INTENSE)
    StoryGenre.ROMANCE, StoryGenre.MUSICAL -> listOf(PhotoLook.ROMANTIC, PhotoLook.TRADITIONAL)
    StoryGenre.COMEDY, StoryGenre.COLLEGE -> listOf(PhotoLook.FUN)
    StoryGenre.CRIME, StoryGenre.THRILLER, StoryGenre.MYSTERY, StoryGenre.HORROR -> listOf(PhotoLook.INTENSE, PhotoLook.ACTION)
    StoryGenre.HISTORICAL, StoryGenre.MYTHOLOGY -> listOf(PhotoLook.PERIOD, PhotoLook.TRADITIONAL)
    StoryGenre.SCI_FI, StoryGenre.FANTASY -> listOf(PhotoLook.FANTASY, PhotoLook.ACTION)
}

/** The player's choice if that photo still exists, then the best look for the genre, then the everyday photo. */
internal fun posterLook(choice: PhotoLook?, genre: StoryGenre?, album: Set<PhotoLook>): PhotoLook? =
    choice?.takeIf { it in album } ?: genre.suitableLooks().firstOrNull { it in album } ?: PhotoLook.EVERYDAY.takeIf { it in album }

/** Genre used to pick looks and artwork. Older films only know their broad genre. */
internal val FilmResult.lookGenre: StoryGenre? get() = storyGenre ?: posterGenre ?: genre?.let { broad -> StoryGenre.entries.firstOrNull { it.name == broad.name } }

/** Careers store only the names of the chosen looks, never a photo. */
internal object PosterLooksPersistence {
    fun encode(looks: Map<Talent, PhotoLook>): JSONObject? = looks.takeIf { it.isNotEmpty() }
        ?.let { JSONObject().apply { it.forEach { (talent, look) -> put(talent.name, look.name) } } }

    fun decode(saved: JSONObject?): Map<Talent, PhotoLook> = saved?.keys()?.asSequence()?.mapNotNull { name ->
        val talent = Talent.entries.firstOrNull { it.name == name } ?: return@mapNotNull null
        PhotoLook.from(saved.optString(name))?.let { talent to it }
    }?.toMap().orEmpty()
}

internal fun Save.withPosterLooks(index: Int, looks: Map<Talent, PhotoLook>): Save? {
    val film = history.getOrNull(index) ?: return null
    return copy(history = history.toMutableList().also { it[index] = film.copy(posterLooks = looks) })
}
