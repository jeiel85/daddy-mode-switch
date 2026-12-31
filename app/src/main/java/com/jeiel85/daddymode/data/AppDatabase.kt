package com.jeiel85.daddymode.data

import android.content.Context
import android.database.Cursor
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jeiel85.daddymode.domain.OldBreath
import com.jeiel85.daddymode.domain.OldDay
import com.jeiel85.daddymode.domain.OldMode
import com.jeiel85.daddymode.domain.OldMood

@Database(entities = [Held::class, Look::class, Rest::class, Errand::class, OldRecord::class], version = 2, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): ModeDao

    companion object {
        const val NAME = "dad_mode_database"

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: open(context.applicationContext, NAME).also { instance = it }
        }

        // 업그레이드 경로가 빠지면 기록을 비우는 대신 여는 데 실패해야 한다. 그래서 fallbackToDestructiveMigration을 쓰지 않는다.
        fun open(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(FROM_1_TO_2).build()

        /** 1.0에서 적은 것을 하루 한 편의 글로 옮긴다. 어떻게 바꾸는지는 [OldMode]에 있다. */
        val FROM_1_TO_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val records = OldMode.convert(
                    db.read("SELECT date, stressScore, bodyState, mindState, memo FROM mood_checks ORDER BY id") { OldMood(it.getString(0), it.getInt(1), it.getString(2), it.getString(3), it.getString(4)) },
                    db.read("SELECT date, durationSeconds, isCompleted FROM breath_sessions ORDER BY id") { OldBreath(it.getString(0), it.getInt(1), it.getInt(2) != 0) },
                    db.read("SELECT d.date, d.selectedPhrase, a.title, d.isActionDone FROM daily_dad_modes d LEFT JOIN dad_actions a ON a.id = d.selectedActionId ORDER BY d.id") {
                        OldDay(it.getString(0), it.getString(1), if (it.isNull(2)) null else it.getString(2), it.getInt(3) != 0)
                    },
                )
                listOf("mood_checks", "breath_sessions", "daily_dad_modes", "dad_actions").forEach { db.execSQL("DROP TABLE $it") }
                TABLES.forEach(db::execSQL)
                records.forEach { db.execSQL("INSERT INTO old_records (date, text) VALUES (?,?)", arrayOf<Any?>(it.date, it.text)) }
            }
        }

        private val TABLES = listOf(
            "CREATE TABLE IF NOT EXISTS `held` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `app` TEXT NOT NULL, `title` TEXT NOT NULL, `text` TEXT NOT NULL, `at` INTEGER NOT NULL, `reason` TEXT NOT NULL, `seen` INTEGER NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_held_at` ON `held` (`at`)",
            "CREATE TABLE IF NOT EXISTS `looks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `start` INTEGER NOT NULL, `end` INTEGER NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_looks_start` ON `looks` (`start`)",
            "CREATE TABLE IF NOT EXISTS `rests` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `start` INTEGER NOT NULL, `end` INTEGER NOT NULL, `looks` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `errands` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, `days` INTEGER NOT NULL, `doneOn` TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `old_records` (`date` TEXT NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`date`))",
        )

        private fun <T> SupportSQLiteDatabase.read(sql: String, row: (Cursor) -> T): List<T> =
            query(sql).use { c -> buildList { while (c.moveToNext()) add(row(c)) } }
    }
}
