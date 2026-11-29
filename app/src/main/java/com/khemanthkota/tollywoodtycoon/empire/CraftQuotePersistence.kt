package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

internal object CraftQuotePersistence {
    fun encode(fees: Map<FilmCraft, Int>): JSONObject = JSONObject().apply {
        fees.forEach { (role, fee) -> put(role.name, fee) }
    }

    fun decode(json: JSONObject?): Map<FilmCraft, Int> =
        if (json == null) emptyMap() else FilmCraft.entries.mapNotNull { role ->
            json.optInt(role.name, -1).takeIf { it in 0..50 }?.let { role to it }
        }.toMap()
}
