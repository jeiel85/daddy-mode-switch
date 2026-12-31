package com.jeiel85.daddymode.data

import androidx.room.withTransaction
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Errands
import com.jeiel85.daddymode.domain.Evenings
import com.jeiel85.daddymode.domain.FamilyTime
import com.jeiel85.daddymode.domain.Judge
import com.jeiel85.daddymode.domain.Notice
import com.jeiel85.daddymode.domain.Rules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ModeRepository(private val db: AppDatabase) {
    private val dao = db.dao()

    val house: Flow<House> = db.invalidationTracker.createFlow("held", "looks", "rests", "errands", "old_records").map { snapshot() }

    suspend fun snapshot(): House = db.withTransaction { House(dao.held(), dao.looks(), dao.rests(), dao.errands(), dao.old()) }

    /**
     * 맡을 알림이면 적어 두고 돌려준다. 통과시킬 알림이면 null이고 아무것도 남기지 않는다.
     * [again]은 이미 적어 둔 알림이 똑같이 다시 뜬 것이다. 맡을지는 지금 규칙으로 다시 정하되 두 번 적지 않는다.
     */
    suspend fun take(notice: Notice, at: Long, rules: Rules, on: Boolean, resting: Boolean, again: Boolean = false): Held? = db.withTransaction {
        val before = dao.heldSince(notice.app, notice.title, at - Judge.REPEAT_WITHIN) - if (again) 1 else 0
        val reason = Judge.judge(notice, rules, on, resting, before) ?: return@withTransaction null
        val room = notice.room.takeIf { it.isNotBlank() && it != notice.title }
        val held = Held(app = notice.app, title = notice.title, text = listOfNotNull(room?.let { "[$it]" }, notice.text).joinToString(" "), at = at, reason = reason)
        if (again) held else held.copy(id = dao.insert(held))
    }

    suspend fun see(id: Long) = dao.see(id)
    suspend fun seeAll() = dao.seeAll()
    suspend fun deleteHeld(id: Long) = dao.deleteHeld(id)
    suspend fun put(held: Held) { dao.insert(held) }
    suspend fun clearHeld() = dao.clearHeld()

    suspend fun addLook(start: Long, end: Long, family: FamilyTime) {
        val look = Look(start = start, end = end)
        if (end - start >= SHORTEST_LOOK && Evenings.overlaps(look, family)) dao.insert(look)
    }

    suspend fun addRest(start: Long, end: Long, looks: Int) = dao.insert(Rest(start = start, end = end, looks = looks))

    suspend fun save(errand: Errand) { if (errand.id == 0L) dao.insert(errand) else dao.update(errand) }
    suspend fun put(errand: Errand) { dao.insert(errand) }
    suspend fun deleteErrand(id: Long) = dao.deleteErrand(id)
    suspend fun finish(errands: List<Errand>, date: String) = db.withTransaction { errands.forEach { dao.update(it.copy(doneOn = date)) } }

    /** 오래된 것을 지운다. */
    suspend fun forget(now: Long) = db.withTransaction {
        dao.forgetHeld(now - KEEP_HELD_DAYS * DAY)
        dao.forgetLooks(now - KEEP_LOOKS_DAYS * DAY)
        Errands.finished(dao.errands(), Days.ofMillis(now)).forEach { dao.deleteErrand(it.id) }
    }

    suspend fun clearAll() = db.withTransaction { dao.clearHeld(); dao.clearLooks(); dao.clearRests(); dao.clearErrands(); dao.clearOld() }

    companion object {
        const val KEEP_HELD_DAYS = 7
        private const val KEEP_LOOKS_DAYS = 120
        private const val DAY = 86_400_000L
        /** 시계만 보고 끈 것은 세지 않는다. */
        const val SHORTEST_LOOK = 5_000L
    }
}
