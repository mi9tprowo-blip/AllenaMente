package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Idea #6: Zero-asset offline procedural ambient Focus Soundscapes synthesized in real time
 * via Android AudioTrack (MODE_STREAM). Keeps APK lightweight with zero bundled audio files.
 */
enum class FocusSoundscape(
    val labelIt: String,
    val subtitleIt: String
) {
    OFF("Spento", "Solo effetti interattivi"),
    SOFT_RAIN("Pioggia Leggera", "Rumore rosa morbido per la calma"),
    WARM_BROWN("Rumore Marrone", "Sottofondo profondo anti-distrazione"),
    ALPHA_PULSE("Onde Calme", "Armonica rilassante a bassa frequenza");

    companion object {
        fun fromRaw(raw: String?): FocusSoundscape =
            entries.firstOrNull { it.name == raw } ?: OFF
    }
}

object FocusSoundscapeEngine {
    private const val PREFS_NAME = "allenamente_soundscape_prefs"
    private const val KEY_SOUNDSCAPE = "selected_soundscape"
    private const val SAMPLE_RATE = 16000
    private const val CHUNK_SAMPLES = 2048

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    private var currentPlaying: FocusSoundscape = FocusSoundscape.OFF

    private val _selectedSoundscape = MutableStateFlow(FocusSoundscape.OFF)
    val selectedSoundscape: StateFlow<FocusSoundscape> = _selectedSoundscape.asStateFlow()

    fun loadPreference(context: Context): FocusSoundscape {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = FocusSoundscape.fromRaw(prefs.getString(KEY_SOUNDSCAPE, null))
        _selectedSoundscape.value = loaded
        return loaded
    }

    fun selectSoundscape(context: Context, soundscape: FocusSoundscape) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SOUNDSCAPE, soundscape.name).apply()
        _selectedSoundscape.value = soundscape
    }

    fun start(soundscape: FocusSoundscape, soundEnabled: Boolean, nightCalm: Boolean) {
        if (!soundEnabled || soundscape == FocusSoundscape.OFF) {
            stop()
            return
        }
        if (currentPlaying == soundscape && activeJob?.isActive == true) return
        stop()
        currentPlaying = soundscape
        activeJob = scope.launch {
            streamSoundscape(soundscape, nightCalm)
        }
    }

    fun stop() {
        currentPlaying = FocusSoundscape.OFF
        activeJob?.cancel()
        activeJob = null
    }

    private fun CoroutineScope.streamSoundscape(soundscape: FocusSoundscape, nightCalm: Boolean) {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(CHUNK_SAMPLES * 2)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()

            val buffer = ShortArray(CHUNK_SAMPLES)
            val gain = if (nightCalm) 0.085 else 0.125
            val rng = Random(42)
            var brownState = 0.0
            var pinkB0 = 0.0
            var pinkB1 = 0.0
            var pinkB2 = 0.0
            var sampleIndex = 0L

            while (isActive) {
                for (i in 0 until CHUNK_SAMPLES) {
                    val raw = when (soundscape) {
                        FocusSoundscape.SOFT_RAIN -> {
                            val white = rng.nextDouble(-1.0, 1.0)
                            pinkB0 = 0.997 * pinkB0 + white * 0.029
                            pinkB1 = 0.985 * pinkB1 + white * 0.032
                            pinkB2 = 0.950 * pinkB2 + white * 0.048
                            val rainBed = (pinkB0 + pinkB1 + pinkB2 + white * 0.035) * 0.65
                            val slowBreath = 0.85 + 0.15 * sin(2.0 * PI * 0.12 * (sampleIndex.toDouble() / SAMPLE_RATE))
                            rainBed * slowBreath
                        }
                        FocusSoundscape.WARM_BROWN -> {
                            val white = rng.nextDouble(-1.0, 1.0)
                            brownState = (brownState + (0.025 * white)) / 1.025
                            (brownState * 3.2).coerceIn(-1.0, 1.0)
                        }
                        FocusSoundscape.ALPHA_PULSE -> {
                            val t = sampleIndex.toDouble() / SAMPLE_RATE
                            val carrier = sin(2.0 * PI * 174.0 * t) * 0.55 +
                                sin(2.0 * PI * 261.63 * t) * 0.25 +
                                sin(2.0 * PI * 348.0 * t) * 0.12
                            val pulse = 0.70 + 0.30 * sin(2.0 * PI * 0.20 * t)
                            carrier * pulse
                        }
                        FocusSoundscape.OFF -> 0.0
                    }
                    sampleIndex++
                    buffer[i] = (raw * gain * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                track.write(buffer, 0, buffer.size)
            }
        } catch (_: Exception) {
            // Gracefully ignore audio backend unavailability on headless devices/tests
        } finally {
            try {
                track?.stop()
            } catch (_: Exception) {
            }
            try {
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
