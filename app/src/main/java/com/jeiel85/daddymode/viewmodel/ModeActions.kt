package com.jeiel85.daddymode.viewmodel

import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Override

/** 화면이 부탁하는 일. */
interface ModeActions {
    fun update(change: (Settings) -> Settings)
    fun setOverride(override: Override?)
    fun startRest(minutes: Int)
    fun stopRest()
    fun save(errand: Errand)
    fun check(errand: Errand, done: Boolean)
    fun delete(errand: Errand)
    fun open(held: Held)
    fun delete(held: Held)
    fun seeAll()
    fun clearHeld()
    fun clearAll()
    fun notify(text: String)
}

data class Message(val text: String, val undo: (() -> Unit)? = null)
