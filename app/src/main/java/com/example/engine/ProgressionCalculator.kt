package com.example.engine

import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.SessionResult
import com.example.data.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale

/**
 * Single source of truth for post-session progression (streak + freeze, level unlock,
 * pillar rating, speed index, daily aggregates).
 *
 * Previously this logic was copied three times (cloud repository, cloud projection in the
 * ViewModel, offline mode) with diverging rules: offline mode incremented the streak even after a
 * multi-day gap. Everything is pure and deterministic so it is fully unit-testable.
 */
object ProgressionCalculator {

    const val UNLOCK_ACCURACY_THRESHOLD = 70
    const val MAX_LEVEL = 100
    const val MAX_FREEZES = 10

    data class DailyAggregate(
        val sessionsCount: Int,
        val totalScore: Int,
        val avgAccuracy: Int,
        val logicCompleted: Boolean,
        val memoryCompleted: Boolean,
        val reflexCompleted: Boolean,
        val empathyCompleted: Boolean
    ) {
        val completedRingsCount: Int
            get() = listOf(logicCompleted, memoryCompleted, reflexCompleted, empathyCompleted).count { it }
    }

    data class StreakOutcome(
        val currentStreak: Int,
        val bestStreak: Int,
        val freezesAvailable: Int,
        val lastFreezeUsedDate: String?
    )

    data class Outcome(
        val profile: UserProfile,
        val daily: DailyAggregate,
        val unlockedNextLevel: Boolean
    )

    fun dateKey(date: Date = Date()): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun monthKey(date: Date = Date()): String = SimpleDateFormat("yyyy-MM", Locale.US).format(date)

    /**
     * Whole calendar days between two `yyyy-MM-dd` keys. Uses calendar fields (not millisecond
     * division) so daylight-saving days of 23 or 25 hours are counted correctly.
     */
    fun daysBetween(startDateKey: String, endDateKey: String): Int {
        fun parse(key: String): GregorianCalendar? {
            val parts = key.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return GregorianCalendar(y, m - 1, d, 12, 0, 0)
        }
        val a = parse(startDateKey) ?: return 99
        val b = parse(endDateKey) ?: return 99
        val dayMs = 24L * 60 * 60 * 1000
        // Both anchored at noon local time: rounding absorbs any DST shift.
        return Math.round((b.timeInMillis - a.timeInMillis).toDouble() / dayMs).toInt()
    }

    /** Streak update applied when a session is completed on [todayKey]. */
    fun streakAfterSession(profile: UserProfile, todayKey: String): StreakOutcome {
        var streak = profile.currentStreak
        var freezes = profile.streakFreezesAvailable
        var freezeUsed = profile.lastFreezeUsedDate
        val last = profile.lastWorkoutDate
        if (last != todayKey) {
            val gap = if (last.isNullOrBlank()) Int.MAX_VALUE else daysBetween(last, todayKey)
            streak = when {
                last.isNullOrBlank() -> 1
                gap <= 0 -> maxOf(1, streak) // clock moved backwards: never lose progress
                gap == 1 -> streak + 1
                gap == 2 && freezeUsed == todayKey -> streak + 1 // already protected at app start
                gap == 2 && freezes > 0 -> {
                    freezes -= 1
                    freezeUsed = todayKey
                    streak + 1
                }
                else -> 1
            }
        }
        streak = streak.coerceAtLeast(1)
        return StreakOutcome(
            currentStreak = streak,
            bestStreak = maxOf(profile.bestStreak, streak),
            freezesAvailable = freezes,
            lastFreezeUsedDate = freezeUsed
        )
    }

    /**
     * Streak maintenance applied when the app opens (no session yet): monthly freeze refill,
     * automatic freeze use after exactly one missed day, reset after a longer gap.
     */
    fun streakOnAppOpen(profile: UserProfile, todayKey: String, monthKey: String): UserProfile {
        var freezes = profile.streakFreezesAvailable
        var refillMonth = profile.lastFreezeRefillMonth
        var streak = profile.currentStreak
        var freezeUsed = profile.lastFreezeUsedDate
        if (refillMonth != monthKey) {
            freezes = maxOf(freezes, 1).coerceAtMost(MAX_FREEZES)
            refillMonth = monthKey
        }
        val last = profile.lastWorkoutDate
        if (!last.isNullOrBlank() && streak > 0) {
            val gap = daysBetween(last, todayKey)
            if (gap == 2 && freezeUsed != todayKey) {
                if (freezes > 0) {
                    freezes -= 1
                    freezeUsed = todayKey
                } else {
                    streak = 0
                }
            } else if (gap >= 3) {
                streak = 0
            }
        }
        return profile.copy(
            streakFreezesAvailable = freezes,
            lastFreezeRefillMonth = refillMonth,
            currentStreak = streak,
            lastFreezeUsedDate = freezeUsed
        )
    }

