package com.jeiel85.daddymode.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.jeiel85.daddymode.MainActivity
import com.jeiel85.daddymode.R
import com.jeiel85.daddymode.data.House
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.notification.ActionReceiver
import com.jeiel85.daddymode.notification.withApp

/** 켜져 있는지와 맡아 둔 알림 수, 켜고 끄는 단추. */
class ModeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        withApp(context) { update(it, it.repository.snapshot(), it.settings.settings.value, System.currentTimeMillis()) }

    companion object {
        fun update(context: Context, house: House, settings: Settings, now: Long) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, ModeWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context, house, settings, now))
        }

        fun views(context: Context, house: House, settings: Settings, now: Long): RemoteViews {
            val on = settings.schedule.isOn(now)
            val until = settings.schedule.nextChange(now)?.let { Say.coming(it, now) }
            val held = house.held.count { !it.seen }
            return RemoteViews(context.packageName, R.layout.widget_mode).apply {
                setTextViewText(R.id.widget_title, if (!settings.ready) "아빠모드" else if (on) "아빠모드 켜짐" else "아빠모드 꺼짐")
                setTextViewText(
                    R.id.widget_note,
                    when {
                        !settings.ready -> "눌러서 회사 시간을 정해 주세요"
                        on -> listOfNotNull(until?.let { "${it}까지" }, "맡은 알림 ${held}건").joinToString(" · ")
                        else -> until?.let { "${it}에 켜져요" }.orEmpty()
                    },
                )
                setInt(R.id.widget_root, "setBackgroundResource", if (on && settings.ready) R.drawable.widget_on else R.drawable.widget_off)
                val text = context.getColor(if (on && settings.ready) R.color.widget_on_text else R.color.widget_off_text)
                setTextColor(R.id.widget_title, text)
                setTextColor(R.id.widget_note, text)
                setTextViewText(R.id.widget_button, if (on) "끄기" else "켜기")
                setViewVisibility(R.id.widget_button, if (settings.ready) android.view.View.VISIBLE else android.view.View.GONE)
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(context, 9, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                )
                setOnClickPendingIntent(R.id.widget_button, ActionReceiver.intent(context, ActionReceiver.TOGGLE))
            }
        }
    }
}
