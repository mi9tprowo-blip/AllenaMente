package com.example.engine

import android.content.Context
import com.example.data.model.BadgeCategory
import com.example.data.model.BadgeTier
import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.TrainingSession
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Feature #3: Flexible Weekly Goal (3 / 5 / 7 days), Monthly Habit Calendar,
 * and deterministic Milestone Achievements Showcase.
 */
object WeeklyGoalStore {
    private const val PREFS_NAME = "allenamente_weekly_goal_prefs"
    private const val KEY_TARGET_DAYS = "weekly_target_days"
    val ALLOWED_TARGETS = listOf(3, 5, 7)

    private val _targetDays = MutableStateFlow(5)
    val targetDays: StateFlow<Int> = _targetDays.asStateFlow()

    fun load(context: Context): Int {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_TARGET_DAYS, 5)
        val valid = if (raw in ALLOWED_TARGETS) raw else 5
        _targetDays.value = valid
        return valid
    }

    fun setTargetDays(context: Context, days: Int) {
        val valid = if (days in ALLOWED_TARGETS) days else 5
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TARGET_DAYS, valid)
            .apply()
        _targetDays.value = valid
    }
}

data class WeeklyGoalProgress(
    val activeDaysThisWeek: Int,
    val targetDays: Int,
    val goalReached: Boolean,
    val weekDayLabelsDone: List<Pair<String, Boolean>> // Lun..Dom
)

enum class CalendarDayStatus {
    EMPTY_PADDING,
    INACTIVE,
    ACTIVE,   // 1..3 rings
    PERFECT,  // 4/4 rings
    FREEZE    // protected via Streak Freeze
}

data class CalendarDayCell(
    val dayOfMonth: Int?, // null for leading/trailing grid padding
    val dateKey: String?,
    val status: CalendarDayStatus,
    val isToday: Boolean
)

data class MonthlyCalendarModel(
    val monthTitleIt: String,
    val activeDaysCount: Int,
    val perfectDaysCount: Int,
    val cells: List<CalendarDayCell>
)

data class AchievementBadge(
    val id: String,
    val titleIt: String,
    val descriptionIt: String,
    val unlocked: Boolean,
    val progressLabelIt: String,
    val tier: BadgeTier = BadgeTier.BRONZE,
    val category: BadgeCategory = BadgeCategory.MASTERY,
    val currentValue: Int = 0,
    val targetValue: Int = 1,
    val unlockedAtEpochMs: Long? = null,
    val storedInCloud: Boolean = false
) {
    val progressFraction: Float
        get() = if (unlocked) 1f else (currentValue.toFloat() / targetValue.coerceAtLeast(1)).coerceIn(0f, 1f)
}

object HabitAndAchievementsEngine {
    private val italianMonths = listOf(
        "Gennaio", "Febbraio", "Marzo", "Aprile", "Maggio", "Giugno",
        "Luglio", "Agosto", "Settembre", "Ottobre", "Novembre", "Dicembre"
    )
    private val italianWeekDaysShort = listOf("L", "M", "M", "G", "V", "S", "D")

    fun evaluateWeeklyGoal(
        dailyStats: List<DailyStat>,
        targetDays: Int,
        todayCalendar: Calendar = Calendar.getInstance()
    ): WeeklyGoalProgress {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val activeKeys = dailyStats.filter { it.sessionsCount > 0 }.map { it.dateKey }.toSet()

        // Find Monday of the current week
        val monday = (todayCalendar.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.MONDAY
            val dow = get(Calendar.DAY_OF_WEEK)
            val deltaFromMonday = when (dow) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> -1
                Calendar.WEDNESDAY -> -2
                Calendar.THURSDAY -> -3
                Calendar.FRIDAY -> -4
                Calendar.SATURDAY -> -5
                Calendar.SUNDAY -> -6
                else -> 0
            }
            add(Calendar.DAY_OF_MONTH, deltaFromMonday)
        }

