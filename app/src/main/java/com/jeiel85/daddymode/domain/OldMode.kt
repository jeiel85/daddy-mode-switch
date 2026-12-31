package com.jeiel85.daddymode.domain

import com.jeiel85.daddymode.data.OldRecord

data class OldMood(val date: String, val stress: Int, val body: String, val mind: String, val memo: String)
data class OldBreath(val date: String, val seconds: Int, val done: Boolean)
data class OldDay(val date: String, val phrase: String, val action: String?, val done: Boolean)

/** 1.0의 기분 점검과 호흡, 그날의 말과 행동을 하루 한 편의 글로 남긴다. 2.0에는 같은 기능이 없어 읽기만 한다. */
object OldMode {
    /** 목록은 모두 적힌 차례대로다. 1.0은 하루에 여러 번 적힐 수 있었고 마지막 것을 보여 주었다. */
    fun convert(moods: List<OldMood>, breaths: List<OldBreath>, days: List<OldDay>): List<OldRecord> {
        val dates = (moods.map { it.date } + breaths.map { it.date } + days.map { it.date }).distinct().sorted()
        return dates.map { date ->
            val mood = moods.lastOrNull { it.date == date }
            val breath = breaths.filter { it.date == date }.let { all -> all.lastOrNull { it.done } ?: all.lastOrNull() }
            val day = days.lastOrNull { it.date == date }
            OldRecord(
                date,
                listOfNotNull(
                    mood?.let { "스트레스 ${it.stress}점 · 몸 ${it.body} · 마음 ${it.mind}" },
                    mood?.memo?.trim()?.takeIf { it.isNotEmpty() },
                    breath?.let { "호흡 ${it.seconds / 60}분 ${it.seconds % 60}초" + if (it.done) "" else " (중간에 멈춤)" },
                    day?.phrase?.trim()?.takeIf { it.isNotEmpty() }?.let { "건넬 말: $it" },
                    day?.action?.trim()?.takeIf { it.isNotEmpty() }?.let { "할 일: $it" + if (day.done) " (함)" else "" },
                ).joinToString("\n"),
            )
        }.filter { it.text.isNotEmpty() }
    }
}
