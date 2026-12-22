package com.example

import com.example.data.firebase.AllenaMenteRepository
import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.GAMES_CATALOG
import com.example.data.model.SessionResult
import com.example.data.model.TrainingSession
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import com.example.engine.DuelLinkCodec
import com.example.viewmodel.AllenaMenteViewModel
import com.google.firebase.Timestamp
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QualityAndIntegrityTest {

    @Test
    fun `offline GDPR export includes profile, sessions, dailyStats, badges, and UTC timestamp`() {
        val now = Date(1767225600_000L) // 2026-01-01T00:00:00Z
        val profile = UserProfile(
            id = "offline",
            userId = "offline",
            displayName = "Marco",
            ageCohort = "35-44",
            currentStreak = 4,
            bestStreak = 7,
            logicScore = 68,
            memoryScore = 62,
            reflexScore = 71,
            empathyScore = 59,
            speedIndex = 640,
            unlockedLevels = mapOf("raven-matrix" to 3L)
        )
        val sessions = listOf(
            TrainingSession(
                id = "s1",
                gameId = "raven-matrix",
                pillar = CognitivePillar.LOGIC.name,
                level = 2,
                score = 780,
                accuracyPercent = 88,
                avgReactionMs = 620,
                durationSec = 45,
                zenModeUsed = false,
                duelSeed = null,
                dateKey = "2026-01-01",
                createdAt = Timestamp(now)
            )
        )
        val dailyStats = listOf(
            DailyStat(
                id = "2026-01-01",
                dateKey = "2026-01-01",
                sessionsCount = 1,
                totalScore = 780,
                logicCompleted = true,
                avgAccuracy = 88
            )
        )
        val badges = listOf(
            UserBadge(
                id = "first_session",
                badgeId = "first_session",
                titleIt = "Primo Passo",
                tier = "BRONZE",
                category = "EXPLORER",
                milestoneValue = 1
            )
        )

        val raw = AllenaMenteViewModel.buildOfflineExportJson(profile, sessions, dailyStats, badges, now)
        val root = JSONObject(raw)

        assertEquals("AllenaMente", root.getString("app"))
        assertEquals("offline_locale", root.getString("mode"))
        assertEquals("2026-01-01T00:00:00Z", root.getString("exportedAt"))
        assertEquals("Marco", root.getString("displayName"))
        assertEquals(640, root.getInt("speedIndex"))

        val profileJson = root.getJSONObject("profile")
        assertEquals(4, profileJson.getInt("currentStreak"))
        assertEquals(7, profileJson.getInt("bestStreak"))
        assertEquals(3L, profileJson.getJSONObject("unlockedLevels").getLong("raven-matrix"))

        assertEquals(1, root.getInt("sessionsCount"))
        assertEquals(1, root.getJSONArray("sessions").length())
        assertEquals(1, root.getInt("dailyStatsCount"))
        assertEquals(1, root.getJSONArray("dailyStats").length())
        assertEquals(1, root.getInt("badgesCount"))
        assertEquals(1, root.getJSONArray("badges").length())
    }

    @Test
    fun `catalog contains 18 unique games with end-user-friendly descriptions`() {
        assertEquals(18, GAMES_CATALOG.size)
        assertEquals(GAMES_CATALOG.size, GAMES_CATALOG.map { it.id }.toSet().size)

        GAMES_CATALOG.forEach { game ->
            assertTrue("Empty title for ${game.id}", game.titleIt.isNotBlank())
            assertTrue("Empty shortDesc for ${game.id}", game.shortDescIt.isNotBlank())
            assertTrue("Empty microTutorial for ${game.id}", game.microTutorialIt.isNotBlank())
            assertFalse("Technical BFS jargon leaked in ${game.id}", game.shortDescIt.contains("BFS", ignoreCase = true))
            assertFalse("Technical Director Task jargon leaked in ${game.id}", game.shortDescIt.contains("Director Task", ignoreCase = true))
        }
    }

    @Test
    fun `formatUtcIso always renders UTC ISO-8601 timestamp`() {
        val epoch = Date(0L)
        assertEquals("1970-01-01T00:00:00Z", AllenaMenteRepository.formatUtcIso(epoch))
    }

    @Test
    fun `SessionResult defaults duelSeed to null for non-competitive sessions`() {
        val result = SessionResult(
            gameId = "quick-math",
            pillar = CognitivePillar.LOGIC,
            level = 1,
            score = 500,
            accuracyPercent = 80,
            avgReactionMs = 600,
            durationSec = 30,
            zenModeUsed = false
        )
        assertNull(result.duelSeed)
    }

    @Test
    fun `DuelLinkCodec preserves open challenge score zero`() {
        val uri = DuelLinkCodec.buildDuelUri(
            gameId = "raven-matrix",
            level = 2,
            seed = 12345,
            challengerName = "Giulia",
            score = 0,
            reactionMs = 0,
            accuracy = 0
        )
        val parsed = DuelLinkCodec.parseUri(android.net.Uri.parse(uri))
        assertEquals("raven-matrix", parsed?.gameId)
        assertEquals(2, parsed?.level)
        assertEquals(12345, parsed?.seed)
        assertEquals(0, parsed?.challengerScore)
    }

    @Test
    fun `ScoreNormalizer covers every catalog game and maps bounds to 0-1000`() {
        val catalogIds = GAMES_CATALOG.map { it.id }.toSet()
        assertEquals(catalogIds, com.example.engine.ScoreNormalizer.supportedGameIds())

        GAMES_CATALOG.forEach { game ->
            val range = com.example.engine.ScoreNormalizer.rangeFor(game.id)
            assertEquals("Min raw for ${game.id}", 0, com.example.engine.ScoreNormalizer.normalize(game.id, range.minRaw))
            assertEquals("Max raw for ${game.id}", 1000, com.example.engine.ScoreNormalizer.normalize(game.id, range.maxRaw))
            assertEquals("Above max clamped for ${game.id}", 1000, com.example.engine.ScoreNormalizer.normalize(game.id, range.maxRaw + 500))
            val mid = (range.minRaw + range.maxRaw) / 2
            val normMid = com.example.engine.ScoreNormalizer.normalize(game.id, mid)
            assertTrue("Midpoint for ${game.id} should be near 500, got $normMid", normMid in 490..510)
        }
        assertEquals(0, com.example.engine.ScoreNormalizer.normalize("raven-matrix", 0))
    }

    @Test
    fun `LocalProgressStore snapshot detects progress for cloud import`() {
        val empty = com.example.data.local.LocalProgressStore.Snapshot(
            profile = UserProfile(currentStreak = 0, bestStreak = 0, lastWorkoutDate = null),
            sessions = emptyList(),
            dailyStats = emptyList(),
            badges = emptyList()
        )
        assertFalse(empty.hasProgress())

        val withStreak = empty.copy(profile = UserProfile(currentStreak = 2, bestStreak = 2, lastWorkoutDate = "2026-12-20"))
        assertTrue(withStreak.hasProgress())

        val withSession = empty.copy(sessions = listOf(TrainingSession(id = "s1", gameId = "quick-math")))
        assertTrue(withSession.hasProgress())
    }

    @Test
    fun `computeNextSundayDelayMs targets upcoming Sunday or next week if past time`() {
        val oneHourMs = 60L * 60L * 1000L
        val oneDayMs = 24L * oneHourMs

        // Wednesday 12:00 -> upcoming Sunday 18:00 (4 days + 6 hours)
        val wednesday = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 23, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertEquals(4 * oneDayMs + 6 * oneHourMs, com.example.engine.ReminderHelper.computeNextSundayDelayMs(18, 0, wednesday))

        // Sunday 10:00 -> same Sunday 18:00 (8 hours)
        val sundayMorning = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 20, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertEquals(8 * oneHourMs, com.example.engine.ReminderHelper.computeNextSundayDelayMs(18, 0, sundayMorning))

        // Sunday 19:00 -> next Sunday 18:00 (6 days + 23 hours)
        val sundayEvening = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 20, 19, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertEquals(6 * oneDayMs + 23 * oneHourMs, com.example.engine.ReminderHelper.computeNextSundayDelayMs(18, 0, sundayEvening))
    }

    @Test
    fun `GlobalThemeState defaults useDynamicColor to false and toggles cleanly`() {
        val initial = com.example.ui.theme.GlobalThemeState()
        assertFalse(initial.useDynamicColor)

        val enabled = initial.copy(useDynamicColor = true)
        assertTrue(enabled.useDynamicColor)
    }

    @Test
    fun `GlobalThemeManager setAppTheme atomically disables useDynamicColor`() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = com.example.ui.theme.GlobalThemeManager(ctx)
        manager.setUseDynamicColor(true)
        assertTrue(manager.state.value.useDynamicColor)

        manager.setAppTheme(com.example.data.model.AppTheme.OBSIDIAN_DARK)
        assertFalse(manager.state.value.useDynamicColor)
        assertEquals(com.example.data.model.AppTheme.OBSIDIAN_DARK, manager.state.value.appTheme)
    }

    @Test
    fun `parseOfflineBackupJson round-trips exported snapshot and rejects invalid JSON`() {
        val profile = UserProfile(
            id = "offline",
            userId = "offline",
            displayName = "Matteo",
            currentStreak = 5,
            bestStreak = 9,
            speedIndex = 710,
            unlockedLevels = mapOf("tone-radar" to 2L)
        )
        val sessions = listOf(
            TrainingSession(
                id = "s10",
                gameId = "tone-radar",
                pillar = CognitivePillar.EMPATHY.name,
                level = 1,
                score = 880,
                accuracyPercent = 100,
                avgReactionMs = 4200,
                durationSec = 35,
                dateKey = "2026-12-22"
            )
        )
        val dailyStats = listOf(
            DailyStat(id = "2026-12-22", dateKey = "2026-12-22", sessionsCount = 1, totalScore = 880, empathyCompleted = true, avgAccuracy = 100)
        )
        val badges = listOf(
            UserBadge(id = "b1", badgeId = "b1", titleIt = "Empatico", tier = "SILVER", category = "EMPATHY", milestoneValue = 1)
        )
        val exported = AllenaMenteViewModel.buildOfflineExportJson(profile, sessions, dailyStats, badges)
        val parsed = com.example.data.local.LocalProgressStore.parseOfflineBackupJson(exported)

        assertEquals("Matteo", parsed?.profile?.displayName)
        assertEquals(5, parsed?.profile?.currentStreak)
        assertEquals(2L, parsed?.profile?.unlockedLevels?.get("tone-radar"))
        assertEquals(1, parsed?.sessions?.size)
        assertEquals(1, parsed?.dailyStats?.size)
        assertEquals(1, parsed?.badges?.size)

        assertNull(com.example.data.local.LocalProgressStore.parseOfflineBackupJson("not json"))
        assertNull(com.example.data.local.LocalProgressStore.parseOfflineBackupJson("""{"app":"OtherApp"}"""))
    }

    @Test
    fun computeNextWeeklyDelayMs_customFridayDay() {
        val now = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 23, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val delayMs = com.example.engine.ReminderHelper.computeNextWeeklyDelayMs(
            dayOfWeek = java.util.Calendar.FRIDAY,
            hour = 9,
            minute = 0,
            now = now
        )
        // Wednesday 10:00 -> Friday 09:00 is 47 hours
        val expectedMs = 47L * 60L * 60L * 1000L
        assertEquals(expectedMs, delayMs)
    }

    @Test
    fun weeklyStoryEngine_englishLocalization() {
        val profile = UserProfile(displayName = "Alex", currentStreak = 6, logicScore = 70, empathyScore = 40)
        val sessions = listOf(
            TrainingSession(
                id = "en1",
                gameId = "tone-radar",
                pillar = CognitivePillar.EMPATHY.name,
                level = 1,
                score = 880,
                accuracyPercent = 90,
                avgReactionMs = 2000,
                durationSec = 40,
                dateKey = "2026-12-22"
            )
        )
        val daily = listOf(
            DailyStat(id = "2026-12-22", dateKey = "2026-12-22", sessionsCount = 1, totalScore = 880, empathyCompleted = true, avgAccuracy = 90)
        )
        val story = com.example.engine.WeeklyStoryEngine.generate(
            profile = profile,
            sessions = sessions,
            dailyStats = daily,
            balanceIndex = 75,
            isEnglish = true
        )
        assertTrue(story.headlineIt.contains("accuracy") || story.headlineIt.contains("streak"))
        assertTrue(story.narrativeIt.contains("Over the past few days"))
        assertTrue(story.narrativeIt.contains("Next week"))
    }
}
