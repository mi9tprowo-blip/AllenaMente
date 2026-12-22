package com.example.engine

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Device-local training preferences that should stay decoupled from Firestore rules
 * (e.g. optional auto-advance on puzzle explanations).
 */
object TrainingPreferencesStore {
    private const val PREFS_NAME = "allenamente_training_prefs"
    private const val KEY_AUTO_ADVANCE = "auto_advance_explanations"

    private val _autoAdvance = MutableStateFlow(false)
    val autoAdvance: StateFlow<Boolean> = _autoAdvance.asStateFlow()

    fun load(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _autoAdvance.value = prefs.getBoolean(KEY_AUTO_ADVANCE, false)
    }

    fun setAutoAdvance(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_ADVANCE, enabled)
            .apply()
        _autoAdvance.value = enabled
    }
}
