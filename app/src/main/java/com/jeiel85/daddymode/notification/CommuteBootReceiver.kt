package com.jeiel85.daddymode.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 재부팅·시간대 변경 뒤 퇴근 알림 알람을 다시 건다.
 * AlarmManager 알람은 재부팅하면 사라지고, 이 리시버가 없으면 사용자가 앱을 다시 열 때까지
 * 퇴근 알림이 오지 않는다.
 */
class CommuteBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> CommuteNotificationHelper.syncFromPreferences(context)
        }
    }
}
