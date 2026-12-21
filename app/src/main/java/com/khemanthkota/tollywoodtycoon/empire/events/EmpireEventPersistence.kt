package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject

internal object EmpireEventPersistence {
    fun encode(ledger: EventLedger): JSONObject = JSONObject()
        .put("pending", ledger.pendingId ?: "")
        .put("decisions", encodeDecisions(ledger.decisions))

    fun encodeDecisions(decisions: List<EventDecision>): JSONArray = JSONArray().apply {
        decisions.forEach { decision ->
            put(JSONObject().put("event", decision.eventId).put("choice", decision.choiceId)
                .put("day", decision.day).put("cost", decision.cost)
                .put("quality", decision.quality).put("delay", decision.delay))
        }
    }

    fun decodeDecisions(items: JSONArray?): List<EventDecision> {
        if (items == null) return emptyList()
        return (0 until items.length()).map { index ->
            val decision = items.getJSONObject(index)
            EventDecision(decision.getString("event"), decision.getString("choice"), decision.getInt("day"),
                decision.getInt("cost"), decision.getInt("quality"), decision.getInt("delay"))
        }
    }

    fun decode(json: JSONObject?): EventLedger {
        if (json == null) return EventLedger()
        val decisions = decodeDecisions(json.optJSONArray("decisions"))
        val pending = json.optString("pending").takeIf { id ->
            EmpireEventCatalog.find(id) != null && decisions.none { it.eventId == id }
        }
        return EventLedger(pending, decisions)
    }
}
