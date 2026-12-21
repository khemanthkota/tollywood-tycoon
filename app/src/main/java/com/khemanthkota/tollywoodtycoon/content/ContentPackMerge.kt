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
        if (add.has("theme")) old.put("theme", add.getJSONObject("theme"))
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

    fun remove(previous: ByteArray, section: ContentSection): ByteArray? {
        val old = json(previous)
        old.remove(section.field)
        if (!old.has("theme") && (old.optJSONArray("profiles")?.length() ?: 0) == 0 &&
            (old.optJSONArray("artwork")?.length() ?: 0) == 0) return null
        return encode(old)
    }
}
