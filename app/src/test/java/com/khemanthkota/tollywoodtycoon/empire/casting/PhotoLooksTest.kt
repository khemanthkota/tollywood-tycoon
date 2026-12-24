package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class PhotoLooksTest {
    private val all = PhotoLook.entries.toSet()

    @Test fun eachStoryGetsASuitableLook() {
        assertEquals(PhotoLook.TRADITIONAL, posterLook(null, StoryGenre.FAMILY, all))
        assertEquals(PhotoLook.ACTION, posterLook(null, StoryGenre.ADVENTURE, all))
        assertEquals(PhotoLook.PERIOD, posterLook(null, StoryGenre.MYTHOLOGY, all))
        for (genre in StoryGenre.entries) {
            assertTrue(genre.name, genre.suitableLooks().isNotEmpty())
            assertFalse(genre.name, PhotoLook.EVERYDAY in genre.suitableLooks())
        }
    }

    @Test fun missingLooksFallBackToTheEverydayPhotoThenTheOriginalPicture() {
        assertEquals(PhotoLook.EVERYDAY, posterLook(null, StoryGenre.FAMILY, setOf(PhotoLook.EVERYDAY, PhotoLook.ACTION)))
        assertNull(posterLook(null, StoryGenre.FAMILY, setOf(PhotoLook.ACTION)))
        assertNull(posterLook(null, StoryGenre.ACTION, emptySet()))
    }

    @Test fun thePlayersChoiceWinsWhileThatPhotoExists() {
        assertEquals(PhotoLook.EXTRA_1, posterLook(PhotoLook.EXTRA_1, StoryGenre.ACTION, all))
        assertEquals(PhotoLook.ACTION, posterLook(PhotoLook.EXTRA_1, StoryGenre.ACTION, all - PhotoLook.EXTRA_1))
    }

    @Test fun choicesAreSavedByNameAndOlderFilmsStillOpen() {
        val looks = mapOf(Talent.NEWCOMER to PhotoLook.ACTION, Talent.SRAVYA_GUMMADI to PhotoLook.TRADITIONAL)
        val film = FilmResult("Family home", 70, 300, 100, 250, 200, 0, genre = Genre.DRAMA, storyGenre = StoryGenre.FAMILY, posterLooks = looks)
        val plan = FilmPlan("Next", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 350, otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true, posterLooks = looks)
        val save = newMarketStudio(42).copy(history = listOf(film), pending = Production(plan, false, 1))
        val text = CareerSaveCodec.encode(save, CashJournal())
        val reopened = CareerSaveCodec.decode(text).save
        assertEquals(looks, reopened.history.single().posterLooks)
        assertEquals(StoryGenre.FAMILY, reopened.history.single().lookGenre)
        assertEquals(looks, reopened.pending?.plan?.posterLooks)
        val old = org.json.JSONObject(text).apply { getJSONArray("history").getJSONObject(0).apply { remove("posterLooks"); remove("storyGenre") } }
        val older = CareerSaveCodec.decode(old.toString()).save.history.single()
        assertEquals(emptyMap<Talent, PhotoLook>(), older.posterLooks)
        assertEquals(StoryGenre.DRAMA, older.lookGenre)
    }

    @Test fun changingAPosterTouchesOnlyThatFilm() {
        val films = listOf("One", "Two").map { FilmResult(it, 70, 300, 100, 250, 200, 0) }
        val save = newMarketStudio(42).copy(history = films)
        val changed = checkNotNull(save.withPosterLooks(1, mapOf(Talent.NEWCOMER to PhotoLook.FUN)))
        assertEquals(films[0], changed.history[0])
        assertEquals(save.career, changed.career)
        assertEquals(PhotoLook.FUN, changed.history[1].posterLooks[Talent.NEWCOMER])
        assertNull(save.withPosterLooks(5, emptyMap()))
    }
}
