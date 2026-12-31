package com.jeiel85.daddymode.data

import android.content.Context
import androidx.core.content.edit
import com.jeiel85.daddymode.domain.FamilyTime
import com.jeiel85.daddymode.domain.Override
import com.jeiel85.daddymode.domain.Rules
import com.jeiel85.daddymode.domain.Schedule
import com.jeiel85.daddymode.domain.WorkHours
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** 휴대폰을 내려놓은 동안. [looks]는 그사이 켠 횟수. */
data class Resting(val start: Long, val until: Long, val looks: Int = 0)

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** 처음 정하는 화면을 마쳤다. */
    val ready: Boolean = false,
    val hours: WorkHours = WorkHours(),
    val override: Override? = null,
    val rules: Rules = Rules(),
    /** 맡은 알림이 울리지 않게 한다. */
    val quiet: Boolean = true,
    val family: FamilyTime = FamilyTime(),
    /** 가족 시간에 휴대폰을 이만큼만 보려 한다(분). 0이면 정하지 않았다. */
    val goal: Int = 0,
    /** 출근할 때 맡아 둔 알림이 몇 건인지 알린다. */
    val notifyBack: Boolean = true,
    /** 퇴근할 때 챙길 것을 알린다. */
    val notifyErrands: Boolean = true,
    val resting: Resting? = null,
    /** 마지막으로 맞춘 때 켜져 있었는지. 켜지고 꺼지는 순간을 알아내는 데 쓴다. */
    val wasOn: Boolean? = null,
    /** 휴대폰 본 시간을 세기 시작한 날. */
    val since: String = "",
) {
    val schedule: Schedule get() = Schedule(hours, override)
}

class SettingsStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val flow = MutableStateFlow(read())
    val settings: StateFlow<Settings> = flow

    @Synchronized
    fun update(change: (Settings) -> Settings): Settings {
        val next = change(flow.value)
        prefs.edit {
            putString("theme", next.theme.name)
            putBoolean("ready", next.ready)
            putString("workDays", next.hours.days.sorted().joinToString(","))
            putInt("workStart", next.hours.start)
            putInt("workEnd", next.hours.end)
            putBoolean("overrideOn", next.override?.on ?: false)
            putLong("overrideUntil", next.override?.until ?: 0)
            putStringSet("workApps", next.rules.workApps)
            putString("holdWords", JSONArray(next.rules.holdWords).toString())
            putString("passWords", JSONArray(next.rules.passWords).toString())
            putBoolean("passRepeats", next.rules.passRepeats)
            putBoolean("quiet", next.quiet)
            putInt("familyFrom", next.family.from)
            putInt("familyTo", next.family.to)
            putInt("goal", next.goal)
            putBoolean("notifyBack", next.notifyBack)
            putBoolean("notifyErrands", next.notifyErrands)
            putLong("restStart", next.resting?.start ?: 0)
            putLong("restUntil", next.resting?.until ?: 0)
            putInt("restLooks", next.resting?.looks ?: 0)
            if (next.wasOn == null) remove("wasOn") else putBoolean("wasOn", next.wasOn)
            putString("since", next.since)
        }
        flow.value = next
        return next
    }

    private fun words(key: String): List<String> = runCatching { JSONArray(prefs.getString(key, "[]")).let { a -> List(a.length()) { a.getString(it) } } }.getOrDefault(emptyList())

    private fun read(): Settings {
        val plain = Settings()
        return Settings(
            theme = ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.SYSTEM,
            ready = prefs.getBoolean("ready", false),
            hours = WorkHours(
                prefs.getString("workDays", null)?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet() ?: plain.hours.days,
                prefs.getInt("workStart", plain.hours.start), prefs.getInt("workEnd", plain.hours.end),
            ),
            override = prefs.getLong("overrideUntil", 0).takeIf { it > 0 }?.let { Override(prefs.getBoolean("overrideOn", false), it) },
            rules = Rules(prefs.getStringSet("workApps", null)?.toSet().orEmpty(), words("holdWords"), words("passWords"), prefs.getBoolean("passRepeats", true)),
            quiet = prefs.getBoolean("quiet", true),
            family = FamilyTime(prefs.getInt("familyFrom", plain.family.from), prefs.getInt("familyTo", plain.family.to)),
            goal = prefs.getInt("goal", 0),
            notifyBack = prefs.getBoolean("notifyBack", true),
            notifyErrands = prefs.getBoolean("notifyErrands", true),
            resting = prefs.getLong("restUntil", 0).takeIf { it > 0 }?.let { Resting(prefs.getLong("restStart", 0), it, prefs.getInt("restLooks", 0)) },
            wasOn = if (prefs.contains("wasOn")) prefs.getBoolean("wasOn", false) else null,
            since = prefs.getString("since", "").orEmpty(),
        )
    }

    companion object {
        @Volatile
        private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore = instance ?: synchronized(this) {
            instance ?: SettingsStore(context.applicationContext).also { instance = it }
        }
    }
}
