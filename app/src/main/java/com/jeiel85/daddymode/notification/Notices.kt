package com.jeiel85.daddymode.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.jeiel85.daddymode.AppNames
import com.jeiel85.daddymode.MainActivity
import com.jeiel85.daddymode.R
import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.Resting
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.domain.Shelf

/** 이 앱이 띄우는 알림. */
object Notices {
    const val BACK = 1
    const val ERRANDS = 2
    const val REST = 3

    private fun channel(context: Context, id: String, name: String, description: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT).also { it.description = description })
    }

    fun back(context: Context, held: List<Held>) {
        channel(context, "back", "맡아 둔 알림", "출근할 때 그동안 맡아 둔 알림이 몇 건인지 알립니다")
        show(context, BACK, "back", "맡아 둔 알림 ${held.size}건", Shelf.summary(held) { AppNames.of(context, it) }, MainActivity.ACTION_HELD)
    }

    fun errands(context: Context, errands: List<Errand>) {
        channel(context, "errands", "퇴근길에 챙길 것", "퇴근할 때 적어 둔 것을 알립니다")
        show(context, ERRANDS, "errands", "퇴근길에 챙길 것 ${errands.size}개", errands.joinToString(", ") { it.text }, MainActivity.ACTION_NOW) {
            addAction(0, "다 챙겼어요", ActionReceiver.intent(context, ActionReceiver.ERRANDS_DONE))
        }
    }

    fun rested(context: Context, rest: Resting, end: Long, held: Int) {
        channel(context, "rest", "내려놓기", "휴대폰을 내려놓은 시간이 끝나면 알립니다")
        val (title, body) = restText(rest, end, held)
        show(context, REST, "rest", title, body, if (held > 0) MainActivity.ACTION_HELD else MainActivity.ACTION_NOW)
    }

    fun restText(rest: Resting, end: Long, held: Int): Pair<String, String> =
        "${Say.length(((end - rest.start) / 60_000).toInt())} 동안 내려놓았어요" to
            (if (rest.looks == 0) "한 번도 켜지 않았어요." else "${rest.looks}번 켰어요.") + (if (held == 0) " 그사이 맡은 알림은 없어요" else " 그사이 알림 ${held}건을 맡았어요")

    @SuppressLint("MissingPermission")
    private fun show(context: Context, id: Int, channel: String, title: String, body: String, action: String, extra: NotificationCompat.Builder.() -> Unit = {}) {
        val open = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(body).setContentIntent(open).setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setStyle(NotificationCompat.BigTextStyle().bigText(body)).apply(extra).build()
        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) manager.notify(id, notification) else Log.i("Notices", "알림이 꺼져 있어 $id 를 보이지 않음")
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)
}
