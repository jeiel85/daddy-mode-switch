package com.jeiel85.daddymode.domain

import com.jeiel85.daddymode.data.Held

/** 맡아 둔 알림을 보여 줄 모양으로 묶는다. */
object Shelf {
    /** 앱마다 몇 건인지. 많은 것부터. */
    fun counts(held: List<Held>): List<Pair<String, Int>> = held.groupingBy { it.app }.eachCount().toList().sortedByDescending { it.second }

    fun summary(held: List<Held>, name: (String) -> String): String =
        counts(held).let { all -> all.take(3).joinToString(", ") { (app, n) -> "${name(app)} $n" } + if (all.size > 3) " 외 ${all.size - 3}개 앱" else "" }

    /** 날짜 → 앱 → 알림. 모두 새것부터. */
    fun byDay(held: List<Held>): List<Pair<String, List<Pair<String, List<Held>>>>> =
        held.sortedByDescending { it.at }.groupBy { Days.ofMillis(it.at) }.map { (date, list) -> date to list.groupBy { it.app }.toList() }
}
