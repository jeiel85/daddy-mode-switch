package com.jeiel85.daddymode.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ModeDao {
    @Query("SELECT * FROM held ORDER BY at DESC, id DESC") suspend fun held(): List<Held>
    @Query("SELECT COUNT(*) FROM held WHERE app = :app AND title = :title AND at >= :since") suspend fun heldSince(app: String, title: String, since: Long): Int
    @Query("SELECT * FROM looks ORDER BY start") suspend fun looks(): List<Look>
    @Query("SELECT * FROM rests ORDER BY start") suspend fun rests(): List<Rest>
    @Query("SELECT * FROM errands ORDER BY id") suspend fun errands(): List<Errand>
    @Query("SELECT * FROM old_records ORDER BY date DESC") suspend fun old(): List<OldRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(held: Held): Long
    @Insert suspend fun insert(look: Look)
    @Insert suspend fun insert(rest: Rest)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(errand: Errand): Long
    @Update suspend fun update(errand: Errand)

    @Query("UPDATE held SET seen = 1 WHERE id = :id") suspend fun see(id: Long)
    @Query("UPDATE held SET seen = 1") suspend fun seeAll()
    @Query("DELETE FROM held WHERE id = :id") suspend fun deleteHeld(id: Long)
    @Query("DELETE FROM held WHERE at < :before") suspend fun forgetHeld(before: Long)
    @Query("DELETE FROM looks WHERE `end` < :before") suspend fun forgetLooks(before: Long)
    @Query("DELETE FROM errands WHERE id = :id") suspend fun deleteErrand(id: Long)

    @Query("DELETE FROM held") suspend fun clearHeld()
    @Query("DELETE FROM looks") suspend fun clearLooks()
    @Query("DELETE FROM rests") suspend fun clearRests()
    @Query("DELETE FROM errands") suspend fun clearErrands()
    @Query("DELETE FROM old_records") suspend fun clearOld()
}
