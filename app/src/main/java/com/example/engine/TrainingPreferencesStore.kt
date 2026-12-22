package com.example.engine

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

/**
 * Device-local training preferences decoupled from Firestore rules:
 * - optional auto-advance on puzzle explanations
 * - preferred day/time for the weekly summary notification
 */
object TrainingPreferencesStore {
    private const val PREFS_NAME = "allenamente_training_prefs"
    private const val KEY_AUTO_ADVANCE = "auto_advance_explanations"
    private const val KEY_WEEKLY_DAY = "weekly_summary_day"
    private const val KEY_WEEKLY_HOUR = "weekly_summary_hour"
    private const val KEY_WEEKLY_MINUTE = "weekly_summary_minute"

    val WEEKLY_DAY_OPTIONS: List<Int> = listOf(
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY,
        Calendar.MONDAY
    )

    val WEEKLY_TIME_PRESETS: List<Pair<Int, Int>> = listOf(
        9 to 0,
        13 to 0,
        18 to 0,
        21 to 0
    )

    private val _autoAdvance = MutableStateFlow(false)
    val autoAdvance: StateFlow<Boolean> = _autoAdvance.asStateFlow()

    private val _weeklyDay = MutableStateFlow(Calendar.SUNDAY)
    val weeklyDay: StateFlow<Int> = _weeklyDay.asStateFlow()

    private val _weeklyHour = MutableStateFlow(18)
    val weeklyHour: StateFlow<Int> = _weeklyHour.asStateFlow()

    private val _weeklyMinute = MutableStateFlow(0)
    val weeklyMinute: StateFlow<Int> = _weeklyMinute.asStateFlow()

    fun load(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _autoAdvance.value = prefs.getBoolean(KEY_AUTO_ADVANCE, false)
        _weeklyDay.value = prefs.getInt(KEY_WEEKLY_DAY, Calendar.SUNDAY)
        _weeklyHour.value = prefs.getInt(KEY_WEEKLY_HOUR, 18).coerceIn(0, 23)
        _weeklyMinute.value = prefs.getInt(KEY_WEEKLY_MINUTE, 0).coerceIn(0, 59)
    }

    fun setAutoAdvance(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_ADVANCE, enabled)
            .apply()
        _autoAdvance.value = enabled
    }

    fun setWeeklySchedule(context: Context, dayOfWeek: Int, hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WEEKLY_DAY, dayOfWeek)
            .putInt(KEY_WEEKLY_HOUR, safeHour)
            .putInt(KEY_WEEKLY_MINUTE, safeMinute)
            .apply()
        _weeklyDay.value = dayOfWeek
        _weeklyHour.value = safeHour
        _weeklyMinute.value = safeMinute
    }
}
