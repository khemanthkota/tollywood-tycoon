package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject

internal object EnsembleCastingPersistence {
    fun encode(cast: List<SupportingCastMember>): JSONArray = JSONArray().apply {
        cast.forEach { member ->
            put(JSONObject().put("role", member.role.name).put("talent", member.talent.name).put("feeLakh", member.feeLakh).put("basis",member.priceBasis))
        }
    }

    fun decode(saved: JSONArray?): List<SupportingCastMember> {
        if (saved == null) return emptyList()
        return (0 until saved.length()).mapNotNull { index ->
            val row = saved.optJSONObject(index) ?: return@mapNotNull null
            val role = SupportingRole.entries.firstOrNull { it.name == row.optString("role") } ?: return@mapNotNull null
            val talent = Talent.entries.firstOrNull { it.name == row.optString("talent") } ?: return@mapNotNull null
            val fee = row.optInt("feeLakh", role.feeFor(talent.fee))
            val basis = row.optInt("basis").coerceAtLeast(0)
            SupportingCastMember(role, talent, fee.coerceIn(0, Prices.cash(talent.fee * 2,basis)),basis)
        }
    }
}
