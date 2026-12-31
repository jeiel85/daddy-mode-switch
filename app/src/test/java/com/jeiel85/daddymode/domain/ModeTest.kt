package com.jeiel85.daddymode.domain

import com.jeiel85.daddymode.ModeApp
import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.Look
import com.jeiel85.daddymode.data.Reason
import com.jeiel85.daddymode.data.Rest
import com.jeiel85.daddymode.data.Resting
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.notification.Notices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModeTest {
    // 2026-12-17은 목요일이다.
    private fun t(date: String, clock: String) = clock.split(":").let { (h, m) -> Days.at(date, h.toInt() * 60 + m.toInt()) }
    private val office = WorkHours()
    private val night = WorkHours(setOf(4), 22 * 60, 7 * 60)

    @Test
    fun onExactlyWhenWorkIsOver() {
        val s = Schedule(office)
        assertEquals(listOf(true, false, false, true), listOf("08:59", "09:00", "17:59", "18:00").map { s.isOn(t("2026-12-17", it)) })
        assertTrue(s.isOn(t("2026-12-19", "12:00")))
        assertEquals(t("2026-12-17", "18:00"), s.nextChange(t("2026-12-17", "10:00")))
        // 금요일 저녁에 켜지면 월요일 출근까지다.
        assertEquals(t("2026-12-21", "09:00"), s.nextChange(t("2026-12-18", "18:00")))
    }

    @Test
    fun nightShiftEndsTheNextMorning() {
        val s = Schedule(night)
        assertFalse(s.isOn(t("2026-12-18", "06:59")))
        assertTrue(s.isOn(t("2026-12-18", "07:00")))
        assertEquals(t("2026-12-18", "07:00"), s.shiftEnd(t("2026-12-17", "23:00")))
        assertEquals(t("2026-12-24", "22:00"), s.nextChange(t("2026-12-18", "08:00")))
    }

    @Test
    fun alwaysOnWithoutWorkDays() {
        val s = Schedule(WorkHours(emptySet()))
        assertTrue(s.isOn(t("2026-12-17", "10:00")))
        assertNull(s.nextChange(t("2026-12-17", "10:00")))
    }

    @Test
    fun handChangesLastUntilTheirEnd() {
        val off = Schedule(office, Override(false, t("2026-12-17", "21:00")))
        assertFalse(off.isOn(t("2026-12-17", "20:59")))
        assertTrue(off.isOn(t("2026-12-17", "21:00")))
        assertEquals(t("2026-12-17", "21:00"), off.nextChange(t("2026-12-17", "19:00")))
        // 휴가: 이틀 켜 두면 다음 월요일 출근에야 꺼진다.
        assertEquals(t("2026-12-21", "09:00"), Schedule(office, Override(true, t("2026-12-19", "00:00"))).nextChange(t("2026-12-17", "10:00")))
        // 3주 휴가라도 끝난 뒤의 첫 출근을 찾는다. 2027-01-09는 토요일이다.
        assertEquals(t("2027-01-11", "09:00"), Schedule(office, Override(true, t("2027-01-09", "00:00"))).nextChange(t("2026-12-17", "10:00")))
    }

    @Test
    fun switchFlipsAndFlipsBack() {
        val now = t("2026-12-17", "15:00")
        val home = ModeApp.flipped(Settings(hours = office), now)
        assertEquals(Override(true, t("2026-12-17", "18:00")), home)
        assertNull(ModeApp.flipped(Settings(hours = office, override = home), now))
        val evening = t("2026-12-17", "20:00")
        assertEquals(Override(false, t("2026-12-17", "22:00")), ModeApp.flipped(Settings(hours = office), evening))
    }

    private val rules = Rules(setOf("work"), listOf("영업 1팀"), listOf("긴급"))
    private fun judge(n: Notice, on: Boolean = true, resting: Boolean = false, before: Int = 0) = Judge.judge(n, rules, on, resting, before)

    @Test
    fun holdsWorkAndLetsTheRestThrough() {
        assertEquals(Reason.WORK, judge(Notice("work", "김 부장", "내일 회의 자료요")))
        assertEquals(Reason.WORD, judge(Notice("talk", "박 대리", "확인 부탁", room = "영업1팀 공지")))
        assertNull(judge(Notice("talk", "아내", "올 때 우유")))
        // 맡길 말은 이름에서만 찾는다. 식구가 회사 얘기를 했다고 맡지 않는다.
        assertNull(judge(Notice("talk", "아내", "영업1팀 회식이야?")))
        assertNull(judge(Notice("work", "김 부장", "자료"), on = false))
    }

    @Test
    fun neverHoldsWhatMustGetThrough() {
        assertNull(judge(Notice("work", "김 부장", "긴 급 서버 멈춤")))
        assertNull(judge(Notice("work", "통화", "", clearable = false)))
        assertNull(judge(Notice("work", "전화", "", urgentKind = true), resting = true))
        assertEquals(Reason.WORK, judge(Notice("work", "김 부장", "자료"), before = 1))
        assertNull(judge(Notice("work", "김 부장", "자료"), before = 2))
        assertEquals(Reason.WORK, Judge.judge(Notice("work", "김 부장", "자료"), rules.copy(passRepeats = false), true, false, 9))
    }

    @Test
    fun restingHoldsEveryoneEvenAtWork() = assertEquals(Reason.REST, judge(Notice("talk", "아내", "올 때 우유"), on = false, resting = true))

    @Test
    fun countsOnlyTheFamilyHours() {
        val looks = listOf(
            Look(1, t("2026-12-16", "18:20"), t("2026-12-16", "18:40")), Look(2, t("2026-12-16", "20:00"), t("2026-12-16", "20:00") + 40_000), Look(3, t("2026-12-16", "21:00"), t("2026-12-16", "21:00") + 40_000),
            Look(4, t("2026-12-16", "23:00"), t("2026-12-16", "23:30")), Look(5, t("2026-12-15", "19:00"), t("2026-12-15", "19:30")),
        )
        val e = Evenings(looks, FamilyTime())
        assertEquals(Evening("2026-12-16", 3, 11), e.of("2026-12-16"))
        val week = e.week("2026-12-17")
        assertEquals(listOf("2026-12-14", "2026-12-20"), listOf(week.first().date, week.last().date))
        // 14일은 세기 전, 17일은 아직 끝나지 않았다.
        assertEquals(20, e.average(week, "2026-12-17", "2026-12-15"))
        assertNull(e.average(week, "2026-12-17", "2026-12-17"))
        assertEquals("2026-12-14", e.week("2026-12-20").first().date)
        assertFalse(Evenings.overlaps(looks[3], FamilyTime()))
        assertEquals(45, Evenings.rested(listOf(Rest(1, 0, 30 * 60_000, 0), Rest(2, 0, 15 * 60_000, 2))))
    }

    @Test
    fun errandsComeBackOnTheirDays() {
        val milk = Errand(1, "우유", doneOn = "2026-12-16")
        val trash = Errand(2, "분리수거", Errands.mask(setOf(4)), doneOn = "2026-12-10")
        val gift = Errand(3, "선물")
        assertEquals(listOf(trash, gift), Errands.left(listOf(milk, trash, gift), "2026-12-17"))
        assertEquals(listOf(gift), Errands.today(listOf(milk, trash, gift), "2026-12-18"))
        assertEquals(listOf(milk), Errands.finished(listOf(milk, trash, gift), "2026-12-17"))
        assertEquals(listOf(gift, trash.copy(doneOn = "2026-12-17")), Errands.today(listOf(trash.copy(doneOn = "2026-12-17"), gift), "2026-12-17"))
    }

    @Test
    fun saysItPlainly() {
        assertEquals(listOf("오전 12:00", "오후 12:05", "오후 6:30"), listOf(0, 725, 1110).map(Say::clock))
        assertEquals("내일 오전 9:00", Say.coming(t("2026-12-18", "09:00"), t("2026-12-17", "20:00")))
        assertEquals("12월 21일 월요일 오전 9:00", Say.coming(t("2026-12-21", "09:00"), t("2026-12-18", "20:00")))
        assertEquals(listOf("평일", "주말", "매일", "월·수요일", "없음"), listOf(setOf(1, 2, 3, 4, 5), setOf(0, 6), (0..6).toSet(), setOf(3, 1), emptySet()).map(Say::weekdays))
        assertEquals("30분 동안 내려놓았어요" to "2번 켰어요. 그사이 알림 3건을 맡았어요", Notices.restText(Resting(0, 0, 2), 30 * 60_000, 3))
        val held = listOf("a", "a", "b", "c", "d").mapIndexed { i, app -> Held(i + 1L, app, "", "", i.toLong(), Reason.WORK) }
        assertEquals("A 2, B 1, C 1 외 1개 앱", Shelf.summary(held) { it.uppercase() })
    }
}
