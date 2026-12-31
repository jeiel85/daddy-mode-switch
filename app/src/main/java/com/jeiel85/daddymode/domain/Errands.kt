package com.jeiel85.daddymode.domain

import com.jeiel85.daddymode.data.Errand

/** 퇴근길에 챙길 것. 요일을 고르지 않은 것은 한 번 하면 끝난다. */
object Errands {
    fun repeats(errand: Errand): Boolean = errand.days != 0

    fun days(errand: Errand): Set<Int> = (0..6).filter { errand.days shr it and 1 == 1 }.toSet()

    fun mask(days: Set<Int>): Int = days.sumOf { 1 shl it }

    /** 오늘 보일 것. 끝낸 것도 그날 안에는 보여 잘못 누른 것을 되돌릴 수 있다. */
    fun today(errands: List<Errand>, date: String): List<Errand> =
        errands.filter { if (repeats(it)) Days.dayOfWeek(date) in days(it) else it.doneOn.isEmpty() || it.doneOn == date }.sortedBy { isDone(it, date) }

    fun isDone(errand: Errand, date: String): Boolean = errand.doneOn == date

    /** 아직 챙기지 않은 것. */
    fun left(errands: List<Errand>, date: String): List<Errand> = today(errands, date).filterNot { isDone(it, date) }

    /** 지난날에 끝낸 한 번짜리. 지워도 된다. */
    fun finished(errands: List<Errand>, date: String): List<Errand> = errands.filter { !repeats(it) && it.doneOn.isNotEmpty() && it.doneOn < date }
}
