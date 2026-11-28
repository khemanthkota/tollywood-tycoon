package com.khemanthkota.tollywoodtycoon.empire
import org.junit.Assert.*
import org.junit.Test
class StudioNotificationsTest {
    private val notice = StudioNotice("birthday-1","actor-1",10,StudioNoticeKind.BIRTHDAY,listOf(NoticeAction("wish",0,1),NoticeAction("gift",2,3)))
    @Test fun notificationsFollowGameDays() {
        val inbox = NoticeInbox().enqueue(notice)
        assertTrue(inbox.due(9).isEmpty())
        assertEquals(listOf(notice),inbox.due(10))
    }
    @Test fun duplicateEventsAreIgnored() {
        assertEquals(1,NoticeInbox().enqueue(notice).enqueue(notice).notices.size)
    }
    @Test fun responseIsRecordedOnce() {
        val (updated, action) = NoticeInbox().enqueue(notice).respond(notice.id,"gift",10,2)
        assertEquals(2,action.costLakh)
        assertTrue(updated.due(10).isEmpty())
        assertEquals("gift",updated.notices.single().responseId)
    }
    @Test(expected=IllegalArgumentException::class) fun unaffordableGiftRejected() {
        NoticeInbox().enqueue(notice).respond(notice.id,"gift",10,1)
    }

    @Test fun unseenBirthdayAndReadStateAreIndependentOfResponse() {
        val birthday = BirthdayNotices.forTalent(Talent.NEWCOMER, 35)
        val later = BirthdayNotices.forTalent(Talent.NEWCOMER, 400)
        val inbox = NoticeInbox().enqueue(birthday).enqueue(later)
        val state = inbox.respond(birthday.id, BirthdayNotices.gift.id, 35, 5, markSeen = false).first
        assertEquals(1, state.unseen(35))
        assertEquals(0, state.markSeen(35).unseen(35))
        assertEquals(1, state.markSeen(35).unseen(400))
    }

    @Test fun managerGiftAndPlayerResponseShareTheSameOneTimeDecision() {
        val birthday = Save(gameDay = 35, managers = listOf(StudioManager("manager", Department.TALENT, 75, 80, 15)))
        val managed = birthday.processBirthdays()
        val notice = managed.inbox.notices.single()
        assertEquals(BirthdayNotices.gift.id, notice.responseId)
        assertEquals(1, managed.inbox.unseen(35))
        assertEquals(birthday.career.cash - 5, managed.career.cash)
        assertEquals(52, managed.relationships.score(Talent.NEWCOMER.name))
        assertEquals(managed, managed.processBirthdays())
        assertTrue(runCatching { managed.respondToBirthday(notice, BirthdayNotices.gift) }.isFailure)
    }

    @Test fun birthdayGiftProtectsActiveProductionAndAllowsFreeWishes() {
        val plan = FilmPlan("Test film", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 200)
        val state = Save(career = Career(cash = 204), gameDay = 35, pending = Production(plan, false, 42))
            .processBirthdays()
        val notice = state.inbox.notices.single()
        assertEquals(4L, state.studioSpendingCash())
        assertTrue(runCatching { state.respondToBirthday(notice, BirthdayNotices.gift) }.isFailure)
        val response = state.respondToBirthday(notice, BirthdayNotices.wish)
        assertEquals(state.career.cash, response.career.cash)
        assertEquals(51, response.relationships.score(Talent.NEWCOMER.name))
        assertEquals(0, response.inbox.unseen(35))
        assertTrue(state.inbox.due(42).isEmpty())
    }
}
