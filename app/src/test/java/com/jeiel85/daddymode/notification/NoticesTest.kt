package com.jeiel85.daddymode.notification

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.daddymode.ModeApp
import com.jeiel85.daddymode.R
import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.data.House
import com.jeiel85.daddymode.data.Look
import com.jeiel85.daddymode.data.Reason
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Notice
import com.jeiel85.daddymode.domain.Override
import com.jeiel85.daddymode.domain.Rules
import com.jeiel85.daddymode.widget.ModeWidget
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 켜지고 꺼지는 순간의 일과, 알림을 읽고 울리는 규칙. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = ModeApp::class)
class NoticesTest {
    private val app: ModeApp = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(NotificationManager::class.java)

    // 2026-12-17은 목요일이다.
    private fun t(clock: String, date: String = "2026-12-17") = clock.split(":").let { (h, m) -> Days.at(date, h.toInt() * 60 + m.toInt()) }
    private fun sync(clock: String, date: String = "2026-12-17") = runBlocking { app.sync(t(clock, date)) }
    private fun receive(notice: Notice, clock: String) = runBlocking { app.receive(notice, t(clock), t(clock)) }
    private fun house() = runBlocking { app.repository.snapshot() }
    private fun titles() = shadowOf(manager).allNotifications.map { it.extras.getCharSequence(Notification.EXTRA_TITLE).toString() }
    private fun alarm() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.map { it.triggerAtMs }.also { assertEquals("좁은 것과 잠든 동안 울리는 것", 2, it.size) }.distinct()

    @Before
    fun start() {
        runBlocking { app.repository.clearAll() }
        app.settings.update { Settings(ready = true, rules = Rules(setOf("work"))) }
    }

    @Test
    fun aDayFromHomeTimeToTheNextMorning() {
        runBlocking { app.repository.save(Errand(text = "우유")) }
        sync("17:00")
        assertEquals("처음 맞출 때는 알리지 않는다", emptyList<String>(), titles())
        assertEquals(listOf(t("18:00")), alarm())
        assertFalse(receive(Notice("work", "김 부장", "자료"), "17:59"))

        sync("18:00")
        assertEquals(listOf("퇴근길에 챙길 것 1개"), titles())
        sync("18:20")
        assertEquals("같은 상태에서 다시 불려도 한 번만 알린다", 1, titles().size)
        assertEquals(listOf(t("09:00", "2026-12-18")), alarm())
        assertTrue(receive(Notice("work", "김 부장", "내일 회의", room = "팀방"), "19:00"))
        assertFalse(receive(Notice("home", "아내", "우유"), "19:01"))
        assertFalse("빈 묶음 머리글", receive(Notice("work", "", ""), "19:01"))
        house().held.single().run { assertEquals(listOf("work", "김 부장", "[팀방] 내일 회의", Reason.WORK, false), listOf(this.app, title, text, reason, seen)) }

        sync("09:00", "2026-12-18")
        assertEquals("출근하면 챙길 것은 거두고 맡아 둔 것을 알린다", listOf("맡아 둔 알림 1건"), titles())
        sync("09:00", "2026-12-25")
        assertTrue("7일이 지나면 지운다", house().held.isEmpty())
    }

    @Test
    fun theThirdMessageInARowGetsThrough() {
        sync("19:00")
        val notice = Notice("work", "김 부장", "급해요")
        assertEquals(listOf(true, true, false), listOf("19:00", "19:01", "19:02").map { receive(notice, it) })
        assertTrue(receive(notice, "19:30"))
    }

    @Test
    fun aRepostIsJudgedAgainButWrittenOnce() {
        fun again(clock: String) = runBlocking { app.receive(Notice("work", "김 부장", "자료"), t(clock), t(clock), again = true) }
        sync("19:00")
        repeat(2) { assertTrue(receive(Notice("work", "김 부장", "자료"), "19:00")) }
        assertTrue(again("19:01"))
        assertEquals(2, house().held.size)
        app.settings.update { it.copy(override = Override(false, t("21:00"))) }
        assertFalse("꺼 두었으면 다시 뜬 것도 통과한다", again("19:02"))
    }

    @Test
    fun overtimeEndsByItself() {
        sync("18:30")
        app.settings.update { it.copy(override = Override(false, t("20:00"))) }
        sync("18:31")
        assertFalse(receive(Notice("work", "김 부장", "자료"), "19:00"))
        assertEquals(listOf(t("20:00")), alarm())
        sync("20:00")
        assertNull(app.settings.settings.value.override)
        assertTrue(receive(Notice("work", "김 부장", "자료"), "20:01"))
    }

