package com.jeiel85.daddymode.notification

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.service.notification.NotificationListenerService.Ranking

/**
 * 아빠모드가 켜진 동안에는 시스템이 알림 소리를 내지 않는다. 통과시킨 알림을 그 앱의 소리와 진동 설정대로 대신 울린다.
 * 방해 금지나 무음이면 원래처럼 울리지 않는다.
 */
object Ring {
    private const val SETTLE = 3_000L
    private var lastGroup = ""
    private var lastAt = 0L
    private val PATTERN = longArrayOf(0, 250, 250, 250)

    fun wants(notification: Notification, importance: Int, allowed: Boolean, updated: Boolean): Boolean {
        if (!allowed || importance < NotificationManager.IMPORTANCE_DEFAULT) return false
        if (updated && notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notification.group != null) {
            val summary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
            if (summary && notification.groupAlertBehavior == Notification.GROUP_ALERT_CHILDREN) return false
            if (!summary && notification.groupAlertBehavior == Notification.GROUP_ALERT_SUMMARY) return false
        }
        return true
    }

    @Suppress("DEPRECATION")
    @Synchronized
    fun play(context: Context, notification: Notification, group: String, ranking: Ranking, updated: Boolean) {
        if (!wants(notification, ranking.importance, ranking.matchesInterruptionFilter(), updated)) return
        val ringer = context.getSystemService(AudioManager::class.java).ringerMode
        if (ringer == AudioManager.RINGER_MODE_SILENT) return
        // 묶음의 알맹이와 머리글이 잇따라 와도 한 번만 울린다.
        val now = SystemClock.elapsedRealtime()
        if (group == lastGroup && now - lastAt < SETTLE) return
        val sound: Uri?
        val vibration: LongArray?
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = ranking.channel ?: return
            // 전화벨로 쓰는 채널은 막히지 않아 시스템이 그대로 울린다.
            if (channel.audioAttributes?.usage == AudioAttributes.USAGE_NOTIFICATION_RINGTONE) return
            sound = channel.sound
            vibration = if (channel.shouldVibrate()) channel.vibrationPattern ?: PATTERN else null
        } else {
            sound = notification.sound ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION).takeIf { notification.defaults and Notification.DEFAULT_SOUND != 0 }
            vibration = notification.vibrate ?: PATTERN.takeIf { notification.defaults and Notification.DEFAULT_VIBRATE != 0 }
        }
        lastGroup = group
        lastAt = now
        if (sound != null && ringer == AudioManager.RINGER_MODE_NORMAL) {
            val ringtone = RingtoneManager.getRingtone(context, sound) ?: RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            ringtone?.apply { audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(); play() }
        }
        // 진동 모드에서는 소리 대신 떤다.
        val pattern = vibration ?: PATTERN.takeIf { ringer == AudioManager.RINGER_MODE_VIBRATE && sound != null } ?: return
        val vibrator = context.getSystemService(Vibrator::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1)) else vibrator.vibrate(pattern, -1)
    }
}
