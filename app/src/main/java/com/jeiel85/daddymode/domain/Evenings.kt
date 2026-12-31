package com.jeiel85.daddymode.domain

import com.jeiel85.daddymode.data.Look
import com.jeiel85.daddymode.data.Rest

/** 날마다 식구와 보내려는 시간. 자정을 넘기지 않는다. */
data class FamilyTime(val from: Int = 18 * 60 + 30, val to: Int = 21 * 60 + 30)

/** 하루 저녁에 휴대폰을 본 만큼. */
data class Evening(val date: String, val times: Int, val minutes: Int)

class Evenings(private val looks: List<Look>, private val family: FamilyTime) {
    fun of(date: String): Evening {
        val from = Days.at(date, family.from)
        val to = Days.at(date, family.to)
        val parts = looks.map { maxOf(it.start, from) to minOf(it.end, to) }.filter { (a, b) -> b > a }
        // 1분이 안 되게 여러 번 본 것도 모이면 드러나게 초까지 더한 뒤에 분으로 바꾼다.
        return Evening(date, parts.size, ((parts.sumOf { (a, b) -> b - a } + 30_000) / 60_000).toInt())
    }

    /** [today]가 든 주의 월요일부터 일요일까지. [back]주 앞으로 갈 수 있다. */
    fun week(today: String, back: Int = 0): List<Evening> {
        val monday = Days.plus(today, -((Days.dayOfWeek(today) + 6) % 7) - 7 * back)
        return (0..6).map { of(Days.plus(monday, it)) }
    }

    /** 세기 시작한 날부터 어제까지의 하루 평균. 오늘 저녁은 아직 끝나지 않아 넣지 않는다. */
    fun average(week: List<Evening>, today: String, since: String): Int? =
        week.filter { it.date < today && it.date >= since }.takeIf { it.isNotEmpty() }?.let { days -> days.sumOf { it.minutes } / days.size }

    companion object {
        fun overlaps(look: Look, family: FamilyTime): Boolean =
            listOf(Days.ofMillis(look.start), Days.ofMillis(look.end)).any { look.end > Days.at(it, family.from) && look.start < Days.at(it, family.to) }

        /** 내려놓은 시간의 합(분). 일찍 그만둔 것은 그때까지만 센다. */
        fun rested(rests: List<Rest>): Int = rests.sumOf { ((it.end - it.start) / 60_000).toInt() }
    }
}
