package com.khemanthkota.tollywoodtycoon.empire

/** Layouts for a full movie poster. A film without a choice uses the style that suits its story. */
enum class PosterStyle(val label: String) {
    SIDE_BY_SIDE("Side by side"), HERO("Big hero"), HEROINE("Big heroine"), FACE_TO_FACE("Face to face"), PAINTED("Painted");

    companion object {
        internal fun from(name: String?): PosterStyle? = entries.firstOrNull { it.name == name }
    }
}

internal fun StoryGenre?.suitableStyle(): PosterStyle = when (suitableLooks().firstOrNull()) {
    PhotoLook.ACTION -> PosterStyle.HERO
    PhotoLook.INTENSE -> PosterStyle.FACE_TO_FACE
    PhotoLook.PERIOD, PhotoLook.FANTASY -> PosterStyle.PAINTED
    else -> PosterStyle.SIDE_BY_SIDE
}

internal fun Save.withPosterStyle(index: Int, style: PosterStyle?): Save? {
    val film = history.getOrNull(index) ?: return null
    return copy(history = history.toMutableList().also { it[index] = film.copy(posterStyle = style) })
}

/** A safe picture name from the movie title. Keeps letters of every language. */
internal fun posterFileName(title: String): String =
    title.replace(Regex("[^\\p{L}\\p{M}\\p{N} _-]+"), " ").replace(Regex("\\s+"), " ").trim().take(60).trim().ifEmpty { "Movie" } + " poster.jpg"

/**
 * Turns a photo into flat brush strokes. Each point takes the color of the calmest of the four patches around it, which
 * keeps edges sharp. Then the colors are made a little richer, like old painted cinema posters. Works offline.
 */
internal object PosterPaint {
    fun paint(pixels: IntArray, width: Int, height: Int, brush: Int = 4): IntArray {
        require(pixels.size == width * height && brush in 1..8)
        val out = IntArray(pixels.size)
        for (y in 0 until height) for (x in 0 until width) {
            var bestSpread = Long.MAX_VALUE
            var red = 0L; var green = 0L; var blue = 0L
            for (patch in 0 until 4) {
                val left = if (patch % 2 == 0) x - brush else x
                val top = if (patch < 2) y - brush else y
                var r = 0L; var g = 0L; var b = 0L; var light = 0L; var squares = 0L
                for (py in top..top + brush) for (px in left..left + brush) {
                    val color = pixels[py.coerceIn(0, height - 1) * width + px.coerceIn(0, width - 1)]
                    val cr = color shr 16 and 255; val cg = color shr 8 and 255; val cb = color and 255
                    r += cr; g += cg; b += cb
                    val value = (cr * 3 + cg * 6 + cb) / 10L
                    light += value; squares += value * value
                }
                val count = (brush + 1L) * (brush + 1)
                val spread = squares * count - light * light
                if (spread < bestSpread) { bestSpread = spread; red = r / count; green = g / count; blue = b / count }
            }
            val gray = (red * 3 + green * 6 + blue) / 10
            fun rich(value: Long, lift: Int) = (gray + (value - gray) * 135 / 100 + lift).coerceIn(0, 255).toInt()
            out[y * width + x] = (pixels[y * width + x] and (255 shl 24)) or (rich(red, 10) shl 16) or (rich(green, 3) shl 8) or rich(blue, -8)
        }
        return out
    }
}
