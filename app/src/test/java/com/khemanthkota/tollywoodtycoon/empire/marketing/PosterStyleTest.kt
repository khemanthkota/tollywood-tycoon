package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class PosterStyleTest {
    @Test fun storiesSuggestAStyle() {
        assertEquals(PosterStyle.HERO, StoryGenre.ACTION.suitableStyle())
        assertEquals(PosterStyle.SIDE_BY_SIDE, StoryGenre.FAMILY.suitableStyle())
        assertEquals(PosterStyle.FACE_TO_FACE, StoryGenre.THRILLER.suitableStyle())
        assertEquals(PosterStyle.PAINTED, StoryGenre.MYTHOLOGY.suitableStyle())
        assertEquals(PosterStyle.SIDE_BY_SIDE, (null as StoryGenre?).suitableStyle())
    }

    @Test fun fileNamesAreSafeInEveryLanguage() {
        assertEquals("River Home poster.jpg", posterFileName("River: Home?"))
        assertEquals("బాహుబలి poster.jpg", posterFileName("బాహుబలి"))
        assertEquals("Movie poster.jpg", posterFileName("../..//"))
        assertTrue(posterFileName("a".repeat(300)).length < 80)
    }

    @Test fun paintKeepsEdgesAndRemovesNoise() {
        val size = 40
        val random = kotlin.random.Random(1)
        // Dark left half and light right half with noise on both.
        val photo = IntArray(size * size) { val v = (if (it % size < size / 2) 60 else 200) + random.nextInt(-20, 21); (255 shl 24) or (v shl 16) or (v shl 8) or v }
        val painted = PosterPaint.paint(photo, size, size)
        fun green(pixels: IntArray, x: Int, y: Int) = pixels[y * size + x] shr 8 and 255
        fun spread(pixels: IntArray) = (5 until 15).flatMap { x -> (5 until 35).map { green(pixels, x, it) } }.let { it.max() - it.min() }
        assertTrue(spread(painted) < spread(photo) / 2)
        assertTrue(green(painted, size / 2 + 1, 20) - green(painted, size / 2 - 2, 20) > 100)
        assertTrue(painted.all { it ushr 24 == 255 })
        assertEquals(1, PosterPaint.paint(IntArray(1) { -1 }, 1, 1).size)
    }

    @Test fun styleIsSavedWithTheFilm() {
        val film = FilmResult("One", 70, 300, 100, 250, 200, 0)
        val save = checkNotNull(newMarketStudio(42).copy(history = listOf(film)).withPosterStyle(0, PosterStyle.PAINTED))
        val text = CareerSaveCodec.encode(save, CashJournal())
        assertEquals(PosterStyle.PAINTED, CareerSaveCodec.decode(text).save.history.single().posterStyle)
        val old = org.json.JSONObject(text).apply { getJSONArray("history").getJSONObject(0).remove("posterStyle") }
        assertNull(CareerSaveCodec.decode(old.toString()).save.history.single().posterStyle)
        assertNull(save.withPosterStyle(3, null))
    }
}
