package com.example.data.local

import android.content.Context
import com.example.engine.ReminderHelper
import com.example.widget.AllenaMenteMicroSparkWidget

/**
 * Removes every piece of user data kept on the device (favourites, weekly goal, 14-day program,
 * tournament entries, reminder, widget snapshot, offline progress, consent). Used by the
 * "delete all my data" flow, which previously promised local deletion but left these behind.
 * Appearance preferences (theme) are device settings, not personal data, and are kept.
 */
object LocalDataCleaner {
    private val PERSONAL_PREFS = listOf(
        "allenamente_favorites_prefs",
        "allenamente_weekly_goal_prefs",
        "allenamente_guided_programs_prefs",
        "allenamente_weekly_tournament_prefs",
        "allenamente_reminder_prefs",
        "allenamente_widget_prefs",
        "allenamente_session_prefs",
        "allenamente_analytics_prefs",
        LocalProgressStore.PREFS_NAME
    )

    fun clearAll(context: Context) {
        val app = context.applicationContext
        runCatching { ReminderHelper.cancelDailyReminder(app) }
        PERSONAL_PREFS.forEach { name ->
            app.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
        java.io.File(app.cacheDir, "gdpr").deleteRecursively()
        AllenaMenteMicroSparkWidget.requestUpdate(app)
    }
}
