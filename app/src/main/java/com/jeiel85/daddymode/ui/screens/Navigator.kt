package com.jeiel85.daddymode.ui.screens

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

enum class Tab(val route: String, val label: String) { NOW("now", "지금"), HELD("held", "맡은 알림"), EVENING("evening", "저녁"), MORE("more", "더보기") }

/** 화면 이동. 그림만 그리는 시험에서는 [nav]가 없다. */
class Navigator(private val nav: NavController?) {
    fun back() { nav?.popBackStack() }
    fun tab(tab: Tab) = tab(tab.route)

    fun tab(route: String) {
        nav?.navigate(route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun hours() = to("hours")
    fun apps() = to("apps")
    fun words() = to("words")
    fun access() = to("access")
    fun family() = to("family")
    fun errand(id: Long = 0) = to("errand?id=$id")
    fun old() = to("old")

    private fun to(route: String) { nav?.navigate(route) { launchSingleTop = true } }
}