        val dayFlags = (0..6).map { offset ->
            val c = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
            val key = fmt.format(c.time)
            italianWeekDaysShort[offset] to (key in activeKeys)
        }
        val activeCount = dayFlags.count { it.second }
        val safeTarget = targetDays.coerceIn(1, 7)
        return WeeklyGoalProgress(
            activeDaysThisWeek = activeCount,
            targetDays = safeTarget,
            goalReached = activeCount >= safeTarget,
            weekDayLabelsDone = dayFlags
        )
    }

    fun buildMonthlyCalendar(
        dailyStats: List<DailyStat>,
        lastFreezeUsedDate: String?,
        referenceCalendar: Calendar = Calendar.getInstance()
    ): MonthlyCalendarModel {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayKey = fmt.format(referenceCalendar.time)
        val year = referenceCalendar.get(Calendar.YEAR)
        val month = referenceCalendar.get(Calendar.MONTH)
        val monthTitle = "${italianMonths.getOrElse(month) { "Mese" }} $year"

        val statsByDate = dailyStats.associateBy { it.dateKey }

        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val leadingEmpty = when (firstOfMonth.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }

        val cells = mutableListOf<CalendarDayCell>()
        repeat(leadingEmpty) {
            cells.add(CalendarDayCell(null, null, CalendarDayStatus.EMPTY_PADDING, false))
        }

        var activeDays = 0
        var perfectDays = 0
        for (day in 1..daysInMonth) {
            val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
            val stat = statsByDate[dateKey]
            val status = when {
                stat != null && stat.completedRingsCount >= 4 -> {
                    activeDays += 1
                    perfectDays += 1
                    CalendarDayStatus.PERFECT
                }
                stat != null && stat.sessionsCount > 0 -> {
                    activeDays += 1
                    CalendarDayStatus.ACTIVE
                }
                lastFreezeUsedDate == dateKey -> CalendarDayStatus.FREEZE
                else -> CalendarDayStatus.INACTIVE
            }
            cells.add(
                CalendarDayCell(
                    dayOfMonth = day,
                    dateKey = dateKey,
                    status = status,
                    isToday = dateKey == todayKey
                )
            )
        }

        while (cells.size % 7 != 0) {
            cells.add(CalendarDayCell(null, null, CalendarDayStatus.EMPTY_PADDING, false))
        }

        return MonthlyCalendarModel(
            monthTitleIt = monthTitle,
            activeDaysCount = activeDays,
            perfectDaysCount = perfectDays,
            cells = cells
        )
    }

    fun evaluateAchievements(
        profile: UserProfile,
        sessions: List<TrainingSession>,
        dailyStats: List<DailyStat>,
        balanceIndex: Int
    ): List<AchievementBadge> {
        val totalSessions = sessions.size
        val distinctGames = sessions.map { it.gameId }.toSet().size
        val perfectAccuracyCount = sessions.count { it.accuracyPercent >= 100 }
        val zenSessionsCount = sessions.count { it.zenModeUsed }
        val empathySessionsCount = sessions.count { it.pillar == CognitivePillar.EMPATHY.name }
        val maxUnlockedLevel = profile.unlockedLevels.values.maxOrNull()?.toInt() ?: 1
        val perfectRingDays = dailyStats.count { it.completedRingsCount >= 4 }

        return listOf(
            AchievementBadge(
                id = "first_spark",
                titleIt = "Prima Scintilla",
                descriptionIt = "Completa la tua prima sessione cognitiva",
                unlocked = totalSessions >= 1,
                progressLabelIt = "${totalSessions.coerceAtMost(1)}/1",
                tier = BadgeTier.BRONZE,
                category = BadgeCategory.EXPLORER,
                currentValue = totalSessions.coerceAtMost(1),
                targetValue = 1
            ),
            AchievementBadge(
                id = "four_rings_day",
                titleIt = "Giornata Completa",
                descriptionIt = "Chiudi tutti e 4 gli anelli in un giorno",
                unlocked = perfectRingDays >= 1,
                progressLabelIt = "${perfectRingDays.coerceAtMost(1)}/1",
                tier = BadgeTier.SILVER,
                category = BadgeCategory.STREAK,
                currentValue = perfectRingDays.coerceAtMost(1),
                targetValue = 1
            ),
            AchievementBadge(
                id = "week_streak",
                titleIt = "Settimana d'Oro",
                descriptionIt = "Raggiungi 7 giorni di serie consecutiva",
                unlocked = profile.bestStreak >= 7,
                progressLabelIt = "${profile.bestStreak.coerceAtMost(7)}/7 gg",
                tier = BadgeTier.GOLD,
                category = BadgeCategory.STREAK,
                currentValue = profile.bestStreak.coerceAtMost(7),
                targetValue = 7
            ),
            AchievementBadge(
                id = "accuracy_100",
                titleIt = "Precisione Chirurgica",
                descriptionIt = "Chiudi un esercizio al 100% di accuratezza",
                unlocked = perfectAccuracyCount >= 1,
                progressLabelIt = "${perfectAccuracyCount.coerceAtMost(1)}/1",
                tier = BadgeTier.SILVER,
                category = BadgeCategory.PRECISION,
                currentValue = perfectAccuracyCount.coerceAtMost(1),
                targetValue = 1
            ),
            AchievementBadge(
                id = "explorer_5",
                titleIt = "Esploratore Curioso",
                descriptionIt = "Prova almeno 5 giochi diversi del catalogo",
                unlocked = distinctGames >= 5,
                progressLabelIt = "${distinctGames.coerceAtMost(5)}/5",
                tier = BadgeTier.BRONZE,
                category = BadgeCategory.EXPLORER,
                currentValue = distinctGames.coerceAtMost(5),
                targetValue = 5
            ),
            AchievementBadge(
                id = "catalog_10",
                titleIt = "Atleta Poliedrico",
                descriptionIt = "Prova almeno 10 giochi diversi",
                unlocked = distinctGames >= 10,
                progressLabelIt = "${distinctGames.coerceAtMost(10)}/10",
                tier = BadgeTier.GOLD,
                category = BadgeCategory.EXPLORER,
                currentValue = distinctGames.coerceAtMost(10),
                targetValue = 10
            ),
            AchievementBadge(
                id = "zen_mind",
                titleIt = "Mente Zen",
                descriptionIt = "Completa 3 sessioni in modalità Flusso Zen",
                unlocked = zenSessionsCount >= 3,
                progressLabelIt = "${zenSessionsCount.coerceAtMost(3)}/3",
                tier = BadgeTier.SILVER,
                category = BadgeCategory.MASTERY,
                currentValue = zenSessionsCount.coerceAtMost(3),
                targetValue = 3
            ),
            AchievementBadge(
                id = "empathy_heart",
                titleIt = "Cuore Empatico",
                descriptionIt = "Completa 5 esercizi nel pilastro Empatia",
                unlocked = empathySessionsCount >= 5,
                progressLabelIt = "${empathySessionsCount.coerceAtMost(5)}/5",
                tier = BadgeTier.SILVER,
                category = BadgeCategory.MASTERY,
                currentValue = empathySessionsCount.coerceAtMost(5),
                targetValue = 5
            ),
            AchievementBadge(
                id = "harmony_85",
                titleIt = "Armonia Totale",
                descriptionIt = "Raggiungi un indice di armonia ≥ 85%",
                unlocked = balanceIndex >= 85 && totalSessions >= 2,
                progressLabelIt = "$balanceIndex%",
                tier = BadgeTier.GOLD,
                category = BadgeCategory.PRECISION,
                currentValue = if (totalSessions >= 2) balanceIndex.coerceAtMost(85) else 0,
                targetValue = 85
            ),
            AchievementBadge(
                id = "level_5",
                titleIt = "Scalatore Lv.5",
                descriptionIt = "Sblocca il livello 5 in qualsiasi esercizio",
                unlocked = maxUnlockedLevel >= 5,
                progressLabelIt = "Lv.${maxUnlockedLevel.coerceAtMost(5)}/5",
                tier = BadgeTier.GOLD,
                category = BadgeCategory.MASTERY,
                currentValue = maxUnlockedLevel.coerceAtMost(5),
                targetValue = 5
            ),
            AchievementBadge(
                id = "sessions_20",
                titleIt = "Abitudine Solida",
                descriptionIt = "Completa 20 sessioni di allenamento",
                unlocked = totalSessions >= 20,
                progressLabelIt = "${totalSessions.coerceAtMost(20)}/20",
                tier = BadgeTier.PLATINUM,
                category = BadgeCategory.STREAK,
                currentValue = totalSessions.coerceAtMost(20),
                targetValue = 20
            ),
            AchievementBadge(
                id = "speed_750",
                titleIt = "Mente Scattante",
                descriptionIt = "Supera 750 pt nell'Indice di Velocità",
                unlocked = profile.speedIndex >= 750,
                progressLabelIt = "${profile.speedIndex}/750",
                tier = BadgeTier.PLATINUM,
                category = BadgeCategory.PRECISION,
                currentValue = profile.speedIndex.coerceAtMost(750),
                targetValue = 750
            )
        )
    }

    /**
     * Merges live milestone evaluation with badges permanently persisted in Firestore.
     * Once a badge is stored in Firestore, it stays permanently unlocked even if transient
     * metrics (like harmony index) fluctuate later, and displays its server unlock timestamp.
     */
    fun mergeWithPersistedBadges(
        evaluated: List<AchievementBadge>,
        persisted: List<UserBadge>
    ): List<AchievementBadge> {
        val persistedById = persisted.associateBy { it.badgeId.ifBlank { it.id } }
        return evaluated.map { badge ->
            val saved = persistedById[badge.id]
            if (saved != null) {
                badge.copy(
                    unlocked = true,
                    currentValue = maxOf(badge.currentValue, badge.targetValue),
                    unlockedAtEpochMs = saved.unlockedAt?.toDate()?.time,
                    storedInCloud = true
                )
            } else {
                badge
            }
        }
    }

    /**
     * Returns newly satisfied milestone badges that are not yet stored in Firestore.
     */
    fun findNewlyUnlockedBadges(
        evaluated: List<AchievementBadge>,
        persisted: List<UserBadge>
    ): List<AchievementBadge> {
        val existingIds = persisted.map { it.badgeId.ifBlank { it.id } }.toSet()
        return evaluated.filter { it.unlocked && it.id !in existingIds }
    }
}
