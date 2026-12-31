package com.jeiel85.daddymode

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import com.jeiel85.daddymode.domain.WorkApps
import java.util.concurrent.ConcurrentHashMap

data class InstalledApp(val id: String, val name: String, val work: Boolean)

/** 휴대폰에 깔린 앱의 이름과 아이콘. */
object AppNames {
    private val names = ConcurrentHashMap<String, String>()

    fun of(context: Context, id: String): String = names[id]
        ?: runCatching { context.packageManager.run { getApplicationLabel(getApplicationInfo(id, 0)).toString() } }.getOrNull()?.also { names[id] = it }
        ?: id

    fun icon(context: Context, id: String): Drawable? = runCatching { context.packageManager.getApplicationIcon(id) }.getOrNull()

    /** 첫 화면에서 열 수 있는 앱. 회사에서 쓸 법한 것이 위로 온다. */
    fun installed(context: Context): List<InstalledApp> =
        context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }.distinct().filter { it != context.packageName }
            .map { id -> of(context, id).let { InstalledApp(id, it, WorkApps.looksLikeWork(id, it)) } }
            .sortedWith(compareByDescending<InstalledApp> { it.work }.thenBy { it.name.lowercase() })
}
