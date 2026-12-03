package com.jeiel85.daddymode.data.model

/**
 * 하루 한 건 기록 규칙.
 *
 * 기분 점검·호흡 기록은 날짜당 한 행이어야 한다. 예전에는 저장할 때마다 새 행이 생겨서
 * 같은 날짜에 여러 행이 쌓였고, 홈·기록첩이 그중 아무 행이나 골라 보여 줬다.
 */
object RecordMerge {

    /** 같은 날 다시 점검하면 최신 값으로 기존 행을 덮어쓴다(행 id 재사용). */
    fun mergeMoodCheck(existing: MoodCheck?, incoming: MoodCheck): MoodCheck =
        if (existing == null) incoming else incoming.copy(id = existing.id)

    /**
     * 같은 날 호흡을 다시 하면 기존 행을 갱신한다. 단, 이미 끝까지 마친 기록을
     * 나중에 중단한 시도가 '미완료'로 덮어쓰지 않는다.
     */
    fun mergeBreathSession(existing: BreathSession?, incoming: BreathSession): BreathSession =
        when {
            existing == null -> incoming
            existing.isCompleted && !incoming.isCompleted -> existing
            else -> incoming.copy(id = existing.id)
        }

    /** 한 날짜의 기분 점검 중 대표 행: 가장 나중에 저장된 것(id가 가장 큰 것). */
    fun pickMoodCheck(candidates: List<MoodCheck>, date: String): MoodCheck? =
        candidates.filter { it.date == date }.maxByOrNull { it.id }

    /** 한 날짜의 호흡 기록 중 대표 행: 완료한 기록을 우선하고, 그 안에서 가장 나중 것. */
    fun pickBreathSession(candidates: List<BreathSession>, date: String): BreathSession? {
        val sameDay = candidates.filter { it.date == date }
        return sameDay.filter { it.isCompleted }.maxByOrNull { it.id }
            ?: sameDay.maxByOrNull { it.id }
    }
}
