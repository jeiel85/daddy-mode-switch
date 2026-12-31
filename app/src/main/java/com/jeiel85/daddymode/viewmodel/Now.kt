package com.jeiel85.daddymode.viewmodel

import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.House
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Errands
import com.jeiel85.daddymode.domain.Evening
import com.jeiel85.daddymode.domain.Evenings
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.domain.Schedule

/** 화면이 그리는 지금. */
class Now(val house: House, val settings: Settings, val at: Long) {
    val today: String = Days.ofMillis(at)
    val on: Boolean = settings.schedule.isOn(at)
    val changesAt: Long? = settings.schedule.nextChange(at)

    /** 손으로 바꾼 것이 아직 살아 있다. */
    val overridden: Boolean = settings.override?.let { it.until > at && Schedule(settings.hours).isOn(at) != on } ?: false
    val atWork: Boolean = Schedule(settings.hours).atWork(at)
    val waiting: List<Held> = house.held.filterNot { it.seen }
    val errands: List<Errand> = Errands.today(house.errands, today)
    val restLeft: Int? = settings.resting?.takeIf { it.until > at }?.let { ((it.until - at + 59_999) / 60_000).toInt() }
    val evenings = Evenings(house.looks, settings.family)
    val evening: Evening = evenings.of(today)

    fun coming(time: Long): String = Say.coming(time, at)
}