    fun shouldUnlockNextLevel(profile: UserProfile, result: SessionResult): Boolean {
        val unlocked = profile.unlockedLevelFor(result.gameId)
        return result.accuracyPercent >= UNLOCK_ACCURACY_THRESHOLD &&
            result.level >= unlocked &&
            unlocked < MAX_LEVEL
    }

    fun performanceRating(result: SessionResult): Int =
        ((result.accuracyPercent * 0.72) + ((result.score.coerceIn(0, 1000) / 10.0) * 0.28))
            .toInt()
            .coerceIn(10, 100)

    private fun blend(old: Int, incoming: Int): Int = ((old * 0.65) + (incoming * 0.35)).toInt().coerceIn(5, 100)

    fun speedIndex(logic: Int, memory: Int, reflex: Int, empathy: Int, avgReactionMs: Int): Int {
        val reactionFactor = (1200 - avgReactionMs.coerceIn(250, 1150)) / 4
        return (((logic + memory + reflex + empathy) / 4.0) * 7.5 + reactionFactor).toInt().coerceIn(100, 1000)
    }

    fun dailyAfterSession(previous: DailyStat?, result: SessionResult): DailyAggregate {
        val prevCount = previous?.sessionsCount ?: 0
        val newCount = (prevCount + 1).coerceAtMost(500)
        val acc = result.accuracyPercent.coerceIn(0, 100)
        val avg = if (prevCount == 0) acc else (((previous?.avgAccuracy ?: 0) * prevCount + acc) / newCount).coerceIn(0, 100)
        return DailyAggregate(
            sessionsCount = newCount,
            totalScore = ((previous?.totalScore ?: 0) + result.score.coerceAtLeast(0)).coerceIn(0, 1_000_000),
            avgAccuracy = avg,
            logicCompleted = previous?.logicCompleted == true || result.pillar == CognitivePillar.LOGIC,
            memoryCompleted = previous?.memoryCompleted == true || result.pillar == CognitivePillar.MEMORY,
            reflexCompleted = previous?.reflexCompleted == true || result.pillar == CognitivePillar.REFLEX,
            empathyCompleted = previous?.empathyCompleted == true || result.pillar == CognitivePillar.EMPATHY
        )
    }

    /** Full progression for an official (non-practice) session completed on [todayKey]. */
    fun apply(profile: UserProfile, todayStat: DailyStat?, result: SessionResult, todayKey: String): Outcome {
        val unlockNext = shouldUnlockNextLevel(profile, result)
        val levels = profile.unlockedLevels.toMutableMap()
        if (unlockNext) levels[result.gameId] = (profile.unlockedLevelFor(result.gameId) + 1).toLong()

        val rating = performanceRating(result)
        val logic = if (result.pillar == CognitivePillar.LOGIC) blend(profile.logicScore, rating) else profile.logicScore
        val memory = if (result.pillar == CognitivePillar.MEMORY) blend(profile.memoryScore, rating) else profile.memoryScore
        val reflex = if (result.pillar == CognitivePillar.REFLEX) blend(profile.reflexScore, rating) else profile.reflexScore
        val empathy = if (result.pillar == CognitivePillar.EMPATHY) blend(profile.empathyScore, rating) else profile.empathyScore
        val streak = streakAfterSession(profile, todayKey)
        val sameDayStat = todayStat?.takeIf { it.dateKey == todayKey }

        val updated = profile.copy(
            currentStreak = streak.currentStreak,
            bestStreak = streak.bestStreak,
            streakFreezesAvailable = streak.freezesAvailable,
            lastFreezeUsedDate = streak.lastFreezeUsedDate,
            lastWorkoutDate = todayKey,
            logicScore = logic,
            memoryScore = memory,
            reflexScore = reflex,
            empathyScore = empathy,
            speedIndex = speedIndex(logic, memory, reflex, empathy, result.avgReactionMs),
            unlockedLevels = levels
        )
        return Outcome(updated, dailyAfterSession(sameDayStat, result), unlockNext)
    }
}
