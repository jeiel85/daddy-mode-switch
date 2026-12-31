package com.jeiel85.daddymode.domain

/** 시각과 길이를 사람이 읽는 말로. */
object Say {
    /** 1110 → "오후 6:30" */
    fun clock(minutes: Int): String {
        val h = minutes / 60 % 24
        return (if (h < 12) "오전 " else "오후 ") + (if (h % 12 == 0) 12 else h % 12) + ":" + (minutes % 60).toString().padStart(2, '0')
    }

    /** 다가올 때. 오늘과 내일은 날짜 대신 그렇게 부른다. */
    fun coming(at: Long, now: Long): String {
        val date = Days.ofMillis(at)
        return day(date, Days.ofMillis(now)) + " " + clock(Days.minuteOf(at))
    }

    fun day(date: String, today: String): String = when (Days.between(today, date)) {
        0 -> "오늘"
        1 -> "내일"
        -1 -> "어제"
        else -> "${Days.monthDay(date)} ${Days.weekday(date)}요일"
    }

    /** 95 → "1시간 35분" */
    fun length(minutes: Int): String = when {
        minutes < 60 -> "${minutes}분"
        minutes % 60 == 0 -> "${minutes / 60}시간"
        else -> "${minutes / 60}시간 ${minutes % 60}분"
    }

    /** 고른 요일. 이어져 있으면 줄여 부른다. */
    fun weekdays(days: Set<Int>): String {
        val order = listOf(1, 2, 3, 4, 5, 6, 0)
        val picked = order.filter { it in days }
        return when {
            picked.isEmpty() -> "없음"
            picked.size == 7 -> "매일"
            picked == listOf(1, 2, 3, 4, 5) -> "평일"
            picked == listOf(6, 0) -> "주말"
            else -> picked.joinToString("·", postfix = "요일") { Days.WEEKDAYS[it].toString() }
        }
    }
}
