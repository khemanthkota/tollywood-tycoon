package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

internal object StudioCraftStaffPersistence {
    fun encode(staff: CraftStaff): JSONObject = JSONObject().apply {
        put("contractEnds", JSONObject().apply {
            staff.contractEnds.forEach { (role, end) -> put(role.name, end) }
        })
        staff.specialists.forEach { (role, specialist) ->
            put(role.name, JSONObject().put("skill", specialist.skill).put("filmCredits", specialist.filmCredits))
        }
    }

    fun decode(json: JSONObject?): CraftStaff = CraftStaff(
        CraftStaffRole.entries.mapNotNull { role ->
            val saved = json?.optJSONObject(role.name) ?: return@mapNotNull null
            val skill = saved.optInt("skill", 55).coerceIn(55, CraftSpecialist.MAX_SKILL)
            val credits = saved.optInt("filmCredits").coerceAtLeast(0)
            role to CraftSpecialist(skill, credits)
        }.toMap(),
        CraftStaffRole.entries.mapNotNull { role ->
            json?.optJSONObject("contractEnds")?.optInt(role.name)?.takeIf { it > 0 }?.let { role to it }
        }.toMap()
    )
}
