package com.jeiel85.daddymode.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.jeiel85.daddymode.ModeApp
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Errands
import kotlinx.coroutines.launch

/** 다음에 바뀌는 때 한 번만 깨운다. 깨어나면 [ModeApp.sync]가 무엇이 바뀌었는지 보고 그다음 알람을 잡는다. */
object Alarms {
    private const val PROMPT = 1
    private const val IDLE = 2
    private const val WINDOW = 10 * 60_000L

    fun sync(context: Context, at: Long?) {
        val manager = context.getSystemService(AlarmManager::class.java)
        fun intent(code: Int) = PendingIntent.getBroadcast(context, code, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (at == null) { manager.cancel(intent(PROMPT)); manager.cancel(intent(IDLE)); return }
        // 정확한 알람 권한 없이 쓸 수 있는 가장 좁은 폭이 10분이다. 이 알람은 휴대폰이 깊이 잠들면 미뤄지므로,
        // 한 시간까지 늦을 수 있어도 잠든 동안 울리는 것을 하나 더 건다. 둘 다 와도 sync는 바뀐 것이 있을 때만 알린다.
        manager.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW, intent(PROMPT))
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(IDLE))
    }
}

/** 브로드캐스트가 끝나기 전에 일을 마친다. */
internal fun BroadcastReceiver.withApp(context: Context, work: suspend (ModeApp) -> Unit) {
    val app = context.applicationContext as ModeApp
    val pending = goAsync()
    app.scope.launch {
        try {
            work(app)
        } catch (e: Exception) {
            // 수신기에는 보여 줄 화면이 없다. 다음에 앱을 열면 다시 맞춘다.
            Log.e("Alarms", "받은 일을 처리하지 못함", e)
        } finally {
            pending.finish()
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = withApp(context) { it.sync() }
}

/** 재부팅과 앱 업데이트로 사라진 알람을 다시 잡는다. 날짜나 시간대를 바꿔도 다시 센다. */
class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in ACTIONS) withApp(context) { it.sync() }
    }

    private companion object {
        val ACTIONS = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)
    }
}

/** 알림과 위젯의 단추. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = withApp(context) { app ->
        when (intent.action) {
            TOGGLE -> app.toggle()
            ERRANDS_DONE -> {
                val today = Days.today()
                app.repository.finish(Errands.left(app.repository.snapshot().errands, today), today)
                Notices.cancel(app, Notices.ERRANDS)
            }
        }
    }

    companion object {
        const val TOGGLE = "com.jeiel85.daddymode.TOGGLE"
        const val ERRANDS_DONE = "com.jeiel85.daddymode.ERRANDS_DONE"

        fun intent(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
            context, action.hashCode(), Intent(context, ActionReceiver::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
