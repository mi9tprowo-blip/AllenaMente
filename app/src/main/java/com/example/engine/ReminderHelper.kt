package com.example.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Play-Store compliant daily reminder scheduler backed by Android WorkManager.
 * - Uses PeriodicWorkRequest with zero SCHEDULE_EXACT_ALARM permissions.
 * - Skips silently if the user already completed a workout today.
 */
object ReminderHelper {
    const val UNIQUE_WORK_NAME = "allenamente_daily_reminder_work"
    const val EXTRA_OPEN_DAILY_CIRCUIT = "extra_open_daily_circuit"
    private const val CHANNEL_ID = "allenamente_daily_reminder"
    private const val PREFS_NAME = "allenamente_reminder_prefs"
    private const val KEY_LAST_WORKOUT_DATE = "last_workout_date_key"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
    private const val KEY_REMINDER_HOUR = "reminder_hour"
    private const val KEY_REMINDER_MINUTE = "reminder_minute"

    val PRESET_TIMES: List<Pair<Int, Int>> = listOf(
        8 to 30,
        13 to 0,
        18 to 30,
        21 to 0
    )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Promemoria AllenaMente",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Promemoria gentile per il circuito cognitivo quotidiano di 3 minuti."
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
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

    fun recordWorkoutCompletedToday(context: Context, dateKey: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_WORKOUT_DATE, dateKey)
            .apply()
    }

    fun hasCompletedWorkoutToday(
        context: Context,
        todayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    ): Boolean {
        val saved = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_WORKOUT_DATE, null)
        return saved == todayKey
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        val appContext = context.applicationContext
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMINDER_ENABLED, true)
            .putInt(KEY_REMINDER_HOUR, safeHour)
            .putInt(KEY_REMINDER_MINUTE, safeMinute)
            .apply()

        val initialDelayMs = computeInitialDelayMs(safeHour, safeMinute)
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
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
    }

    fun cancelDailyReminder(context: Context) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMINDER_ENABLED, false)
            .apply()
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }

    fun showReminderConfirmation(context: Context, hour: Int, minute: Int) {
        try {
            ensureChannel(context)
            val timeStr = "%02d:%02d".format(Locale.US, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Promemoria AllenaMente attivo")
                .setContentText("Ogni giorno intorno alle $timeStr ti ricorderemo il circuito (salta se hai già giocato).")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(launchDailyCircuitPendingIntent(context))
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(1042, notification)
        } catch (_: SecurityException) {
            // Permission not granted; ignored gracefully
        }
    }

    internal fun showDailyNudgeNotification(context: Context) {
        try {
            ensureChannel(context)
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("3 minuti per la tua mente")
                .setContentText("Il tuo circuito quotidiano AllenaMente è pronto. Mantieni viva la serie!")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(launchDailyCircuitPendingIntent(context))
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(1043, notification)
        } catch (_: SecurityException) {
            // Permission revoked; ignored gracefully
        }
    }

    private fun launchDailyCircuitPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DAILY_CIRCUIT, true)
        }
        return PendingIntent.getActivity(
            context,
            1042,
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
