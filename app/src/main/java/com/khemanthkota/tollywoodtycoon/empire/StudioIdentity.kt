package com.khemanthkota.tollywoodtycoon.empire

enum class StudioPalette(val label: String, val accentArgb: Long, val backgroundArgb: Long) {
    GOLD("Gold", 0xFFFFD080, 0xFF372615),
    OCEAN("Ocean", 0xFF91D8F8, 0xFF173744),
    PLUM("Plum", 0xFFE8B4F1, 0xFF432747),
    JADE("Jade", 0xFF9BE7C4, 0xFF173C33)
}

enum class StudioEmblem(val label: String) {
    REEL("Film reel"), SPOTLIGHT("Spotlight"), FRAME("Clapperboard")
}

data class StudioIdentity(
    val name: String = DEFAULT_NAME,
    val tagline: String = "",
    val palette: StudioPalette = StudioPalette.GOLD,
    val emblem: StudioEmblem = StudioEmblem.REEL
) {
    init {
        require(name.isNotBlank() && name.length <= MAX_NAME_LENGTH && name.none(Char::isISOControl))
        require(tagline.length <= MAX_TAGLINE_LENGTH && tagline.none(Char::isISOControl))
    }

    companion object {
        const val DEFAULT_NAME = "Cinema Empire Studios"
        const val MAX_NAME_LENGTH = 36
        const val MAX_TAGLINE_LENGTH = 64

        fun fromEditor(name: String, tagline: String, palette: StudioPalette, emblem: StudioEmblem): StudioIdentity? {
            val cleanName = normalize(name)
            val cleanTagline = normalize(tagline)
            if (cleanName.isBlank() || cleanName.length > MAX_NAME_LENGTH || cleanTagline.length > MAX_TAGLINE_LENGTH) {
                return null
            }
            return StudioIdentity(cleanName, cleanTagline, palette, emblem)
        }

        private fun normalize(value: String): String =
            value.map { if (it.isISOControl()) ' ' else it }.joinToString("").trim()
    }
}
