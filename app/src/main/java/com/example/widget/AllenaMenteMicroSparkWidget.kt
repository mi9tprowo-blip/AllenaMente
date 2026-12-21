package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.engine.ProgressionCalculator
import java.util.Calendar

/**
 * Idea #5: Android Home Screen Widget ("Micro-Scintilla" da 60 Secondi).
 * Displays today's cognitive rings, active streak, and a rotating daily micro-spark prompt
 * that launches directly into a snappy 60-second exercise in AllenaMente.
 */
class AllenaMenteMicroSparkWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        const val EXTRA_LAUNCH_MICRO_SPARK = "com.example.EXTRA_LAUNCH_MICRO_SPARK"
        const val EXTRA_MICRO_SPARK_GAME_ID = "com.example.EXTRA_MICRO_SPARK_GAME_ID"

        private const val PREFS_NAME = "allenamente_widget_prefs"
        private const val KEY_RINGS = "rings_done"
        private const val KEY_STREAK = "current_streak"
        private const val KEY_SPEED = "speed_index"
        private const val KEY_DATE = "snapshot_date"

        private val dailyMicroSparks = listOf(
            Triple("subitizing", "Lampo Logico • 1 min", "Stima istantanea: allena il colpo d'occhio numerico."),
            Triple("impulse-inhibition", "Lampo Riflessi • 1 min", "Go / No-Go rapido: attiva il controllo inibitorio."),
            Triple("light-matrix", "Lampo Memoria • 1 min", "Costellazione di Luce: risveglia la memoria spaziale."),
            Triple("social-empathy-lab", "Lampo Empatia • 1 min", "Scenario relazionale reale: affina l'ascolto attivo."),
            Triple("abstract-sequences", "Lampo Logico • 1 min", "Scopri la regola nascosta nella serie simbolica."),
            Triple("dynamic-stroop", "Lampo Focus • 1 min", "Filtro Colore: supera l'interferenza parola-colore.")
        )

        fun saveSnapshotAndRefresh(
            context: Context,
            ringsDone: Int,
            streak: Int,
            speedIndex: Int
        ) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putInt(KEY_RINGS, ringsDone.coerceIn(0, 4))
                .putInt(KEY_STREAK, streak.coerceAtLeast(0))
                .putInt(KEY_SPEED, speedIndex.coerceIn(0, 1000))
                .putString(KEY_DATE, ProgressionCalculator.dateKey())
                .apply()
            requestUpdate(context)
        }

        fun dailySparkForToday(dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)): Triple<String, String, String> {
            return dailyMicroSparks[dayOfYear % dailyMicroSparks.size]
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, AllenaMenteMicroSparkWidget::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            // Rings belong to the day they were recorded on: show 0 on a new day instead of
            // yesterday's "4/4".
            val sameDay = prefs.getString(KEY_DATE, null) == ProgressionCalculator.dateKey()
            val rings = if (sameDay) prefs.getInt(KEY_RINGS, 0) else 0
            val streak = prefs.getInt(KEY_STREAK, 0)
            val (gameId, title, subtitle) = dailySparkForToday()

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_LAUNCH_MICRO_SPARK, true)
                putExtra(EXTRA_MICRO_SPARK_GAME_ID, gameId)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dots = buildString {
                repeat(rings.coerceIn(0, 4)) { append('●') }
                repeat((4 - rings.coerceIn(0, 4)).coerceAtLeast(0)) { append('○') }
            }
            val views = RemoteViews(context.packageName, R.layout.widget_micro_spark).apply {
                setTextViewText(R.id.widget_rings_status, context.getString(R.string.widget_rings_status_fmt, rings, streak))
                setTextViewText(R.id.widget_rings_dots, dots)
                setProgressBar(R.id.widget_rings_progress, 4, rings.coerceIn(0, 4), false)
                setTextViewText(R.id.widget_spark_title, title)
                setTextViewText(R.id.widget_spark_subtitle, subtitle)
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                setOnClickPendingIntent(R.id.widget_play_button, pendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
