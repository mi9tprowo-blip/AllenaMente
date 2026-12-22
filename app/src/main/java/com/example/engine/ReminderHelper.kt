package com.example.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ReminderNotificationCopy(
    val title: String,
    val body: String
)

/**
 * Play-Store compliant local daily notification system backed by Android WorkManager.
 * - Uses PeriodicWorkRequest (24h interval + 15m flex window) with zero SCHEDULE_EXACT_ALARM permissions.
 * - Automatically survives device reboots via WorkManager's built-in persistence.
 * - Skips silently if the user already completed a training session today.
 * - Personalizes copy using current streak, display name, and daily rotating cognitive prompts.
 */
object ReminderHelper {
    const val UNIQUE_WORK_NAME = "allenamente_daily_reminder_work"
    const val WEEKLY_UNIQUE_WORK_NAME = "allenamente_weekly_summary_work"
    const val EXTRA_OPEN_DAILY_CIRCUIT = "extra_open_daily_circuit"
    const val EXTRA_OPEN_DAILY_CIRCUIT_SHORTCUT = "com.example.EXTRA_OPEN_DAILY_CIRCUIT"
    const val EXTRA_OPEN_TOURNAMENT = "com.example.EXTRA_OPEN_TOURNAMENT"
    const val EXTRA_OPEN_WEEKLY_STORY = "com.example.EXTRA_OPEN_WEEKLY_STORY"
    const val CHANNEL_ID = "allenamente_daily_reminder"
    const val WEEKLY_CHANNEL_ID = "allenamente_weekly_summary"

    private const val NOTIFICATION_ID_CONFIRMATION = 1042
    private const val NOTIFICATION_ID_DAILY_NUDGE = 1043
    private const val NOTIFICATION_ID_WEEKLY_SUMMARY = 1044
    const val WEEKLY_SUMMARY_HOUR = 18
    const val WEEKLY_SUMMARY_MINUTE = 0

    private const val PREFS_NAME = "allenamente_reminder_prefs"
    private const val KEY_LAST_WORKOUT_DATE = "last_workout_date_key"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
    private const val KEY_REMINDER_HOUR = "reminder_hour"
    private const val KEY_REMINDER_MINUTE = "reminder_minute"
    private const val KEY_DISPLAY_NAME = "reminder_display_name"
    private const val KEY_CURRENT_STREAK = "reminder_current_streak"
    private const val KEY_SCHEDULED_SIGNATURE = "reminder_scheduled_signature"
    private const val KEY_WEEKLY_HEADLINE = "weekly_story_headline"
    private const val KEY_WEEKLY_NARRATIVE = "weekly_story_narrative"
    private const val KEY_WEEKLY_SESSIONS = "weekly_story_sessions"

    val PRESET_TIMES: List<Pair<Int, Int>> = listOf(
        8 to 30,
        13 to 0,
        18 to 30,
        21 to 0
    )

