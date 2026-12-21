package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

internal object StudioIdentityPersistence {
    fun encode(identity: StudioIdentity): JSONObject = JSONObject()
        .put("name", identity.name)
        .put("tagline", identity.tagline)
        .put("palette", identity.palette.name)
        .put("emblem", identity.emblem.name)

    fun decode(json: JSONObject?): StudioIdentity {
        if (json == null) return StudioIdentity()
        val palette = StudioPalette.entries.firstOrNull { it.name == json.optString("palette") } ?: StudioPalette.GOLD
        val emblem = StudioEmblem.entries.firstOrNull { it.name == json.optString("emblem") } ?: StudioEmblem.REEL
        return StudioIdentity.fromEditor(json.optString("name", StudioIdentity.DEFAULT_NAME), json.optString("tagline"), palette, emblem)
            ?: StudioIdentity(palette = palette, emblem = emblem)
    }
}
