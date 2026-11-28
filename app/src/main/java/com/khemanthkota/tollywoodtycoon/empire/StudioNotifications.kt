package com.khemanthkota.tollywoodtycoon.empire

internal enum class StudioNoticeKind { BIRTHDAY, MOVIE_HIT, MOVIE_FAILURE, AWARD, ANNIVERSARY, SCHEDULE_CONFLICT, CONTRACT_EXPIRY, PAYMENT_DUE }
internal data class NoticeAction(val id: String, val costLakh: Int, val friendshipChange: Int) {
    init { require(id.isNotBlank() && costLakh >= 0) }
}
internal data class StudioNotice(
    val id: String,
    val personId: String,
    val day: Int,
    val kind: StudioNoticeKind,
    val actions: List<NoticeAction>,
    val responseId: String? = null,
    val seen: Boolean = false
) {
    init { require(id.isNotBlank() && personId.isNotBlank() && day >= 0 && actions.map { it.id }.distinct().size == actions.size) }

    fun actionable(day: Int) = responseId == null && activeOn(day)

    fun activeOn(day: Int) = this.day <= day &&
        (kind != StudioNoticeKind.BIRTHDAY || day - this.day < 7)
}

internal data class NoticeInbox(val notices: List<StudioNotice> = emptyList()) {
    fun due(day: Int) = notices.filter { it.actionable(day) }
    fun unseen(day: Int) = notices.count { it.day <= day && !it.seen }
    fun markSeen(day: Int): NoticeInbox =
        copy(notices = notices.map { if (it.day <= day && !it.seen) it.copy(seen = true) else it })
    fun enqueue(notice: StudioNotice): NoticeInbox = if (notices.any { it.id == notice.id }) this else copy(notices = notices + notice)
    fun respond(id: String, actionId: String, day: Int, availableLakh: Long, markSeen: Boolean = true): Pair<NoticeInbox, NoticeAction> {
        val notice = due(day).first { it.id == id }
        val action = notice.actions.first { it.id == actionId }
        require(action.costLakh <= availableLakh)
        val response = notice.copy(responseId = actionId, seen = notice.seen || markSeen)
        return copy(notices = notices.map { if (it.id == id) response else it }) to action
    }
}

internal object BirthdayNotices {
    val gift = NoticeAction("gift", costLakh = 5, friendshipChange = 2)
    val wish = NoticeAction("wish", costLakh = 0, friendshipChange = 1)
    val dismiss = NoticeAction("dismiss", costLakh = 0, friendshipChange = 0)

    fun forTalent(talent: Talent, day: Int): StudioNotice =
        StudioNotice("birthday:${talent.name}:$day", talent.name, day, StudioNoticeKind.BIRTHDAY, listOf(gift, wish, dismiss))

    fun current(inbox: NoticeInbox, talent: Talent, day: Int): StudioNotice? =
        inbox.notices.lastOrNull { it.kind == StudioNoticeKind.BIRTHDAY && it.personId == talent.name && it.activeOn(day) }
}
