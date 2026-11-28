package com.example.engine

import android.content.Context
import com.example.data.model.gameById
import com.example.ui.theme.GenerationalPreset

/**
 * Idea #8: 14-day Thematic Guided Programs built on top of AllenaMente's procedural suite.
 * Gives Students, Workers, and Over-65 Seniors a clear, real-world daily purpose.
 */
enum class GuidedProgramType(
    val titleIt: String,
    val audienceIt: String,
    val subtitleIt: String,
    val recommendedPreset: GenerationalPreset,
    val preferZen: Boolean,
    val scheduleGameIds: List<String> // 14-day rotating sequence
) {
    PRE_EXAM_FOCUS(
        titleIt = "Focus Pre-Esame",
        audienceIt = "Studenti • 14 giorni",
        subtitleIt = "Memoria di lavoro, logica astratta e tenuta dell'attenzione",
        recommendedPreset = GenerationalPreset.STUDENT,
        preferZen = false,
        scheduleGameIds = listOf(
            "digit-span", "raven-matrix", "n-back", "abstract-sequences",
            "light-matrix", "dynamic-stroop", "social-empathy-lab",
            "pattern-folding", "hippocampus-maze", "neural-circuit",
            "trail-making", "n-back", "raven-matrix", "social-empathy-lab"
        )
    ),
    POST_WORK_RESET(
        titleIt = "Stacco Post-Ufficio",
        audienceIt = "Lavoratori • 14 giorni",
        subtitleIt = "Decompressione mentale, empatia relazionale e focus calmo",
        recommendedPreset = GenerationalPreset.PROFESSIONAL,
        preferZen = true,
        scheduleGameIds = listOf(
            "social-empathy-lab", "neural-circuit", "emotional-resonance", "light-matrix",
            "perspective-compass", "trail-making", "hippocampus-maze",
            "social-empathy-lab", "pattern-folding", "mind-eyes",
            "neural-circuit", "kinetic-mirror", "perspective-compass", "social-empathy-lab"
        )
    ),
    AGILE_SENIOR(
        titleIt = "Mente Agile Over-65",
        audienceIt = "Senior • 14 giorni • Zero fretta",
        subtitleIt = "Testo grande, Flusso Zen attivo, memoria spaziale ed empatia",
        recommendedPreset = GenerationalPreset.SENIOR,
        preferZen = true,
        scheduleGameIds = listOf(
            "light-matrix", "social-empathy-lab", "abstract-sequences", "emotional-resonance",
            "hippocampus-maze", "raven-matrix", "perspective-compass",
            "digit-span", "kinetic-mirror", "neural-circuit",
            "mind-eyes", "trail-making", "social-empathy-lab", "light-matrix"
        )
    );

    fun gameIdForDay(dayOneBased: Int): String {
        val idx = (dayOneBased - 1).coerceIn(0, scheduleGameIds.lastIndex)
        return scheduleGameIds[idx]
    }

    fun gameTitleForDay(dayOneBased: Int): String = gameById(gameIdForDay(dayOneBased)).titleIt

    companion object {
        fun fromRaw(raw: String?): GuidedProgramType =
            entries.firstOrNull { it.name == raw } ?: POST_WORK_RESET
    }
}

data class GuidedProgramProgress(
    val program: GuidedProgramType,
    val completedDays: Int, // 0..14
    val lastCompletedDateKey: String?
) {
    val currentDayNumber: Int get() = (completedDays + 1).coerceAtMost(14)
    val isFinished: Boolean get() = completedDays >= 14
    val todayGameId: String get() = program.gameIdForDay(currentDayNumber)
}

object GuidedProgramStore {
    private const val PREFS_NAME = "allenamente_guided_programs_prefs"
    private const val KEY_ACTIVE_PROGRAM = "active_program"
    private const val KEY_DAYS_PREFIX = "days_"
    private const val KEY_LAST_DATE_PREFIX = "last_date_"

    fun load(context: Context): GuidedProgramProgress {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val program = GuidedProgramType.fromRaw(prefs.getString(KEY_ACTIVE_PROGRAM, null))
        val days = prefs.getInt("$KEY_DAYS_PREFIX${program.name}", 0).coerceIn(0, 14)
        val lastDate = prefs.getString("$KEY_LAST_DATE_PREFIX${program.name}", null)
        return GuidedProgramProgress(program, days, lastDate)
    }

    fun selectProgram(context: Context, program: GuidedProgramType): GuidedProgramProgress {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACTIVE_PROGRAM, program.name).apply()
        return load(context)
    }

    fun markTodayCompletedIfMatching(
        context: Context,
        playedGameId: String,
        todayDateKey: String
    ): GuidedProgramProgress {
        val current = load(context)
        if (current.isFinished) return current
        if (current.lastCompletedDateKey == todayDateKey) return current
        if (current.todayGameId != playedGameId) return current

        val nextDays = (current.completedDays + 1).coerceAtMost(14)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("$KEY_DAYS_PREFIX${current.program.name}", nextDays)
            .putString("$KEY_LAST_DATE_PREFIX${current.program.name}", todayDateKey)
            .apply()
        return GuidedProgramProgress(current.program, nextDays, todayDateKey)
    }
}
