package com.jeiel85.daddymode.domain

/** 회사 시간. [days]는 일요일이 0이고, [end]가 [start]보다 이르면 이튿날 끝나는 밤 근무다. */
data class WorkHours(val days: Set<Int> = setOf(1, 2, 3, 4, 5), val start: Int = 9 * 60, val end: Int = 18 * 60)

/** 손으로 켜거나 끈 것. [until]이 지나면 회사 시간대로 돌아간다. */
data class Override(val on: Boolean, val until: Long)

/** 회사 시간이 아닐 때 아빠모드가 켜진다. */
class Schedule(private val hours: WorkHours, private val override: Override? = null) {
    private fun shifts(around: Long): List<LongRange> {
        val today = Days.ofMillis(around)
        return (-1..8).map { Days.plus(today, it) }.filter { Days.dayOfWeek(it) in hours.days }.map { date ->
            val last = if (hours.end > hours.start) date else Days.plus(date, 1)
            Days.at(date, hours.start) until Days.at(last, hours.end)
        }
    }

    fun atWork(at: Long): Boolean = shifts(at).any { at in it }

    fun isOn(at: Long): Boolean = override?.takeIf { at < it.until }?.on ?: !atWork(at)

    /** 켜짐과 꺼짐이 다음에 바뀌는 때. 회사 가는 날이 없으면 null. */
    fun nextChange(now: Long): Long? {
        val on = isOn(now)
        // 긴 휴가가 끝난 뒤의 출근까지 보려면 끝나는 날 둘레의 근무도 봐야 한다.
        val near = shifts(now) + override?.until?.let(::shifts).orEmpty()
        return (near.flatMap { listOf(it.first, it.last + 1) } + listOfNotNull(override?.until)).filter { it > now }.sorted().firstOrNull { isOn(it) != on }
    }

    /** 다음 출근. 회사에 있는 동안은 그다음 출근이다. */
    fun nextStart(now: Long): Long? = shifts(now).map { it.first }.firstOrNull { it > now }

    /** 지금 근무가 끝나는 때. */
    fun shiftEnd(now: Long): Long? = shifts(now).firstOrNull { now in it }?.let { it.last + 1 }
}