    @Test
    fun puttingThePhoneDown() {
        sync("19:00")
        runBlocking { app.startRest(30, t("19:00")) }
        assertEquals(listOf(t("19:30")), alarm())
        assertTrue(app.holding(t("19:10")))
        assertTrue(receive(Notice("home", "아내", "우유"), "19:10"))
        app.lookBegan(t("19:12"))
        sync("19:31")
        house().rests.single().run { assertEquals(listOf(t("19:00"), t("19:30"), 1L), listOf(start, end, looks.toLong())) }
        assertEquals(listOf("30분 동안 내려놓았어요"), titles())
        assertNull(app.settings.settings.value.resting)
        assertFalse(receive(Notice("home", "아내", "우유"), "19:32"))

        runBlocking { app.startRest(30, t("20:00")); app.stopRest(t("20:00") + 30_000) }
        assertEquals("1분도 안 돼 그만둔 것은 남기지 않는다", 1, house().rests.size)
        runBlocking { app.startRest(30, t("20:00")); app.stopRest(t("20:12")) }
        assertEquals(t("20:12"), house().rests.last { it.start == t("20:00") }.end)
    }

    @Test
    fun remembersOnlyLooksInTheFamilyHours() {
        runBlocking { app.lookEnded(t("19:00"), t("19:00") + 4_000); app.lookEnded(t("12:00"), t("12:10")); app.lookEnded(t("19:00"), t("19:05")) }
        assertEquals(listOf(t("19:00") to t("19:05")), house().looks.map { it.start to it.end })
        assertEquals(1, house().looks.filterIsInstance<Look>().size)
    }

    private fun build(block: NotificationCompat.Builder.() -> Unit) = NotificationCompat.Builder(app, "x").setSmallIcon(R.drawable.ic_notification).apply(block).build()
    private fun read(extras: Bundle) = NoticeReader.read("app", extras, clearable = true, urgent = false)

    @Test
    fun readsEachKindOfNotification() {
        assertEquals(Notice("app", "메일", "긴 글"), read(build { setContentTitle("메일").setContentText("긴…").setStyle(NotificationCompat.BigTextStyle().bigText("긴 글")) }.extras))
        val kim = Person.Builder().setName("김 부장").build()
        val chat = read(build { setStyle(NotificationCompat.MessagingStyle(kim).setConversationTitle("팀방").setGroupConversation(true).addMessage("앞 글", 1, kim).addMessage("끝 글", 2, kim)) }.extras)
        assertEquals(listOf("끝 글", "팀방"), listOf(chat.text, chat.room))
        assertEquals(Notice("app", "", ""), read(Bundle()))
    }

    @Test
    fun ringsOnlyWhatWouldHaveRung() {
        val plain = build { }
        assertTrue(Ring.wants(plain, NotificationManager.IMPORTANCE_DEFAULT, allowed = true, updated = false))
        assertFalse(Ring.wants(plain, NotificationManager.IMPORTANCE_LOW, allowed = true, updated = false))
        assertFalse("방해 금지", Ring.wants(plain, NotificationManager.IMPORTANCE_HIGH, allowed = false, updated = false))
        val once = build { setOnlyAlertOnce(true) }
        assertEquals(listOf(true, false), listOf(false, true).map { Ring.wants(once, NotificationManager.IMPORTANCE_DEFAULT, true, it) })
        val child = build { setGroup("g").setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY) }
        assertFalse(Ring.wants(child, NotificationManager.IMPORTANCE_DEFAULT, true, false))
    }

    private fun widget(settings: Settings, clock: String): List<String> {
        val view = ModeWidget.views(app, House(), settings, t(clock)).apply(LayoutInflater.from(app).context, FrameLayout(app))
        return listOf(R.id.widget_title, R.id.widget_note, R.id.widget_button).map { view.findViewById<TextView>(it).text.toString() }
    }

    @Test
    fun theWidgetSaysWhatIsOn() {
        assertEquals(listOf("아빠모드 켜짐", "내일 오전 9:00까지 · 맡은 알림 0건", "끄기"), widget(Settings(ready = true), "19:00"))
        assertEquals(listOf("아빠모드 꺼짐", "오늘 오후 6:00에 켜져요", "켜기"), widget(Settings(ready = true), "10:00"))
        assertEquals("눌러서 회사 시간을 정해 주세요", widget(Settings(), "10:00")[1])
    }
}
