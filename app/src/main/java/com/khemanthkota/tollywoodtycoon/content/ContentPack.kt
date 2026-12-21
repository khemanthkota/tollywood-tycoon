package com.khemanthkota.tollywoodtycoon.content

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Presentation-only data. Never used to compute game rules, prices or saved identities. */
internal data class ContentPack(
    val id: String, val name: String, val theme: PackTheme?,
    val profiles: Map<String, PackProfile>, val encryptedAtRest: Boolean = false,
    val artwork: Map<String, ByteArray> = emptyMap()
)
internal data class PackTheme(
    val label: String, val gradient: List<String>, val heroImage: ByteArray?, val stageColor: String?
)
internal data class PackProfile(val biography: String?, val portrait: ByteArray?)

internal object ContentPackFormat {
    const val MAX_BYTES = 5 * 1024 * 1024
    const val MAX_IMAGE_BYTES = 768 * 1024
    private val packId = Regex("[a-z0-9][a-z0-9_-]{0,63}")
    private val hex = Regex("#[0-9a-fA-F]{6}")

    fun readBounded(input: InputStream, maximum: Int = MAX_BYTES): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            require(output.size() + count <= maximum) { "Content pack exceeds storage limit" }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    fun parse(bytes: ByteArray, rosterIds: Set<String>, artworkIds: Set<String> = emptySet(), image: (String, Int) -> ByteArray): ContentPack {
        require(bytes.size <= MAX_BYTES) { "Content pack exceeds 5 MiB" }
        val pack = JSONObject(bytes.toString(Charsets.UTF_8))
        pack.only("formatVersion", "id", "name", "theme", "profiles", "artwork")
        require(pack.opt("formatVersion") == 1) { "Unsupported content pack version" }
        val id = pack.str("id", 64)
        require(packId.matches(id)) { "Invalid pack ID" }
        val name = pack.str("name", 80)
        val theme = if (pack.has("theme")) {
            val t = pack.getJSONObject("theme")
            t.only("label", "gradient", "heroImage", "stageColor")
            val colors = t.getJSONArray("gradient")
            require(colors.length() in 2..4) { "Theme needs 2–4 colors" }
            val gradient = (0 until colors.length()).map { index ->
                requireColor(colors.getString(index))
            }
            PackTheme(t.str("label", 80), gradient, t.optionalImage("heroImage", 2048, image),
                t.optionalString("stageColor", 7)?.let(::requireColor))
        } else null
        val roster = linkedMapOf<String, PackProfile>()
        val profiles = if (pack.has("profiles")) pack.getJSONArray("profiles") else JSONArray()
        require(profiles.length() <= 200) { "Too many profiles in one pack" }
        for (index in 0 until profiles.length()) {
            val p = profiles.getJSONObject(index)
            p.only("id", "biography", "portrait")
            val key = p.str("id", 96)
            require(key in rosterIds) { "Unknown existing profile ID: $key" }
            require(!roster.containsKey(key)) { "Duplicate profile ID: $key" }
            val biography = p.optionalString("biography", 1200)
            val portrait = p.optionalImage("portrait", 1024, image)
            require(biography != null || portrait != null) { "Profile needs a biography or photo" }
            roster[key] = PackProfile(biography, portrait)
        }
        val artwork = linkedMapOf<String, ByteArray>()
        val assets = if (pack.has("artwork")) pack.getJSONArray("artwork") else JSONArray()
        require(assets.length() <= 200) { "Too many artwork updates" }
        for (index in 0 until assets.length()) {
            val entry = assets.getJSONObject(index)
            entry.only("id", "image")
            val key = entry.str("id", 96)
            require(key in artworkIds) { "Unknown existing artwork ID: $key" }
            require(key !in artwork) { "Duplicate artwork ID: $key" }
            artwork[key] = requireNotNull(entry.optionalImage("image", 2048, image)) { "Artwork needs an image" }
        }
        require(theme != null || roster.isNotEmpty() || artwork.isNotEmpty()) { "Nothing to import" }
        return ContentPack(id, name, theme, roster.toMap(), artwork = artwork.toMap())
    }

    private fun requireColor(value: String): String {
        require(hex.matches(value)) { "Colors must use #RRGGBB" }
        return value
    }
    private fun JSONObject.only(vararg permitted: String) {
        val allowed = permitted.toSet()
        require(keys().asSequence().all { it in allowed }) { "Unsupported field in content pack" }
    }
    private fun JSONObject.str(key: String, max: Int): String {
        val raw = opt(key)
        require(raw is String) { "Missing or invalid $key" }
        val value = raw.trim()
        require(value.isNotEmpty() && value.length <= max) { "Invalid length for $key" }
        return value
    }
    private fun JSONObject.optionalString(key: String, max: Int) = if (has(key)) str(key, max) else null
    private fun JSONObject.optionalImage(key: String, dimension: Int, image: (String, Int) -> ByteArray): ByteArray? {
        if (!has(key)) return null
        val encoded = str(key, ((MAX_IMAGE_BYTES + 2) / 3) * 4)
        return image(encoded, dimension).also { require(it.isNotEmpty() && it.size <= MAX_IMAGE_BYTES) { "Image too large" } }
    }
}
