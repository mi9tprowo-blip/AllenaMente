package com.example.engine

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Centralized tactile feedback (Haptics) helper for AllenaMente.
 * Provides crisp, subtle pulses for taps, correct answers, gentle double-pulse on errors,
 * and a celebratory ripple on session completion or personal bests.
 */
object HapticsHelper {
    private const val PREFS_NAME = "allenamente_haptics_prefs"
    private const val KEY_ENABLED = "haptics_enabled"

    @Volatile
    private var appContext: Context? = null

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        val saved = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
        _enabled.value = saved
    }

    fun setEnabled(context: Context, isEnabled: Boolean) {
        val app = context.applicationContext
        appContext = app
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, isEnabled)
            .apply()
        _enabled.value = isEnabled
    }

    fun playTap() {
        if (!_enabled.value) return
        vibrateOneShot(durationMs = 10L, amplitude = 50)
    }

    fun playCorrect() {
        if (!_enabled.value) return
        vibrateOneShot(durationMs = 18L, amplitude = 95)
    }

    fun playError() {
        if (!_enabled.value) return
        vibrateWaveform(longArrayOf(0L, 22L, 42L, 28L), intArrayOf(0, 110, 0, 90))
    }

    fun playCelebration() {
        if (!_enabled.value) return
        vibrateWaveform(longArrayOf(0L, 20L, 45L, 25L, 45L, 40L), intArrayOf(0, 90, 0, 125, 0, 160))
    }

    private fun vibratorOrNull(): Vibrator? {
        val ctx = appContext ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val v = vibratorOrNull() ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (v.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
                v.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Ignore hardware unavailability on emulators/headless devices
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibratorOrNull() ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (v.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        } catch (_: Exception) {
            // Ignore hardware unavailability
        }
    }
}
