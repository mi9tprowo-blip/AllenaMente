package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.DailyStat
import com.example.data.model.TrainingSession
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

/**
 * Persists the offline ("senza account") profile, sessions, daily stats and badges on device.
 * Before this store existed everything lived in memory and was lost whenever Android killed the
 * process. Data is stored as compact JSON in a private SharedPreferences file that is included in
 * Android backup (see res/xml/backup_rules.xml).
 */
class LocalProgressStore(context: Context) {

    data class Snapshot(
        val profile: UserProfile?,
        val sessions: List<TrainingSession>,
        val dailyStats: List<DailyStat>,
        val badges: List<UserBadge>
    ) {
        fun hasProgress(): Boolean =
            sessions.isNotEmpty() ||
                dailyStats.isNotEmpty() ||
                badges.isNotEmpty() ||
                (profile != null && (profile.currentStreak > 0 || profile.bestStreak > 0 || profile.lastWorkoutDate != null))
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Snapshot = Snapshot(
        profile = prefs.getString(KEY_PROFILE, null)?.let { runCatching { profileFrom(JSONObject(it)) }.getOrNull() },
        sessions = readArray(KEY_SESSIONS, ::sessionFrom),
        dailyStats = readArray(KEY_DAILY, ::dailyFrom),
        badges = readArray(KEY_BADGES, ::badgeFrom)
    )

    fun saveProfile(profile: UserProfile) {
        prefs.edit().putString(KEY_PROFILE, profileTo(profile).toString()).apply()
    }

    fun saveSessions(sessions: List<TrainingSession>) {
        prefs.edit().putString(KEY_SESSIONS, JSONArray(sessions.take(MAX_SESSIONS).map(::sessionTo)).toString()).apply()
    }

    fun saveDailyStats(stats: List<DailyStat>) {
        prefs.edit().putString(KEY_DAILY, JSONArray(stats.take(MAX_DAYS).map(::dailyTo)).toString()).apply()
    }

    fun saveBadges(badges: List<UserBadge>) {
        prefs.edit().putString(KEY_BADGES, JSONArray(badges.map(::badgeTo)).toString()).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun <T> readArray(key: String, parse: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> runCatching { parse(arr.getJSONObject(i)) }.getOrNull() }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val PREFS_NAME = "allenamente_local_progress_prefs"
        private const val KEY_PROFILE = "profile"
        private const val KEY_SESSIONS = "sessions"
        private const val KEY_DAILY = "daily_stats"
        private const val KEY_BADGES = "badges"
        private const val MAX_SESSIONS = 200
        private const val MAX_DAYS = 120

        private fun Timestamp?.toMs(): Long = this?.toDate()?.time ?: 0L
        private fun Long.toTs(): Timestamp? = if (this <= 0L) null else Timestamp(Date(this))
        private fun JSONObject.optNullableString(key: String): String? =
            if (isNull(key) || !has(key)) null else optString(key)

        fun profileTo(p: UserProfile): JSONObject = JSONObject().apply {
            put("id", p.id); put("userId", p.userId); put("displayName", p.displayName)
            put("ageCohort", p.ageCohort); put("termsAccepted", p.termsAccepted)
            put("calibrationCompleted", p.calibrationCompleted); put("selectedTheme", p.selectedTheme)
            put("selectedMascot", p.selectedMascot); put("soundEnabled", p.soundEnabled)
            put("zenFlowMode", p.zenFlowMode); put("reminderEnabled", p.reminderEnabled)
            put("reminderHour", p.reminderHour); put("reminderMinute", p.reminderMinute)
            put("currentStreak", p.currentStreak); put("bestStreak", p.bestStreak)
            put("streakFreezesAvailable", p.streakFreezesAvailable)
            put("lastWorkoutDate", p.lastWorkoutDate ?: JSONObject.NULL)
            put("lastFreezeUsedDate", p.lastFreezeUsedDate ?: JSONObject.NULL)
            put("lastFreezeRefillMonth", p.lastFreezeRefillMonth ?: JSONObject.NULL)
            put("logicScore", p.logicScore); put("memoryScore", p.memoryScore)
            put("reflexScore", p.reflexScore); put("empathyScore", p.empathyScore)
            put("speedIndex", p.speedIndex)
            put("unlockedLevels", JSONObject(p.unlockedLevels as Map<*, *>))
            put("createdAt", p.createdAt.toMs())
        }

        fun profileFrom(o: JSONObject): UserProfile {
            val levelsJson = o.optJSONObject("unlockedLevels")
            val levels = buildMap {
                levelsJson?.keys()?.forEach { k -> put(k, levelsJson.optLong(k, 1L)) }
            }
            val d = UserProfile()
            return UserProfile(
                id = o.optString("id"), userId = o.optString("userId"),
                displayName = o.optString("displayName", d.displayName),
                ageCohort = o.optString("ageCohort", d.ageCohort),
                termsAccepted = o.optBoolean("termsAccepted", true),
                calibrationCompleted = o.optBoolean("calibrationCompleted", false),
                selectedTheme = o.optString("selectedTheme", d.selectedTheme),
                selectedMascot = o.optString("selectedMascot", d.selectedMascot),
                soundEnabled = o.optBoolean("soundEnabled", true),
                zenFlowMode = o.optBoolean("zenFlowMode", false),
                reminderEnabled = o.optBoolean("reminderEnabled", false),
                reminderHour = o.optInt("reminderHour", 9), reminderMinute = o.optInt("reminderMinute", 0),
                currentStreak = o.optInt("currentStreak", 0), bestStreak = o.optInt("bestStreak", 0),
                streakFreezesAvailable = o.optInt("streakFreezesAvailable", 1),
                lastWorkoutDate = o.optNullableString("lastWorkoutDate"),
                lastFreezeUsedDate = o.optNullableString("lastFreezeUsedDate"),
                lastFreezeRefillMonth = o.optNullableString("lastFreezeRefillMonth"),
                logicScore = o.optInt("logicScore", 50), memoryScore = o.optInt("memoryScore", 50),
                reflexScore = o.optInt("reflexScore", 50), empathyScore = o.optInt("empathyScore", 50),
                speedIndex = o.optInt("speedIndex", 500),
                unlockedLevels = levels,
                createdAt = o.optLong("createdAt", 0L).toTs()
            )
        }

        fun sessionTo(s: TrainingSession): JSONObject = JSONObject().apply {
            put("id", s.id); put("gameId", s.gameId); put("pillar", s.pillar); put("level", s.level)
            put("score", s.score); put("accuracyPercent", s.accuracyPercent); put("avgReactionMs", s.avgReactionMs)
            put("durationSec", s.durationSec); put("zenModeUsed", s.zenModeUsed)
            put("duelSeed", s.duelSeed ?: JSONObject.NULL); put("dateKey", s.dateKey)
            put("createdAt", s.createdAt.toMs())
        }

        fun sessionFrom(o: JSONObject): TrainingSession = TrainingSession(
            id = o.optString("id"), gameId = o.optString("gameId"), pillar = o.optString("pillar"),
            level = o.optInt("level", 1), score = o.optInt("score"), accuracyPercent = o.optInt("accuracyPercent"),
            avgReactionMs = o.optInt("avgReactionMs"), durationSec = o.optInt("durationSec"),
            zenModeUsed = o.optBoolean("zenModeUsed"),
            duelSeed = if (o.isNull("duelSeed")) null else o.optInt("duelSeed"),
            dateKey = o.optString("dateKey"), createdAt = o.optLong("createdAt").toTs()
        )

        fun dailyTo(d: DailyStat): JSONObject = JSONObject().apply {
            put("dateKey", d.dateKey); put("sessionsCount", d.sessionsCount); put("totalScore", d.totalScore)
            put("logic", d.logicCompleted); put("memory", d.memoryCompleted)
            put("reflex", d.reflexCompleted); put("empathy", d.empathyCompleted)
            put("avgAccuracy", d.avgAccuracy); put("createdAt", d.createdAt.toMs()); put("updatedAt", d.updatedAt.toMs())
        }

        fun dailyFrom(o: JSONObject): DailyStat {
            val key = o.optString("dateKey")
            return DailyStat(
                id = key, dateKey = key, sessionsCount = o.optInt("sessionsCount"), totalScore = o.optInt("totalScore"),
                logicCompleted = o.optBoolean("logic"), memoryCompleted = o.optBoolean("memory"),
                reflexCompleted = o.optBoolean("reflex"), empathyCompleted = o.optBoolean("empathy"),
                avgAccuracy = o.optInt("avgAccuracy"), createdAt = o.optLong("createdAt").toTs(),
                updatedAt = o.optLong("updatedAt").toTs()
            )
        }

        fun badgeTo(b: UserBadge): JSONObject = JSONObject().apply {
            put("badgeId", b.badgeId); put("titleIt", b.titleIt); put("tier", b.tier)
            put("category", b.category); put("milestoneValue", b.milestoneValue); put("unlockedAt", b.unlockedAt.toMs())
        }

        fun badgeFrom(o: JSONObject): UserBadge {
            val id = o.optString("badgeId")
            return UserBadge(
                id = id, badgeId = id, titleIt = o.optString("titleIt"), tier = o.optString("tier"),
                category = o.optString("category"), milestoneValue = o.optInt("milestoneValue"),
                unlockedAt = o.optLong("unlockedAt").toTs()
            )
        }

        /**
         * Parses a JSON backup previously produced by buildOfflineExportJson.
         * Returns null if the file is not valid JSON or not an AllenaMente backup.
         */
        fun parseOfflineBackupJson(rawJson: String): Snapshot? {
            if (rawJson.isBlank() || rawJson.length > 2_000_000) return null
            return runCatching {
                val root = JSONObject(rawJson)
                if (root.optString("app") != "AllenaMente") return@runCatching null
                val profile = root.optJSONObject("profile")?.let { profileFrom(it) }
                val sessions = root.optJSONArray("sessions")?.let { arr ->
                    (0 until arr.length()).mapNotNull { i ->
                        arr.optJSONObject(i)?.let { runCatching { sessionFrom(it) }.getOrNull() }
                    }.take(MAX_SESSIONS)
                }.orEmpty()
                val dailyStats = root.optJSONArray("dailyStats")?.let { arr ->
                    (0 until arr.length()).mapNotNull { i ->
                        arr.optJSONObject(i)?.let { runCatching { dailyFrom(it) }.getOrNull() }
                    }.take(MAX_DAYS)
                }.orEmpty()
                val badges = root.optJSONArray("badges")?.let { arr ->
                    (0 until arr.length()).mapNotNull { i ->
                        arr.optJSONObject(i)?.let { runCatching { badgeFrom(it) }.getOrNull() }
                    }
                }.orEmpty()
                Snapshot(profile = profile, sessions = sessions, dailyStats = dailyStats, badges = badges)
            }.getOrNull()
        }
    }
}
