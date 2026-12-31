package com.jeiel85.daddymode.widget

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.jeiel85.daddymode.ModeApp
import com.jeiel85.daddymode.R
import com.jeiel85.daddymode.domain.Say
import kotlinx.coroutines.launch

/** 빠른 설정의 켜고 끄는 타일. */
class ModeTile : TileService() {
    override fun onStartListening() = show()

    override fun onClick() {
        val app = applicationContext as ModeApp
        if (!app.settings.settings.value.ready) return
        app.scope.launch {
            runCatching { app.toggle() }.onFailure { Log.e("ModeTile", "바꾸지 못함", it) }
            mainExecutorCompat { show() }
        }
    }

    private fun mainExecutorCompat(block: () -> Unit) { android.os.Handler(mainLooper).post(block) }

    private fun show() {
        val tile = qsTile ?: return
        val settings = (applicationContext as ModeApp).settings.settings.value
        val now = System.currentTimeMillis()
        val on = settings.ready && settings.schedule.isOn(now)
        tile.state = if (!settings.ready) Tile.STATE_UNAVAILABLE else if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification)
        tile.label = getString(R.string.app_name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = when {
            !settings.ready -> "앱에서 먼저 정해 주세요"
            else -> settings.schedule.nextChange(now)?.let { Say.coming(it, now) + if (on) "까지" else "부터" } ?: "켜짐"
        }
        tile.updateTile()
    }

    companion object {
        fun refresh(context: Context) { runCatching { requestListeningState(context, ComponentName(context, ModeTile::class.java)) } }
    }
}
