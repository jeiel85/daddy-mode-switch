package com.jeiel85.daddymode

import android.app.Application
import android.util.Log
import com.jeiel85.daddymode.data.AppDatabase
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.ModeRepository
import com.jeiel85.daddymode.data.Reason
import com.jeiel85.daddymode.data.Resting
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.data.SettingsStore
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Errands
import com.jeiel85.daddymode.domain.Notice
import com.jeiel85.daddymode.domain.Override
import com.jeiel85.daddymode.domain.Schedule
import com.jeiel85.daddymode.notification.Alarms
import com.jeiel85.daddymode.notification.HomeListener
import com.jeiel85.daddymode.notification.Notices
import com.jeiel85.daddymode.widget.ModeTile
import com.jeiel85.daddymode.widget.ModeWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ModeApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val repository by lazy { ModeRepository(AppDatabase.get(this)) }
    val settings by lazy { SettingsStore.get(this) }
    private val syncLock = Mutex()

    /** 같은 사람이 잇따라 보냈는지 세려면 한 건씩 차례로 봐야 한다. */
    private val takeLock = Mutex()
    private var timer: Job? = null

    /**
     * 지금 시각에 맞춘다. 켜지고 꺼지는 순간의 일(챙길 것 알리기, 맡아 둔 알림 돌려주기)도 여기서 한다.
     * 알람이 늦거나 겹쳐 불려도 되도록, 마지막으로 맞춘 상태와 달라졌을 때만 알린다.
     */
    suspend fun sync(now: Long = System.currentTimeMillis()) = syncLock.withLock {
        val before = settings.settings.value
        if (!before.ready) return@withLock
        val on = before.schedule.isOn(now)
        val rested = before.resting?.takeIf { it.until <= now }
        val current = settings.update { it.copy(wasOn = on, override = it.override?.takeIf { o -> o.until > now }, resting = if (rested == null) it.resting else null) }
        repository.forget(now)
        val house = repository.snapshot()
        if (rested != null) endRest(rested, rested.until, house.held)
        if (before.wasOn != null && before.wasOn != on) {
            if (on) {
                Notices.cancel(this, Notices.BACK)
                val left = Errands.left(house.errands, Days.ofMillis(now))
                if (current.notifyErrands && left.isNotEmpty()) Notices.errands(this, left)
            } else {
                Notices.cancel(this, Notices.ERRANDS)
                val waiting = house.held.filterNot { it.seen }
                if (current.notifyBack && waiting.isNotEmpty()) Notices.back(this, waiting)
            }
        }
        val next = listOfNotNull(current.schedule.nextChange(now), current.resting?.until).minOrNull()
        Alarms.sync(this, next)
        // 알람은 몇 분 늦을 수 있다. 알림 접근이 켜져 있으면 앱이 살아 있으므로 여기서도 제때 맞춘다.
        timer?.cancel()
        timer = next?.let { at -> scope.launch { delay(at - now + 200); catchUp() } }
        HomeListener.refresh()
        ModeWidget.update(this, house, current, now)
        ModeTile.refresh(this)
    }

    /** 알람이 늦어도 화면을 켜거나 알림이 오면 바로 맞춘다. 바뀐 것이 없으면 아무 일도 하지 않는다. */
    fun catchUp(now: Long = System.currentTimeMillis()) {
        val current = settings.settings.value
        val late = current.wasOn != null && current.wasOn != current.schedule.isOn(now) || current.resting?.let { it.until <= now } ?: false
        if (current.ready && late) scope.launch { runCatching { sync() }.onFailure { Log.e("ModeApp", "지금 시각에 맞추지 못함", it) } }
    }

    private suspend fun endRest(rest: Resting, end: Long, held: List<Held>) {
        repository.addRest(rest.start, end, rest.looks)
        Notices.rested(this, rest, end, held.count { it.reason == Reason.REST && it.at >= rest.start })
    }

    /** 다른 앱이 띄운 알림. 맡았으면 true. */
    suspend fun receive(notice: Notice, at: Long, now: Long = System.currentTimeMillis(), again: Boolean = false): Boolean = takeLock.withLock {
        val current = settings.settings.value
        // 시스템이 만든 묶음 머리글처럼 보여 줄 것이 없는 알림은 적지 않는다.
        if (!current.ready || (notice.title.isEmpty() && notice.text.isEmpty())) return@withLock false
        repository.take(notice, at, current.rules, current.schedule.isOn(now), current.isResting(now), again) ?: return@withLock false
        ModeWidget.update(this, repository.snapshot(), current, now)
        true
    }

    /** 맡은 알림을 울리지 않게 막아야 하는 때. */
    fun holding(now: Long = System.currentTimeMillis()): Boolean = settings.settings.value.let { it.ready && it.quiet && (it.schedule.isOn(now) || it.isResting(now)) }

    suspend fun setOverride(override: Override?) {
        settings.update { it.copy(override = override) }
        sync()
    }

    /** 타일과 위젯의 단추. 회사 시간대로 돌아가면 되는 때는 손댄 것을 거두고, 아니면 잠시 바꾼다. */
    suspend fun toggle(now: Long = System.currentTimeMillis()) = setOverride(flipped(settings.settings.value, now))

    suspend fun startRest(minutes: Int, now: Long = System.currentTimeMillis()) {
        settings.update { it.copy(resting = Resting(now, now + minutes * 60_000L)) }
        sync(now)
    }

    /** 끝나기 전에 그만둔다. 1분도 안 됐으면 없던 일로 한다. */
    suspend fun stopRest(now: Long = System.currentTimeMillis()) {
        val rest = settings.settings.value.resting ?: return
        settings.update { it.copy(resting = null) }
        if (now - rest.start >= 60_000) endRest(rest, minOf(now, rest.until), repository.snapshot().held)
        sync(now)
    }

    /** 휴대폰을 켰다. 내려놓은 동안이면 센다. */
    fun lookBegan(at: Long) {
        settings.update { s -> s.resting?.takeIf { at in it.start..it.until }?.let { s.copy(resting = it.copy(looks = it.looks + 1)) } ?: s }
    }

    suspend fun lookEnded(start: Long, end: Long) {
        val current = settings.settings.value
        if (current.ready) repository.addLook(start, end, current.family)
    }

    companion object {
        private const val PAUSE = 2 * 60 * 60_000L

        fun flipped(settings: Settings, now: Long): Override? {
            val want = !settings.schedule.isOn(now)
            val plain = Schedule(settings.hours)
            return if (plain.isOn(now) == want) null else Override(want, (if (want) plain.shiftEnd(now) else null) ?: (now + PAUSE))
        }
    }
}

fun Settings.isResting(now: Long): Boolean = resting?.let { now in it.start until it.until } ?: false
