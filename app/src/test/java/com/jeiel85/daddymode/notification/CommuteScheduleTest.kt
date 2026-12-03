package com.jeiel85.daddymode.notification

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CommuteScheduleTest {

    private val seoul = TimeZone.getTimeZone("Asia/Seoul")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        Calendar.getInstance(seoul).apply {
            clear()
            set(year, month - 1, day, hour, minute, second)
        }.timeInMillis

    @Test
    fun laterTodaySchedulesToday() {
        val now = millis(2026, 12, 3, 17, 0)
        assertEquals(
            millis(2026, 12, 3, 18, 30),
            CommuteNotificationHelper.nextTriggerAtMillis(now, 18, 30, seoul)
        )
    }

    @Test
    fun alreadyPassedSchedulesTomorrow() {
        val now = millis(2026, 12, 3, 18, 31)
        assertEquals(
            millis(2026, 12, 4, 18, 30),
            CommuteNotificationHelper.nextTriggerAtMillis(now, 18, 30, seoul)
        )
    }

    @Test
    fun exactlyNowSchedulesTomorrowInsteadOfFiringImmediately() {
        val now = millis(2026, 12, 3, 18, 30)
        assertEquals(
            millis(2026, 12, 4, 18, 30),
            CommuteNotificationHelper.nextTriggerAtMillis(now, 18, 30, seoul)
        )
    }

    @Test
    fun yearBoundaryRollsIntoNextYear() {
        val now = millis(2026, 12, 31, 23, 59)
        assertEquals(
            millis(2027, 1, 1, 18, 30),
            CommuteNotificationHelper.nextTriggerAtMillis(now, 18, 30, seoul)
        )
    }
}
