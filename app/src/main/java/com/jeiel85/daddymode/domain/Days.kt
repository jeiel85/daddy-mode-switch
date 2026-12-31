package com.jeiel85.daddymode.domain

import java.util.Calendar
import java.util.TimeZone

/** YYYY-MM-DD 문자열 날짜 계산. minSdk 24에는 java.time이 없어 필요한 만큼만 직접 센다. */
object Days {
    const val WEEKDAYS = "일월화수목금토"

    // String.format은 기기 언어에 따라 아라비아 숫자가 아닌 숫자를 쓸 수 있다.
    fun format(year: Int, month: Int, day: Int): String =
        year.toString().padStart(4, '0') + "-" + month.toString().padStart(2, '0') + "-" + day.toString().padStart(2, '0')

    fun ofMillis(millis: Long, zone: TimeZone = TimeZone.getDefault()): String =
        Calendar.getInstance(zone).run {
            timeInMillis = millis
            format(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))
        }

    fun today(): String = ofMillis(System.currentTimeMillis())

    private fun utc(date: String): Calendar {
        val (y, m, d) = date.split("-").map { it.toInt() }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m - 1, d) }
    }

    /** 날짜 선택 창(Material)이 쓰는 UTC 자정. */
    fun toUtcMillis(date: String): Long = utc(date).timeInMillis

    fun fromUtcMillis(millis: Long): String = ofMillis(millis, TimeZone.getTimeZone("UTC"))

    fun plus(date: String, days: Int): String = fromUtcMillis(toUtcMillis(date) + days * 86_400_000L)

    /** [from]에서 [to]까지의 날수. 같은 날이면 0. */
    fun between(from: String, to: String): Int = ((toUtcMillis(to) - toUtcMillis(from)) / 86_400_000L).toInt()

    /** 그날 자정에서 [minutes]분 지난 때. 기기 시간대의 시계로 센다. */
    fun at(date: String, minutes: Int, zone: TimeZone = TimeZone.getDefault()): Long {
        val (y, m, d) = date.split("-").map { it.toInt() }
        return Calendar.getInstance(zone).apply { clear(); set(y, m - 1, d, minutes / 60, minutes % 60, 0) }.timeInMillis
    }

    /** 자정에서 몇 분 지났는지. */
    fun minuteOf(millis: Long, zone: TimeZone = TimeZone.getDefault()): Int =
        Calendar.getInstance(zone).run { timeInMillis = millis; get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE) }

    /** 일요일이 0. */
    fun dayOfWeek(date: String): Int = utc(date).get(Calendar.DAY_OF_WEEK) - 1

    fun weekday(date: String): Char = WEEKDAYS[dayOfWeek(date)]

    fun long(date: String): String {
        val (y, m, d) = date.split("-").map { it.toInt() }
        return "${y}년 ${m}월 ${d}일 ${weekday(date)}요일"
    }

    fun monthDay(date: String): String {
        val (_, m, d) = date.split("-").map { it.toInt() }
        return "${m}월 ${d}일"
    }
}
