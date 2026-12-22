package com.example.engine

import android.content.Context
import com.example.data.model.GAMES_CATALOG
import com.example.data.model.GameDefinition
import com.example.data.model.gameById
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/**
 * Idea #4: Weekly "Fair Seed" Tournament & Friends/Family Group Challenge engine.
 * Every player worldwide gets the exact same procedural puzzle seed each ISO week (zero pay-to-win),
 * and families/friends can also spin up a private shared group seed code and compare score slips.
 */
data class WeeklyTournamentSpec(
    val weekKey: String,        // e.g. "2026-W48"
    val game: GameDefinition,
    val level: Int,
    val seed: Int,
    val groupCode: String       // e.g. "W48-7K2M"
)

data class TournamentEntry(
    val id: String,
    val playerName: String,
    val score: Int,
    val accuracy: Int,
    val reactionMs: Int,
    val isCurrentUser: Boolean
)

object WeeklyTournamentEngine {
    private const val PREFS_NAME = "allenamente_weekly_tournament_prefs"
    private const val KEY_ENTRIES_PREFIX = "entries_"
    private const val KEY_CUSTOM_GROUP_CODE = "custom_group_code"

    private val tournamentGames = listOf(
        "neural-circuit",
        "raven-matrix",
        "light-matrix",
        "perspective-compass",
        "social-empathy-lab",
        "tone-radar",
        "abstract-sequences",
        "trail-making",
        "digit-span"
    )

    fun currentWeekKey(calendar: Calendar = Calendar.getInstance()): String {
        val year = calendar.get(Calendar.YEAR)
        val week = calendar.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun specForWeek(weekKey: String = currentWeekKey(), customGroupCode: String? = null): WeeklyTournamentSpec {
        val cleanGroup = customGroupCode?.trim()?.uppercase(Locale.US)?.take(12).orEmpty()
        val seedSource = if (cleanGroup.isNotEmpty()) "$weekKey#$cleanGroup" else weekKey
        val baseSeed = Mulberry32.seedFor("weekly-fair-seed-$seedSource", 7)
        val rng = Mulberry32(baseSeed)
        val gameId = tournamentGames[rng.nextInt(tournamentGames.size)]
        val game = GAMES_CATALOG.firstOrNull { it.id == gameId } ?: gameById("neural-circuit")
        val level = rng.nextInt(3, 12)
        val positiveSeed = (baseSeed and 0x7FFFFFFF).coerceAtLeast(1001)
        val code = cleanGroup.ifEmpty {
            val suffix = positiveSeed.toString(36).uppercase(Locale.US).takeLast(4).padStart(4, 'A')
            "${weekKey.substringAfter("-")}-$suffix"
        }
        return WeeklyTournamentSpec(
            weekKey = weekKey,
            game = game,
            level = level,
            seed = positiveSeed,
            groupCode = code
        )
    }

    fun buildScoreSlip(spec: WeeklyTournamentSpec, playerName: String, score: Int, accuracy: Int, reactionMs: Int): String {
        val safeName = playerName.replace("|", " ").trim().take(20).ifBlank { "Giocatore" }
        return "AM-TORNEO|${spec.weekKey}|${spec.groupCode}|$safeName|$score|$accuracy|$reactionMs"
    }

    fun parseScoreSlip(raw: String, expectedWeekKey: String): TournamentEntry? {
        val trimmed = raw.trim()
        val line = trimmed.lines().firstOrNull { it.trim().startsWith("AM-TORNEO|") }?.trim() ?: return null
        val parts = line.split("|")
        if (parts.size < 7) return null
        val week = parts[1].trim()
        if (week != expectedWeekKey) return null
        val name = parts[3].trim().take(24).ifBlank { "Amico" }
        val score = parts[4].toIntOrNull()?.coerceIn(0, 10000) ?: return null
        val acc = parts[5].toIntOrNull()?.coerceIn(0, 100) ?: 80
        val rt = parts[6].toIntOrNull()?.coerceIn(100, 60000) ?: 900
        return TournamentEntry(
            id = "friend_${name.lowercase(Locale.US)}_$score",
            playerName = name,
            score = score,
            accuracy = acc,
            reactionMs = rt,
            isCurrentUser = false
        )
    }

    fun getCustomGroupCode(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_CUSTOM_GROUP_CODE, "").orEmpty()
    }

    fun setCustomGroupCode(context: Context, code: String) {
        val clean = code.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() || it == '-' }.take(12)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_GROUP_CODE, clean).apply()
    }

    fun loadLeaderboard(context: Context, spec: WeeklyTournamentSpec): List<TournamentEntry> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_ENTRIES_PREFIX${spec.weekKey}_${spec.groupCode}"
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TournamentEntry(
                            id = o.optString("id"),
                            playerName = o.optString("name"),
                            score = o.optInt("score"),
                            accuracy = o.optInt("accuracy"),
                            reactionMs = o.optInt("rt"),
                            isCurrentUser = o.optBoolean("me", false)
                        )
                    )
                }
            }.sortedWith(compareByDescending<TournamentEntry> { it.score }.thenByDescending { it.accuracy }.thenBy { it.reactionMs })
        }.getOrDefault(emptyList())
    }

    fun upsertEntry(context: Context, spec: WeeklyTournamentSpec, entry: TournamentEntry): List<TournamentEntry> {
        val current = loadLeaderboard(context, spec).toMutableList()
        val existingIdx = current.indexOfFirst {
            if (entry.isCurrentUser) it.isCurrentUser else it.id == entry.id
        }
        if (existingIdx >= 0) {
            val prev = current[existingIdx]
            if (entry.score >= prev.score) {
                current[existingIdx] = entry
            }
        } else {
            current.add(entry)
        }
        val sorted = current
            .sortedWith(compareByDescending<TournamentEntry> { it.score }.thenByDescending { it.accuracy }.thenBy { it.reactionMs })
            .take(20)
        val arr = JSONArray()
        sorted.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("name", e.playerName)
                    put("score", e.score)
                    put("accuracy", e.accuracy)
                    put("rt", e.reactionMs)
                    put("me", e.isCurrentUser)
                }
            )
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_ENTRIES_PREFIX${spec.weekKey}_${spec.groupCode}"
        prefs.edit().putString(key, arr.toString()).apply()
        return sorted
    }
}
