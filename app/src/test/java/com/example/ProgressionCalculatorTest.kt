package com.example

import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.SessionResult
import com.example.data.model.UserProfile
import com.example.engine.ProgressionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ProgressionCalculatorTest {

    private fun result(
        pillar: CognitivePillar = CognitivePillar.LOGIC,
        accuracy: Int = 80,
        level: Int = 1,
        score: Int = 500
    ) = SessionResult(
        gameId = "g1", pillar = pillar, level = level, score = score,
        accuracyPercent = accuracy, avgReactionMs = 600, durationSec = 60, zenModeUsed = false
    )

    @Test
    fun daysBetween_handlesMonthAndYearBoundaries() {
        assertEquals(1, ProgressionCalculator.daysBetween("2026-01-31", "2026-02-01"))
        assertEquals(1, ProgressionCalculator.daysBetween("2025-12-31", "2026-01-01"))
        assertEquals(0, ProgressionCalculator.daysBetween("2026-03-10", "2026-03-10"))
        assertEquals(99, ProgressionCalculator.daysBetween("garbage", "2026-03-10"))
    }

    @Test
    fun daysBetween_isStableAcrossDaylightSavingChanges() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
            // 2026-03-29 has 23 hours, 2026-10-25 has 25 hours in Italy.
            assertEquals(1, ProgressionCalculator.daysBetween("2026-03-28", "2026-03-29"))
            assertEquals(1, ProgressionCalculator.daysBetween("2026-03-29", "2026-03-30"))
            assertEquals(1, ProgressionCalculator.daysBetween("2026-10-25", "2026-10-26"))
            assertEquals(2, ProgressionCalculator.daysBetween("2026-10-24", "2026-10-26"))
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun streak_firstSessionStartsAtOne() {
        val out = ProgressionCalculator.streakAfterSession(UserProfile(), "2026-06-01")
        assertEquals(1, out.currentStreak)
        assertEquals(1, out.bestStreak)
    }

    @Test
    fun streak_consecutiveDayIncrements_sameDayUnchanged() {
        val p = UserProfile(currentStreak = 4, bestStreak = 4, lastWorkoutDate = "2026-06-01")
        assertEquals(5, ProgressionCalculator.streakAfterSession(p, "2026-06-02").currentStreak)
        assertEquals(4, ProgressionCalculator.streakAfterSession(p, "2026-06-01").currentStreak)
    }

    @Test
    fun streak_oneMissedDayConsumesFreeze() {
        val p = UserProfile(currentStreak = 4, bestStreak = 4, streakFreezesAvailable = 1, lastWorkoutDate = "2026-06-01")
        val out = ProgressionCalculator.streakAfterSession(p, "2026-06-03")
        assertEquals(5, out.currentStreak)
        assertEquals(0, out.freezesAvailable)
        assertEquals("2026-06-03", out.lastFreezeUsedDate)
    }

    @Test
    fun streak_oneMissedDayWithoutFreezeResets() {
        val p = UserProfile(currentStreak = 4, bestStreak = 9, streakFreezesAvailable = 0, lastWorkoutDate = "2026-06-01")
        val out = ProgressionCalculator.streakAfterSession(p, "2026-06-03")
        assertEquals(1, out.currentStreak)
        assertEquals(9, out.bestStreak)
    }

    @Test
    fun streak_longGapResetsEvenWithFreezes() {
        // Regression: offline mode used to keep incrementing the streak after multi-day gaps.
        val p = UserProfile(currentStreak = 7, streakFreezesAvailable = 3, lastWorkoutDate = "2026-06-01")
        val out = ProgressionCalculator.streakAfterSession(p, "2026-06-10")
        assertEquals(1, out.currentStreak)
        assertEquals(3, out.freezesAvailable)
    }

    @Test
    fun appOpen_freezeAlreadyUsedTodayIsNotConsumedTwice() {
        val p = UserProfile(currentStreak = 4, streakFreezesAvailable = 2, lastWorkoutDate = "2026-06-01", lastFreezeRefillMonth = "2026-06")
        val opened = ProgressionCalculator.streakOnAppOpen(p, "2026-06-03", "2026-06")
        assertEquals(1, opened.streakFreezesAvailable)
        assertEquals(4, opened.currentStreak)
        val reopened = ProgressionCalculator.streakOnAppOpen(opened, "2026-06-03", "2026-06")
        assertEquals(1, reopened.streakFreezesAvailable)
        // ...and the session later that day keeps the protected streak without a second freeze.
        val session = ProgressionCalculator.streakAfterSession(reopened, "2026-06-03")
        assertEquals(5, session.currentStreak)
        assertEquals(1, session.freezesAvailable)
    }

    @Test
    fun appOpen_refillsFreezeOnNewMonth_andResetsAfterLongGap() {
        val p = UserProfile(currentStreak = 6, streakFreezesAvailable = 0, lastWorkoutDate = "2026-05-20", lastFreezeRefillMonth = "2026-05")
        val opened = ProgressionCalculator.streakOnAppOpen(p, "2026-06-05", "2026-06")
        assertEquals(1, opened.streakFreezesAvailable)
        assertEquals("2026-06", opened.lastFreezeRefillMonth)
        assertEquals(0, opened.currentStreak)
    }

    @Test
    fun unlock_requiresThresholdAndCurrentFrontier() {
        val p = UserProfile(unlockedLevels = mapOf("g1" to 3L))
        assertTrue(ProgressionCalculator.shouldUnlockNextLevel(p, result(accuracy = 70, level = 3)))
        assertFalse(ProgressionCalculator.shouldUnlockNextLevel(p, result(accuracy = 69, level = 3)))
        assertFalse(ProgressionCalculator.shouldUnlockNextLevel(p, result(accuracy = 95, level = 2)))
        val maxed = UserProfile(unlockedLevels = mapOf("g1" to 100L))
        assertFalse(ProgressionCalculator.shouldUnlockNextLevel(maxed, result(accuracy = 100, level = 100)))
    }

    @Test
    fun apply_updatesOnlyPlayedPillarAndDailyAggregate() {
        val p = UserProfile(logicScore = 50, memoryScore = 50, unlockedLevels = mapOf("g1" to 1L))
        val out = ProgressionCalculator.apply(p, null, result(CognitivePillar.LOGIC, accuracy = 90), "2026-06-01")
        assertTrue(out.profile.logicScore > 50)
        assertEquals(50, out.profile.memoryScore)
        assertEquals(2, out.profile.unlockedLevelFor("g1"))
        assertTrue(out.unlockedNextLevel)
        assertEquals("2026-06-01", out.profile.lastWorkoutDate)
        assertEquals(1, out.daily.sessionsCount)
        assertEquals(1, out.daily.completedRingsCount)
    }

    @Test
    fun daily_ignoresStatFromAnotherDay_andAveragesAccuracy() {
        val yesterday = DailyStat(dateKey = "2026-05-31", sessionsCount = 3, memoryCompleted = true, avgAccuracy = 40)
        val fresh = ProgressionCalculator.apply(UserProfile(), yesterday, result(accuracy = 80), "2026-06-01")
        assertEquals(1, fresh.daily.sessionsCount)
        assertFalse(fresh.daily.memoryCompleted)

        val today = DailyStat(dateKey = "2026-06-01", sessionsCount = 1, memoryCompleted = true, avgAccuracy = 60)
        val agg = ProgressionCalculator.dailyAfterSession(today, result(accuracy = 80))
        assertEquals(2, agg.sessionsCount)
        assertEquals(70, agg.avgAccuracy)
        assertEquals(2, agg.completedRingsCount)
    }
}
