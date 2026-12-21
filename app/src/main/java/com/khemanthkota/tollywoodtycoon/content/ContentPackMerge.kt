package com.khemanthkota.tollywoodtycoon.content

import org.json.JSONArray
import org.json.JSONObject

internal enum class ContentSection(val field: String, val label: String) {
    THEME("theme", "Theme"), PROFILES("profiles", "Profiles"), ARTWORK("artwork", "Artwork")
}

/** Presentation sections share one atomic encrypted file; imports only touch supplied fields. */
internal object ContentPackMerge {
    private fun json(bytes: ByteArray) = JSONObject(bytes.toString(Charsets.UTF_8))
    private fun encode(value: JSONObject) = value.toString().toByteArray(Charsets.UTF_8).also {
        require(it.size <= ContentPackFormat.MAX_BYTES) { "Combined content exceeds 5 MiB; remove a section first." }
    }

    // Called only after independently validating both input and existing content.
    fun merge(previous: ByteArray?, incoming: ByteArray): ByteArray {
        if (previous == null) return incoming.copyOf()
        val old = json(previous)
        val add = json(incoming)
        normalizeThemes(old)
        if (add.has("theme")) {
            val id = add.getString("id").trim()
            val themes = old.optJSONArray("themes") ?: JSONArray()
            val updated = JSONArray()
            var replaced = false
            for (i in 0 until themes.length()) {
                val entry = themes.getJSONObject(i)
                if (entry.getString("id") == id) {
                    updated.put(JSONObject().put("id", id).put("theme", add.getJSONObject("theme")))
                    replaced = true
                } else updated.put(entry)
            }
            if (!replaced) updated.put(JSONObject().put("id", id).put("theme", add.getJSONObject("theme")))
            require(updated.length() <= ContentPackFormat.MAX_THEMES) { "Remove a saved theme before importing another." }
            old.put("themes", updated).put("activeThemeId", id)
        }
        for (section in listOf(ContentSection.PROFILES, ContentSection.ARTWORK)) {
            if (!add.has(section.field)) continue
            val byId = linkedMapOf<String, JSONObject>()
            val existing = old.optJSONArray(section.field) ?: JSONArray()
            for (i in 0 until existing.length()) {
                val row = existing.getJSONObject(i)
                byId[row.getString("id")] = row
            }
            val updates = add.getJSONArray(section.field)
            for (i in 0 until updates.length()) {
                val row = updates.getJSONObject(i)
                val id = row.getString("id")
                val target = byId[id] ?: JSONObject().put("id", id)
                for (field in row.keys().asSequence()) target.put(field, row.get(field))
                byId[id] = target
            }
            val combined = JSONArray()
            byId.values.forEach { combined.put(it) }
            if (byId.isNotEmpty()) old.put(section.field, combined)
        }
        old.put("id", "local-content").put("name", "Local content")
        return encode(old)
    }

    /** Normalize older single-theme stores without changing their active appearance. */
    private fun normalizeThemes(old: JSONObject) {
        val legacy = old.optJSONObject("theme") ?: return
        val id = old.getString("id").trim()
        old.put("themes", JSONArray().put(JSONObject().put("id", id).put("theme", legacy)))
        old.put("activeThemeId", id)
        old.remove("theme")
    }

    fun selectTheme(previous: ByteArray, id: String?): ByteArray {
        val old = json(previous)
        normalizeThemes(old)
        val themes = old.optJSONArray("themes") ?: JSONArray()
        require(id == null || (0 until themes.length()).any { themes.getJSONObject(it).getString("id") == id }) { "Unknown saved theme" }
        if (id == null) old.remove("activeThemeId") else old.put("activeThemeId", id)
        return encode(old)
    }

    fun deleteTheme(previous: ByteArray, id: String): ByteArray? {
        val old = json(previous)
        normalizeThemes(old)
        val themes = old.optJSONArray("themes") ?: JSONArray()
        val remaining = JSONArray()
        for (i in 0 until themes.length()) {
            val entry = themes.getJSONObject(i)
            if (entry.getString("id") != id) remaining.put(entry)
        }
        require(remaining.length() < themes.length()) { "Unknown saved theme" }
        if (old.optString("activeThemeId") == id) old.remove("activeThemeId")
        if (remaining.length() == 0) old.remove("themes") else old.put("themes", remaining)
        return if (hasContent(old)) encode(old) else null
    }

    private fun hasContent(old: JSONObject) = old.has("theme") ||
        (old.optJSONArray("themes")?.length() ?: 0) > 0 ||
        (old.optJSONArray("profiles")?.length() ?: 0) > 0 ||
        (old.optJSONArray("artwork")?.length() ?: 0) > 0

    fun remove(previous: ByteArray, section: ContentSection): ByteArray? {
        val old = json(previous)
        if (section == ContentSection.THEME) {
            old.remove("themes"); old.remove("activeThemeId"); old.remove("theme")
        } else old.remove(section.field)
        return if (hasContent(old)) encode(old) else null
    }
}
