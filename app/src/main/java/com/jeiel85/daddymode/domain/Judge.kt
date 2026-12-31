package com.jeiel85.daddymode.domain

import com.jeiel85.daddymode.data.Reason

/** 다른 앱이 띄운 알림에서 가려 볼 만큼만 꺼낸 것. [room]은 단체방 이름처럼 제목과 따로 온 이름이다. */
data class Notice(
    val app: String, val title: String, val text: String, val room: String = "",
    /** 밀어서 지울 수 있는 알림. 음악이나 길 안내처럼 떠 있어야 하는 것은 아니다. */
    val clearable: Boolean = true,
    /** 전화, 알람, 일정처럼 놓치면 안 되는 종류. */
    val urgentKind: Boolean = false,
)

/** 무엇을 맡고 무엇을 통과시킬지. */
data class Rules(
    val workApps: Set<String> = emptySet(),
    /** 이 말이 제목이나 방 이름에 든 알림은 어느 앱이든 회사 알림으로 본다. */
    val holdWords: List<String> = emptyList(),
    /** 이 말이 든 알림은 늘 통과한다. */
    val passWords: List<String> = emptyList(),
    /** 같은 사람이 5분 안에 세 번째 보내면 통과한다. */
    val passRepeats: Boolean = true,
)

object Judge {
    const val REPEAT_WITHIN = 5 * 60_000L
    const val REPEAT_COUNT = 3

    /**
     * 맡을 까닭. 통과시킬 알림이면 null.
     * [resting]은 휴대폰을 내려놓은 동안인지, [before]는 같은 앱에서 같은 제목으로 조금 전에 맡은 알림 수.
     */
    fun judge(notice: Notice, rules: Rules, on: Boolean, resting: Boolean, before: Int = 0): Reason? {
        if (!notice.clearable || notice.urgentKind || (!on && !resting)) return null
        if (matches(rules.passWords, notice.title, notice.room, notice.text)) return null
        val repeated = rules.passRepeats && before >= REPEAT_COUNT - 1
        return when {
            repeated -> null
            resting -> Reason.REST
            notice.app in rules.workApps -> Reason.WORK
            matches(rules.holdWords, notice.title, notice.room) -> Reason.WORD
            else -> null
        }
    }

    private fun squeeze(text: String) = text.filterNot { it.isWhitespace() }.lowercase()

    private fun matches(words: List<String>, vararg texts: String): Boolean {
        val all = texts.map(::squeeze)
        return words.map(::squeeze).any { word -> word.isNotEmpty() && all.any { word in it } }
    }
}

/** 회사에서 흔히 쓰는 앱. 고르는 화면에서 위에 모아 보인다. */
object WorkApps {
    private val IDS = listOf("slack", "microsoft.teams", "office.outlook", "worksmobile", "jandi", "kakaowork", "jira", "asana", "notion", "zoom", "webex", "trello", "dooray", "groupware", "confluence", "mattermost")
    private val NAMES = listOf("웍스", "works", "잔디", "카카오워크", "두레이", "그룹웨어", "플로우", "하이웍스", "outlook", "teams", "slack", "메일플러그")

    fun looksLikeWork(id: String, name: String): Boolean = id.lowercase().let { i -> IDS.any { it in i } } || name.lowercase().let { n -> NAMES.any { it in n } }
}
