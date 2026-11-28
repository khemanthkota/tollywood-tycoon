package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject

internal object StudioNoticePersistence {
    fun encode(inbox: NoticeInbox): JSONArray = JSONArray().apply {
        inbox.notices.forEach { notice ->
            put(JSONObject()
                .put("id", notice.id)
                .put("person", notice.personId)
                .put("day", notice.day)
                .put("kind", notice.kind.name)
                .put("response", notice.responseId)
                .put("seen", notice.seen)
                .put("actions", JSONArray().apply {
                    notice.actions.forEach { action ->
                        put(JSONObject().put("id", action.id).put("cost", action.costLakh).put("change", action.friendshipChange))
                    }
                }))
        }
    }

    fun decode(array: JSONArray?): NoticeInbox {
        if (array == null) return NoticeInbox()
        val notices = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val actions = item.getJSONArray("actions")
            StudioNotice(
                id = item.getString("id"),
                personId = item.getString("person"),
                day = item.getInt("day"),
                kind = StudioNoticeKind.valueOf(item.getString("kind")),
                actions = (0 until actions.length()).map { actionIndex ->
                    val action = actions.getJSONObject(actionIndex)
                    NoticeAction(action.getString("id"), action.getInt("cost"), action.getInt("change"))
                },
                responseId = item.optString("response").takeIf { it.isNotEmpty() },
                seen = item.optBoolean("seen")
            )
        }
        return NoticeInbox(notices)
    }
}
