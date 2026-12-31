package com.jeiel85.daddymode.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.0이 만든 표 그대로에서 시작해, 적어 둔 하루가 빠지지 않는지 본다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun version1(fill: SQLiteDatabase.() -> Unit): House {
        val file = context.getDatabasePath("old.db").also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE mood_checks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, date TEXT NOT NULL, stressScore INTEGER NOT NULL, bodyState TEXT NOT NULL, mindState TEXT NOT NULL, memo TEXT NOT NULL)")
            db.execSQL("CREATE TABLE breath_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, date TEXT NOT NULL, durationSeconds INTEGER NOT NULL, pattern TEXT NOT NULL, isCompleted INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE dad_actions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, isDefault INTEGER NOT NULL, isActive INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE daily_dad_modes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, date TEXT NOT NULL, selectedPhrase TEXT NOT NULL, selectedActionId INTEGER, isActionDone INTEGER NOT NULL)")
            db.fill()
            db.version = 1
        }
        val room = AppDatabase.open(context, "old.db")
        return try { runBlocking { ModeRepository(room).snapshot() } } finally { room.close() }
    }

    @Test
    fun keepsEachDayAsText() {
        val house = version1 {
            execSQL("INSERT INTO dad_actions VALUES (1,'책 읽어 주기',1,1)")
            execSQL("INSERT INTO mood_checks VALUES (1,'2026-06-20',9,'나쁨','나쁨','')")
            execSQL("INSERT INTO mood_checks VALUES (2,'2026-06-20',4,'보통','좋음','야근 없음')")
            execSQL("INSERT INTO breath_sessions VALUES (1,'2026-06-20',90,'4-4',1)")
            execSQL("INSERT INTO breath_sessions VALUES (2,'2026-06-20',10,'4-4',0)")
            execSQL("INSERT INTO daily_dad_modes VALUES (1,'2026-06-20','오늘 어땠어?',1,1)")
            execSQL("INSERT INTO daily_dad_modes VALUES (2,'2026-06-21','',NULL,0)")
            execSQL("INSERT INTO breath_sessions VALUES (3,'2026-06-22',30,'4-4',0)")
        }
        assertEquals(
            listOf(
                OldRecord("2026-06-22", "호흡 0분 30초 (중간에 멈춤)"),
                OldRecord("2026-06-20", "스트레스 4점 · 몸 보통 · 마음 좋음\n야근 없음\n호흡 1분 30초\n건넬 말: 오늘 어땠어?\n할 일: 책 읽어 주기 (함)"),
            ),
            house.old,
        )
        assertEquals(House(old = house.old), house)
    }

    @Test
    fun anEmptyOldBookOpens() = assertEquals(House(), version1 { })
}