    private val ROTATING_PROMPTS: List<Pair<String, String>> = listOf(
        "3 minuti per la tua mente" to "Il tuo Circuito Quotidiano AllenaMente è pronto: Logica, Memoria, Riflessi ed Empatia.",
        "Accendi la concentrazione" to "Bastano pochi minuti al giorno per mantenere allenata la mente. Avvia il tuo rituale di oggi!",
        "Pausa smart di 3 minuti" to "Stacca dagli schermi passivi con una sessione rapida su AllenaMente. Anche in modalità Flusso Zen.",
        "I tuoi 4 anelli ti aspettano" to "Completa il circuito cognitivo di oggi e scopri il nuovo consiglio del Coach AI.",
        "Piccolo passo, grande abitudine" to "La costanza batte l'intensità: dedica 3 minuti alla tua palestra cognitiva."
    )

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun openSystemNotificationSettings(context: Context) {
        val intent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Promemoria quotidiano per il circuito cognitivo di 3 minuti."
                enableVibration(true)
            }
            val weeklyChannel = NotificationChannel(
                WEEKLY_CHANNEL_ID,
                context.getString(R.string.reminder_weekly_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Storia della settimana ogni domenica sera."
                enableVibration(false)
            }
            nm.createNotificationChannel(channel)
            nm.createNotificationChannel(weeklyChannel)
        }
    }

    /**
     * Pure deterministic calculation of initial delay until next occurrence of [targetHour]:[targetMinute].
     */
    fun computeInitialDelayMs(
        targetHour: Int,
        targetMinute: Int,
        now: Calendar = Calendar.getInstance()
    ): Long {
        val safeHour = targetHour.coerceIn(0, 23)
        val safeMinute = targetMinute.coerceIn(0, 59)
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    /**
     * Builds streak-aware, rotating motivational copy for daily training reminders.
     */
    fun buildReminderCopy(
        displayName: String,
        currentStreak: Int,
        dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    ): ReminderNotificationCopy {
        val cleanName = displayName.trim().take(24)
        val greeting = if (cleanName.isNotEmpty() && !cleanName.equals("Tester Provvisorio", ignoreCase = true)) {
            "Ciao $cleanName, "
        } else {
            ""
        }

        if (currentStreak >= 3) {
            return ReminderNotificationCopy(
                title = "Proteggi la tua serie di $currentStreak giorni!",
                body = "${greeting}bastano 3 minuti sul Circuito Quotidiano AllenaMente per non interrompere la tua serie attiva."
            )
        }

        val idx = ((dayOfYear % ROTATING_PROMPTS.size) + ROTATING_PROMPTS.size) % ROTATING_PROMPTS.size
        val (title, templateBody) = ROTATING_PROMPTS[idx]
        val body = if (greeting.isNotEmpty()) {
            "$greeting${templateBody.replaceFirstChar { it.lowercase(Locale.ITALIAN) }}"
        } else {
            templateBody
        }
        return ReminderNotificationCopy(title = title, body = body)
    }

    fun recordWorkoutCompletedToday(context: Context, dateKey: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_WORKOUT_DATE, dateKey)
            .apply()
    }

    fun hasCompletedWorkoutToday(
        context: Context,
        todayKey: String = ProgressionCalculator.dateKey()
    ): Boolean {
        val saved = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_WORKOUT_DATE, null)
        return saved == todayKey
    }

    fun syncUserContext(context: Context, displayName: String, currentStreak: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISPLAY_NAME, displayName.trim().take(30))
            .putInt(KEY_CURRENT_STREAK, currentStreak.coerceAtLeast(0))
            .apply()
    }

    /**
     * Keeps WorkManager in sync with user profile settings without resetting the schedule timer
     * when hour/minute haven't changed (prevents drift on every app launch).
     */
    fun syncScheduleFromProfile(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        displayName: String,
        currentStreak: Int
    ) {
        syncUserContext(context, displayName, currentStreak)
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val targetSignature = if (enabled) "ON:$safeHour:$safeMinute" else "OFF"
        val currentSignature = prefs.getString(KEY_SCHEDULED_SIGNATURE, null)

        if (currentSignature == targetSignature) return

        if (enabled) {
            scheduleDailyReminder(appContext, safeHour, safeMinute)
            scheduleWeeklySummary(appContext)
        } else {
            cancelDailyReminder(appContext)
            cancelWeeklySummary(appContext)
        }
    }

    /** Computes milliseconds from [now] until the next occurrence of [dayOfWeek] at [hour]:[minute]. */
    fun computeNextWeeklyDelayMs(
        dayOfWeek: Int = Calendar.SUNDAY,
        hour: Int = WEEKLY_SUMMARY_HOUR,
        minute: Int = WEEKLY_SUMMARY_MINUTE,
        now: Calendar = Calendar.getInstance()
    ): Long {
        val target = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 7)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    /** Computes milliseconds from [now] until the next Sunday at [hour]:[minute]. */
    fun computeNextSundayDelayMs(
        hour: Int = WEEKLY_SUMMARY_HOUR,
        minute: Int = WEEKLY_SUMMARY_MINUTE,
        now: Calendar = Calendar.getInstance()
    ): Long = computeNextWeeklyDelayMs(
        dayOfWeek = Calendar.SUNDAY,
        hour = hour,
        minute = minute,
        now = now
    )

    fun syncWeeklySummarySnapshot(
        context: Context,
        headline: String,
        narrative: String,
        sessionsThisWeek: Int
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEEKLY_HEADLINE, headline)
            .putString(KEY_WEEKLY_NARRATIVE, narrative)
            .putInt(KEY_WEEKLY_SESSIONS, sessionsThisWeek.coerceAtLeast(0))
            .apply()
    }

    fun scheduleWeeklySummary(
        context: Context,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP,
        dayOfWeek: Int = TrainingPreferencesStore.weeklyDay.value,
        hour: Int = TrainingPreferencesStore.weeklyHour.value,
        minute: Int = TrainingPreferencesStore.weeklyMinute.value
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        val initialDelayMs = computeNextWeeklyDelayMs(dayOfWeek, hour, minute)
        val request = PeriodicWorkRequestBuilder<WeeklyStoryWorker>(
            repeatInterval = 7,
            repeatIntervalTimeUnit = TimeUnit.DAYS,
            flexTimeInterval = 30,
            flexTimeIntervalUnit = TimeUnit.MINUTES
        )
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .addTag(WEEKLY_UNIQUE_WORK_NAME)
            .build()
        runCatching {
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WEEKLY_UNIQUE_WORK_NAME,
                policy,
                request
            )
        }
    }

    fun cancelWeeklySummary(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(WEEKLY_UNIQUE_WORK_NAME)
        }
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        val appContext = context.applicationContext
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        ensureChannel(appContext)

        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMINDER_ENABLED, true)
            .putInt(KEY_REMINDER_HOUR, safeHour)
            .putInt(KEY_REMINDER_MINUTE, safeMinute)
            .putString(KEY_SCHEDULED_SIGNATURE, "ON:$safeHour:$safeMinute")
            .apply()

        val initialDelayMs = computeInitialDelayMs(safeHour, safeMinute)
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
            flexTimeInterval = 15,
            flexTimeIntervalUnit = TimeUnit.MINUTES
        )
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .addTag(UNIQUE_WORK_NAME)
            .build()

        runCatching {
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
        scheduleWeeklySummary(appContext)
    }

    fun cancelDailyReminder(context: Context) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMINDER_ENABLED, false)
            .putString(KEY_SCHEDULED_SIGNATURE, "OFF")
            .apply()
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
        cancelWeeklySummary(appContext)
    }

    fun showReminderConfirmation(context: Context, hour: Int, minute: Int) {
        if (!hasNotificationPermission(context)) return
        try {
            ensureChannel(context)
            val timeStr = "%02d:%02d".format(Locale.US, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            val contentText = "Ogni giorno intorno alle $timeStr ti ricorderemo il circuito cognitivo (salta in automatico se hai già giocato)."
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_allenamente)
                .setContentTitle("Promemoria AllenaMente attivo")
                .setContentText(contentText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(launchDailyCircuitPendingIntent(context))
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_CONFIRMATION, notification)
        } catch (_: SecurityException) {
            // Permission not granted; ignored gracefully
        }
    }

    fun showTestDailyNotification(context: Context, displayName: String, currentStreak: Int): Boolean {
        if (!hasNotificationPermission(context)) return false
        syncUserContext(context, displayName, currentStreak)
        return showDailyNudgeNotification(context)
    }

    internal fun showDailyNudgeNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        return try {
            ensureChannel(context)
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty()
            val streak = prefs.getInt(KEY_CURRENT_STREAK, 0)
            val copy = buildReminderCopy(displayName = displayName, currentStreak = streak)
            val launchIntent = launchDailyCircuitPendingIntent(context)

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_allenamente)
                .setContentTitle(copy.title)
                .setContentText(copy.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(launchIntent)
                .addAction(
                    R.drawable.ic_notification_allenamente,
                    "Inizia Circuito",
                    launchIntent
                )
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DAILY_NUDGE, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    internal fun showWeeklySummaryNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        return try {
            ensureChannel(context)
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cachedHeadline = prefs.getString(KEY_WEEKLY_HEADLINE, null)
            val cachedNarrative = prefs.getString(KEY_WEEKLY_NARRATIVE, null)
            val cachedSessions = prefs.getInt(KEY_WEEKLY_SESSIONS, 0)

            val (headline, narrative, sessionsCount) = if (!cachedHeadline.isNullOrBlank() && !cachedNarrative.isNullOrBlank() && cachedSessions > 0) {
                Triple(cachedHeadline, cachedNarrative, cachedSessions)
            } else {
                val todayKey = ProgressionCalculator.dateKey()
                val snapshot = com.example.data.local.LocalProgressStore(context).load()
                val profile = snapshot.profile ?: com.example.data.model.UserProfile()
                val balance = CognitiveBalanceEngine.evaluate(
                    profile = profile,
                    recentSessions = snapshot.sessions,
                    todayStat = snapshot.dailyStats.firstOrNull { it.dateKey == todayKey },
                    todayDateKey = todayKey
                ).balanceIndex
                val story = WeeklyStoryEngine.generate(
                    profile = profile,
                    sessions = snapshot.sessions,
                    dailyStats = snapshot.dailyStats,
                    balanceIndex = balance,
                    isEnglish = java.util.Locale.getDefault().language == "en"
                )
                Triple(story.headlineIt, story.narrativeIt, story.sessionsThisWeek)
            }

            if (sessionsCount <= 0) return false

            val launchIntent = launchWeeklyStoryPendingIntent(context)
            val notification = NotificationCompat.Builder(context, WEEKLY_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_allenamente)
                .setContentTitle(headline)
                .setContentText(narrative)
                .setStyle(NotificationCompat.BigTextStyle().bigText(narrative))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(launchIntent)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WEEKLY_SUMMARY, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun launchDailyCircuitPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DAILY_CIRCUIT, true)
        }
        return PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_CONFIRMATION,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun launchWeeklyStoryPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_WEEKLY_STORY, true)
        }
        return PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_WEEKLY_SUMMARY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (ReminderHelper.hasCompletedWorkoutToday(applicationContext)) {
            return Result.success()
        }
        ReminderHelper.showDailyNudgeNotification(applicationContext)
        return Result.success()
    }
}

class WeeklyStoryWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        ReminderHelper.showWeeklySummaryNotification(applicationContext)
        Result.success()
    }
}
