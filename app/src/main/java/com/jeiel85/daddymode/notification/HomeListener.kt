package com.jeiel85.daddymode.notification

import android.app.KeyguardManager
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import com.jeiel85.daddymode.ModeApp
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Notice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections

/**
 * 아빠모드가 켜져 있는 동안 회사 알림을 치워 적어 둔다. 앱에 인터넷 권한이 없어 읽은 것이 밖으로 나갈 길이 없다.
 * 시스템이 붙들고 있는 서비스라, 가족 시간에 휴대폰을 켜고 끄는 것도 여기서 센다.
 */
class HomeListener : NotificationListenerService() {
    private val app get() = applicationContext as ModeApp
    private var connected = false
    private var muted = false
    private var lookSince = 0L
    /** 떠 있는 알림. 고쳐 띄운 것인지 새로 온 것인지 가린다. */
    private val showing = Collections.synchronizedSet(mutableSetOf<String>())
    /** 방금 맡은 묶음. 뒤따라온 묶음 머리글을 따로 적지 않는다. */
    private val heldGroups = Collections.synchronizedMap(mutableMapOf<String, Long>())

    private val lastHeld = Collections.synchronizedMap(object : LinkedHashMap<String, List<Any>>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Any>>) = size > 200
    })

    private val handler = Handler(Looper.getMainLooper())

    /** 잠금을 푼 신호(USER_PRESENT)를 몇십 초씩 늦게 주거나 안 주는 기기가 있어, 화면이 켜져 있는 동안 직접 본다. */
    private val watchUnlock = object : Runnable {
        override fun run() {
            handler.removeCallbacks(this)
            if (!getSystemService(PowerManager::class.java).isInteractive) return
            if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) handler.postDelayed(this, UNLOCK_CHECK) else beginLook()
        }
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            app.catchUp()
            when (intent.action) {
                Intent.ACTION_USER_PRESENT -> watchUnlock.run()
                Intent.ACTION_SCREEN_ON -> watchUnlock.run()
                Intent.ACTION_SCREEN_OFF -> { handler.removeCallbacks(watchUnlock); endLook() }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply { addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF) }
        ContextCompat.registerReceiver(this, screen, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        unregisterReceiver(screen)
        handler.removeCallbacks(watchUnlock)
        if (current === this) current = null
        super.onDestroy()
    }

    override fun onListenerConnected() {
        connected = true
        current = this
        app.settings.update { if (it.since.isEmpty()) it.copy(since = Days.today()) else it }
        app.scope.launch { runCatching { app.sync() }.onFailure { Log.e(TAG, "지금 시각에 맞추지 못함", it) } }
        val now = runCatching { activeNotifications }.onFailure { Log.w(TAG, "떠 있는 알림을 읽지 못함", it) }.getOrNull().orEmpty()
        // 켜기 전부터 떠 있던 알림은 사용자가 이미 본 것이라 건드리지 않는다.
        showing += now.map { it.key }
        if (getSystemService(PowerManager::class.java).isInteractive && !getSystemService(KeyguardManager::class.java).isKeyguardLocked) lookSince = System.currentTimeMillis()
    }

    override fun onListenerDisconnected() {
        connected = false
        muted = false
    }

    private fun beginLook() {
        if (lookSince > 0) return
        lookSince = System.currentTimeMillis()
        app.lookBegan(lookSince)
    }

    private fun endLook() {
        val start = lookSince.takeIf { it > 0 } ?: return
        lookSince = 0
        val end = System.currentTimeMillis()
        app.scope.launch { app.lookEnded(start, end) }
    }

    /** 맡을 알림이 소리를 내기 전에 막으려면 알림 소리를 통째로 꺼 두는 수밖에 없다. 통과한 알림은 [Ring]이 대신 울린다. */
    private fun mute() {
        if (!connected) return
        val want = app.holding()
        if (want == muted) return
        runCatching { requestListenerHints(if (want) HINT_HOST_DISABLE_NOTIFICATION_EFFECTS else 0) }.onSuccess { muted = want }.onFailure { Log.w(TAG, "알림 소리를 맡지 못함", it) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankings: RankingMap) {
        // 이 알림이 온 순간에 막혀 있었는지. 방금 막기 시작했다면 시스템이 이미 울렸다.
        val wasMuted = muted
        mute()
        app.catchUp()
        val updated = !showing.add(sbn.key)
        val notice = if (sbn.packageName == packageName) null else NoticeReader.read(sbn)
        app.scope.launch {
            val held = notice != null && runCatching { hold(sbn, notice) }.onFailure { Log.e(TAG, "알림을 맡지 못함", it) }.getOrDefault(false)
            if (!held && wasMuted) {
                val ranking = Ranking()
                if (rankings.getRanking(sbn.key, ranking)) runCatching { Ring.play(app, sbn.notification, sbn.groupKey, ranking, updated) }.onFailure { Log.w(TAG, "통과한 알림을 울리지 못함", it) }
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) { showing -= sbn.key }

    private suspend fun hold(sbn: StatusBarNotification, notice: Notice): Boolean {
        val group = sbn.groupKey
        val summary = sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        if (summary) {
            // 묶음 머리글은 알맹이보다 먼저 오기도 한다. 알맹이가 따로 있으면 적지 않는다.
            delay(SETTLE)
            val now = System.currentTimeMillis()
            if ((heldGroups[group] ?: 0) > now - RECENT) { if (children(group) == 0) cancelNotification(sbn.key); return true }
            if (children(group) > 0) return false
        }
        // 맡은 알림을 앱이 똑같이 다시 띄우면 치우기만 한다.
        val same = listOf(sbn.key, sbn.notification.`when`, notice.title, notice.text)
        if (same == lastHeld[sbn.key]) { cancelNotification(sbn.key); return true }
        if (!app.receive(notice, sbn.postTime)) return false
        lastHeld[sbn.key] = same
        sbn.notification.contentIntent?.let { opens[sbn.packageName] = it }
        heldGroups[group] = System.currentTimeMillis()
        cancelNotification(sbn.key)
        if (!summary && children(group, except = sbn.key) == 0) activeOf(group).filter { it.key != sbn.key }.forEach { cancelNotification(it.key) }
        return true
    }

    private fun activeOf(group: String) = runCatching { activeNotifications }.getOrNull().orEmpty().filter { it.groupKey == group }

    private fun children(group: String, except: String = "") = activeOf(group).count { it.key != except && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }

    companion object {
        private const val TAG = "HomeListener"
        private const val SETTLE = 1_500L
        private const val UNLOCK_CHECK = 1_000L
        private const val RECENT = 10_000L

        @Volatile
        private var current: HomeListener? = null

        /** 앱마다 마지막으로 맡은 알림이 열던 화면. 앱이 다시 시작되면 사라지고, 그때는 앱의 첫 화면을 연다. */
        val opens: MutableMap<String, PendingIntent> = Collections.synchronizedMap(mutableMapOf())

        /** 켜지거나 꺼진 것을 소리에도 맞춘다. */
        fun refresh() { current?.mute() }

        fun allowed(context: Context): Boolean = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

        fun component(context: Context) = ComponentName(context, HomeListener::class.java)
    }
}

/** 알림에서 가려 볼 만큼만 꺼낸다. */
object NoticeReader {
    private val URGENT = setOf(Notification.CATEGORY_CALL, Notification.CATEGORY_ALARM, Notification.CATEGORY_NAVIGATION, Notification.CATEGORY_TRANSPORT, Notification.CATEGORY_SYSTEM)

    fun read(sbn: StatusBarNotification): Notice = read(
        sbn.packageName, sbn.notification.extras, sbn.isClearable,
        sbn.notification.category in URGENT || sbn.packageName == "android" || sbn.packageName == "com.android.systemui",
    )

    fun read(app: String, extras: Bundle, clearable: Boolean, urgent: Boolean): Notice {
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        // 대화 알림은 주고받은 글을 모두 담는다. 방금 온 마지막 글만 적는다.
        val last = BundleCompat.getParcelableArray(extras, Notification.EXTRA_MESSAGES, Bundle::class.java)?.lastOrNull() as? Bundle
        val text = last?.getCharSequence("text") ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT)
        val room = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
        return Notice(app, title, text?.toString().orEmpty().trim().take(MAX), room?.toString().orEmpty().trim(), clearable, urgent)
    }

    private const val MAX = 1_000
}
