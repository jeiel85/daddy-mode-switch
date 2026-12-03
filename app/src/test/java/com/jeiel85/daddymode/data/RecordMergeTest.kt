package com.jeiel85.daddymode.data

import com.jeiel85.daddymode.data.model.BreathSession
import com.jeiel85.daddymode.data.model.MoodCheck
import com.jeiel85.daddymode.data.model.RecordMerge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordMergeTest {

    private fun mood(id: Int, date: String, stress: Int) =
        MoodCheck(id = id, date = date, stressScore = stress, bodyState = "괜찮음", mindState = "평온", memo = "")

    private fun breath(id: Int, date: String, completed: Boolean, duration: Int = 180) =
        BreathSession(id = id, date = date, durationSeconds = duration, pattern = "4-2-6", isCompleted = completed)

    @Test
    fun moodCheckWithoutExistingIsInsertedAsIs() {
        val incoming = mood(0, "2026-12-03", 4)
        assertSame(incoming, RecordMerge.mergeMoodCheck(null, incoming))
    }

    @Test
    fun moodCheckSameDayReusesExistingRowWithLatestValues() {
        val merged = RecordMerge.mergeMoodCheck(mood(7, "2026-12-03", 2), mood(0, "2026-12-03", 5))
        assertEquals(7, merged.id)
        assertEquals(5, merged.stressScore)
    }

    @Test
    fun abortedBreathDoesNotOverwriteCompletedOneOfSameDay() {
        val completed = breath(3, "2026-12-03", completed = true)
        val merged = RecordMerge.mergeBreathSession(completed, breath(0, "2026-12-03", completed = false, duration = 60))
        assertSame(completed, merged)
    }

    @Test
    fun completedBreathUpgradesEarlierAbortedRow() {
        val merged = RecordMerge.mergeBreathSession(
            breath(3, "2026-12-03", completed = false),
            breath(0, "2026-12-03", completed = true, duration = 300)
        )
        assertEquals(3, merged.id)
        assertTrue(merged.isCompleted)
        assertEquals(300, merged.durationSeconds)
    }

    @Test
    fun pickMoodCheckReturnsLatestRowOfThatDate() {
        val rows = listOf(mood(1, "2026-12-03", 2), mood(5, "2026-12-03", 4), mood(9, "2026-12-02", 1))
        assertEquals(5, RecordMerge.pickMoodCheck(rows, "2026-12-03")?.id)
        assertNull(RecordMerge.pickMoodCheck(rows, "2026-12-01"))
    }

    @Test
    fun pickBreathSessionPrefersCompletedOverNewerAborted() {
        val rows = listOf(
            breath(1, "2026-12-03", completed = true),
            breath(4, "2026-12-03", completed = false),
            breath(6, "2026-12-02", completed = false)
        )
        assertEquals(1, RecordMerge.pickBreathSession(rows, "2026-12-03")?.id)
        assertEquals(6, RecordMerge.pickBreathSession(rows, "2026-12-02")?.id)
        assertNull(RecordMerge.pickBreathSession(rows, "2026-12-01"))
    }
}
