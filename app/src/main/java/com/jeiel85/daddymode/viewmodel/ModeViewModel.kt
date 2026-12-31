package com.jeiel85.daddymode.viewmodel

import android.app.ActivityOptions
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jeiel85.daddymode.AppNames
import com.jeiel85.daddymode.InstalledApp
import com.jeiel85.daddymode.ModeApp
import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Override
import com.jeiel85.daddymode.notification.HomeListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ModeViewModel(application: Application) : AndroidViewModel(application), ModeActions {
    private val app = application as ModeApp
    private val repository = app.repository

    /** 화면을 보는 동안 시각을 새로 읽는다. 남은 시간과 켜짐이 눈앞에서 바뀐다. */
    private val clock = flow { while (true) { emit(System.currentTimeMillis()); delay(TICK) } }
    private val touched = MutableStateFlow(0)

    /** 처음 읽는 동안은 null이다. */
    val now: StateFlow<Now?> = combine(repository.house, app.settings.settings, clock, touched) { house, settings, _, _ -> Now(house, settings, System.currentTimeMillis()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val installed = MutableStateFlow<List<InstalledApp>?>(null)
    /** 알림이나 위젯을 눌러 들어왔을 때 열 화면. */
    val request = MutableStateFlow<String?>(null)
    private val messageChannel = Channel<Message>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    /** 앱을 열 때마다 부른다. */
    fun refresh() {
        touched.value++
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { app.sync() }.onFailure { Log.e(TAG, "지금 시각에 맞추지 못함", it) }
            installed.value = AppNames.installed(app)
        }
    }

    private fun work(failure: String = "저장하지 못했어요", block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, failure, e)
                messageChannel.send(Message(failure))
            }
        }
    }

    private suspend fun say(text: String, undo: (() -> Unit)? = null) = messageChannel.send(Message(text, undo))

    override fun update(change: (Settings) -> Settings) {
        app.settings.update(change)
        work("설정을 바꾸지 못했어요") { app.sync() }
    }

    override fun setOverride(override: Override?) = work("바꾸지 못했어요") { app.setOverride(override) }
    override fun startRest(minutes: Int) = work("시작하지 못했어요") { app.startRest(minutes) }
    override fun stopRest() = work("그만두지 못했어요") { app.stopRest() }

    override fun save(errand: Errand) = work { repository.save(errand) }
    override fun check(errand: Errand, done: Boolean) = work { repository.save(errand.copy(doneOn = if (done) Days.today() else "")) }
    override fun delete(errand: Errand) = work("지우지 못했어요") {
        repository.deleteErrand(errand.id)
        say("'${errand.text}' 지웠어요") { work("되돌리지 못했어요") { repository.put(errand) } }
    }

    override fun open(held: Held) = work("앱을 열지 못했어요") {
        repository.see(held.id)
        app.sync()
        val sent = HomeListener.opens[held.app]?.let(::send) ?: false
        if (!sent) {
            val launch = app.packageManager.getLaunchIntentForPackage(held.app)
            if (launch == null) say("여기서 열 수 없는 앱이에요") else app.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun send(intent: PendingIntent): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val options = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            intent.send(app, 0, null, null, null, null, options.toBundle())
        } else intent.send()
        true
    } catch (e: PendingIntent.CanceledException) {
        false
    }

    override fun delete(held: Held) = work("지우지 못했어요") {
        repository.deleteHeld(held.id)
        app.sync()
        say("알림을 지웠어요") { work("되돌리지 못했어요") { repository.put(held) } }
    }

    override fun seeAll() = work { repository.seeAll(); app.sync() }
    override fun clearHeld() = work("지우지 못했어요") { repository.clearHeld(); app.sync(); say("맡아 둔 알림을 모두 지웠어요") }
    override fun clearAll() = work("지우지 못했어요") { repository.clearAll(); HomeListener.opens.clear(); app.sync(); say("기록을 모두 지웠어요") }
    override fun notify(text: String) { messageChannel.trySend(Message(text)) }

    private companion object {
        const val TAG = "Mode"
        const val TICK = 15_000L
    }
}
