package com.jeiel85.daddymode.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar
import java.util.TimeZone

object CommuteNotificationHelper {
    // DadModeViewModel 과 같은 SharedPreferences 이름·키·기본값.
    const val PREFS_NAME = "dad_mode_settings"
    const val KEY_ENABLED = "notification_enabled"
    const val KEY_HOUR = "notification_hour"
    const val KEY_MINUTE = "notification_minute"
    const val DEFAULT_ENABLED = true
    const val DEFAULT_HOUR = 18
    const val DEFAULT_MINUTE = 30

    /**
     * [nowMillis] 이후 처음 오는 hour:minute 시각(로컬 시간대). 이미 지났거나 지금이면 다음 날.
     */
    fun nextTriggerAtMillis(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DATE, 1)
            }
        }
        return calendar.timeInMillis
    }

    /**
     * 저장된 알림 설정대로 알람을 다시 건다. 재부팅하면 AlarmManager 알람이 모두 지워지므로
     * [CommuteBootReceiver] 가 부팅 직후 이 함수를 부른다.
     */
    fun syncFromPreferences(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ENABLED, DEFAULT_ENABLED)) {
            scheduleNotification(
                context,
                prefs.getInt(KEY_HOUR, DEFAULT_HOUR),
                prefs.getInt(KEY_MINUTE, DEFAULT_MINUTE)
            )
        } else {
            cancelNotification(context)
        }
    }

    fun scheduleNotification(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, CommuteNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Cancel previous repeating alarms
        alarmManager.cancel(pendingIntent)

        val triggerAtMillis = nextTriggerAtMillis(System.currentTimeMillis(), hour, minute)

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelNotification(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, CommuteNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
