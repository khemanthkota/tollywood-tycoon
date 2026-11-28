package com.khemanthkota.tollywoodtycoon.empire

internal fun Save.respondToBirthday(notice: StudioNotice, action: NoticeAction, markSeen: Boolean = true): Save {
    require(notice.kind == StudioNoticeKind.BIRTHDAY)
    val (updatedInbox, response) = inbox.respond(
        notice.id, action.id, gameDay, studioSpendingCash().coerceAtLeast(0L), markSeen
    )
    return copy(
        inbox = updatedInbox,
        relationships = if (response.friendshipChange == 0) relationships
            else relationships.change(notice.personId, response.friendshipChange),
        career = career.copy(cash = career.cash - response.costLakh)
    )
}

internal fun Save.processBirthdays(): Save {
    var next = this
    StudioEvents.birthdays(gameDay).filter { it in talentRoster.available }.forEach { talent ->
        val notice = BirthdayNotices.forTalent(talent, gameDay)
        val updatedInbox = next.inbox.enqueue(notice)
        if (updatedInbox != next.inbox) {
            next = next.copy(inbox = updatedInbox)
            if (managers.isNotEmpty() && StudioEvents.managerGift(
                    next.career.cash, next.career.cash.toLong() - next.studioSpendingCash(), next.relationships.score(talent.name)
                )) {
                next = next.respondToBirthday(notice, BirthdayNotices.gift, markSeen = false)
            }
        }
    }
    return next
}

internal fun Save.studioSpendingCash(
    payroll: Int = BusinessCalendar.employeeCost(managers.sumOf { it.salary }, false),
    loanReserve: Long = (career.cash.toLong() - FinanceLedger(career.cash, loans, overdue).month().cash).coerceAtLeast(0L)
): Long {
    val parkedReserve = slots.movies.sumOf { it.commitment().total + payroll.toLong() + loanReserve }
    val activeReserve = pending?.let { movie ->
        movie.plan.budget.toLong() + movie.eventLedger.totalCost +
            EmpireProductionCrafts.assess(crafts).extraCost + movie.crisisReserve(response)
    } ?: 0L
    return career.cash.toLong() - loanReserve - parkedReserve - payroll - activeReserve
}
