package com.example

import com.example.data.firebase.AiCoachService
import com.example.data.firebase.AnalyticsSanitizer
import com.example.data.firebase.GoogleSignInHelper
import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.GAMES_CATALOG
import com.example.data.model.TrainingSession
import com.example.data.model.UserProfile
import com.example.engine.CalendarDayStatus
import com.example.engine.CircuitGenerator
import com.example.engine.CognitiveBalanceEngine
import com.example.engine.EnergyCheckIn
import com.example.engine.GuidedProgramType
import com.example.engine.HabitAndAchievementsEngine
import com.example.engine.Mulberry32
import com.example.engine.PipeKind
import com.example.engine.PracticalGamesEngine
import com.example.engine.ReminderHelper
import com.example.engine.SocialScenarioEngine
import com.example.engine.WeeklyStoryEngine
import com.example.engine.WeeklyTournamentEngine
import com.example.ui.theme.GenerationalPreset
import com.example.ui.theme.GlobalThemeState
import com.example.ui.theme.ThemeMode
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AllenaMenteEngineTest {

    @Test
    fun `Mulberry32 produces identical sequence for identical seed`() {
        val seed = Mulberry32.seedFor("neural-circuit", 12)
        val a = Mulberry32(seed)
        val b = Mulberry32(seed)
        repeat(20) {
            assertEquals(a.nextInt(1000), b.nextInt(1000))
        }
    }

    @Test
    fun `Mulberry32 produces different seeds across games and levels`() {
        val s1 = Mulberry32.seedFor("neural-circuit", 1)
        val s2 = Mulberry32.seedFor("neural-circuit", 2)
        val s3 = Mulberry32.seedFor("perspective-compass", 1)
        assertNotEquals(s1, s2)
        assertNotEquals(s1, s3)
    }

    @Test
    fun `CircuitGenerator generates valid grid with source and targets across levels`() {
        for (level in listOf(1, 20, 60)) {
            val puzzle = CircuitGenerator.generate(level, Mulberry32.seedFor("neural-circuit", level))
            assertEquals(puzzle.size * puzzle.size, puzzle.nodes.size)
            assertEquals(1, puzzle.nodes.count { it.kind == PipeKind.SOURCE })
            assertTrue(puzzle.nodes.count { it.kind == PipeKind.TARGET } >= 1)
        }
    }

    @Test
    fun `sanitizeCoachText strips markdown, emojis, and clinical phrases`() {
        val dirty = "### **Ottimo lavoro!** 🚀 La tua età neurale e diagnosi clinica sono *perfette* 🧠"
        val clean = AiCoachService.sanitizeCoachText(dirty)
        assertFalse(clean.contains("*"))
        assertFalse(clean.contains("#"))
        assertFalse(clean.contains("🚀"))
        assertFalse(clean.contains("🧠"))
        assertFalse(clean.lowercase().contains("età neurale"))
        assertFalse(clean.lowercase().contains("diagnosi"))
        assertTrue(clean.contains("Indice di Velocità"))
    }

    @Test
    fun `computeContextHash is deterministic and changes when session or score updates`() {
        val baseProfile = UserProfile(userId = "u1", logicScore = 60, memoryScore = 55, reflexScore = 50, empathyScore = 65)
        val h1 = AiCoachService.computeContextHash(baseProfile, emptyList())
        val h2 = AiCoachService.computeContextHash(baseProfile, emptyList())
        assertEquals(h1, h2)
        assertEquals(64, h1.length) // SHA-256 hex length

        val updatedProfile = baseProfile.copy(logicScore = 72)
        val h3 = AiCoachService.computeContextHash(updatedProfile, emptyList())
        assertNotEquals(h1, h3)
    }

    @Test
    fun `CognitiveBalanceEngine returns 100 balance for uniform pillars and lower for skewed pillars`() {
        val uniform = UserProfile(logicScore = 70, memoryScore = 70, reflexScore = 70, empathyScore = 70)
        val skewed = UserProfile(logicScore = 95, memoryScore = 30, reflexScore = 90, empathyScore = 25)

        val uniformInsight = CognitiveBalanceEngine.evaluate(uniform, emptyList(), null, "2026-11-26")
        val skewedInsight = CognitiveBalanceEngine.evaluate(skewed, emptyList(), null, "2026-11-26")

        assertEquals(100, uniformInsight.balanceIndex)
        assertTrue(skewedInsight.balanceIndex < 60)
        assertEquals(CognitivePillar.EMPATHY, skewedInsight.focusPillar)
        assertNull(uniformInsight.restingPillar)
    }

    @Test
    fun `CognitiveBalanceEngine detects pillar fatigue after 3 daily sessions and rotates recommendation`() {
        val profile = UserProfile(logicScore = 40, memoryScore = 60, reflexScore = 70, empathyScore = 80)
        val today = "2026-11-26"
        val sessions = List(3) {
            TrainingSession(
                id = "s$it",
                gameId = "neural-circuit",
                pillar = CognitivePillar.LOGIC.name,
                dateKey = today
            )
        }
        val insight = CognitiveBalanceEngine.evaluate(profile, sessions, null, today)
        assertEquals(CognitivePillar.LOGIC, insight.restingPillar)
        assertNotEquals(CognitivePillar.LOGIC, insight.focusPillar)
        assertNotEquals("neural-circuit", insight.recommendedGame.id)
    }

    @Test
    fun `CognitiveBalanceEngine offline verdict references valid catalog game`() {
        val profile = UserProfile(displayName = "Alex", currentStreak = 4, logicScore = 80, memoryScore = 45, reflexScore = 70, empathyScore = 65)
        val verdict = CognitiveBalanceEngine.buildOfflineVerdict(profile, emptyList(), "2026-11-26")
        val catalogIds = GAMES_CATALOG.map { it.id }.toSet()
        assertTrue(verdict.recommendedGameId in catalogIds)
        assertEquals("Memoria", verdict.focusPillar)
        assertEquals("Logica", verdict.strongestPillar)
    }

    @Test
    fun `CognitiveBalanceEngine prioritizes uncompleted daily ring`() {
        val profile = UserProfile(logicScore = 85, memoryScore = 85, reflexScore = 85, empathyScore = 85)
        val todayStat = DailyStat(
            dateKey = "2026-11-26",
            logicCompleted = true,
            memoryCompleted = true,
            reflexCompleted = true,
            empathyCompleted = false
        )
        val insight = CognitiveBalanceEngine.evaluate(profile, emptyList(), todayStat, "2026-11-26")
        assertEquals(CognitivePillar.EMPATHY, insight.focusPillar)
    }

    @Test
    fun `AnalyticsSanitizer enforces Firebase Analytics name and length limits`() {
        assertEquals("neural_circuit", AnalyticsSanitizer.sanitizeName("Neural-Circuit!"))
        assertEquals("ev_123_test", AnalyticsSanitizer.sanitizeName("123-Test"))
        val longName = AnalyticsSanitizer.sanitizeName("a".repeat(60))
        assertEquals(40, longName.length)

        val longProp = AnalyticsSanitizer.sanitizeUserPropertyValue("x".repeat(60))
        assertEquals(36, longProp.length)

        val longParam = AnalyticsSanitizer.sanitizeParamValue("y".repeat(140))
        assertEquals(100, longParam.length)
    }

    @Test
    fun `GoogleSignInHelper validates web client IDs and rejects placeholders`() {
        assertFalse(GoogleSignInHelper.isValidWebClientId(null))
        assertFalse(GoogleSignInHelper.isValidWebClientId(""))
        assertFalse(GoogleSignInHelper.isValidWebClientId("short-id"))
        assertFalse(GoogleSignInHelper.isValidWebClientId("PLACEHOLDER_CI_WEB_CLIENT_ID"))
        assertTrue(GoogleSignInHelper.isValidWebClientId("123456789012-abcdefghijklmnopqrstuvwxyz"))
    }

    @Test
    fun `GlobalThemeState resolves Light, Dark, and System modes accurately`() {
        val light = GlobalThemeState(themeMode = ThemeMode.LIGHT)
        val dark = GlobalThemeState(themeMode = ThemeMode.DARK)
        val system = GlobalThemeState(themeMode = ThemeMode.SYSTEM)

        assertFalse(light.resolveDark(systemInDarkTheme = true))
        assertFalse(light.resolveDark(systemInDarkTheme = false))
        assertTrue(dark.resolveDark(systemInDarkTheme = false))
        assertTrue(dark.resolveDark(systemInDarkTheme = true))
        assertTrue(system.resolveDark(systemInDarkTheme = true))
        assertFalse(system.resolveDark(systemInDarkTheme = false))
        assertTrue(GenerationalPreset.SENIOR.fontScale > 1.1f)
        assertTrue(GenerationalPreset.SENIOR.preferZenDefault)
    }

    @Test
    fun `SocialScenarioEngine produces deterministic valid scenarios and options`() {
        val a = SocialScenarioEngine.selectRoundScenarios(level = 3, seed = 4242, count = 4)
        val b = SocialScenarioEngine.selectRoundScenarios(level = 3, seed = 4242, count = 4)
        assertEquals(4, a.size)
        assertEquals(a.map { it.id }, b.map { it.id })
        assertEquals(a.map { it.bestIndex }, b.map { it.bestIndex })
        a.forEach { scenario ->
            assertEquals(4, scenario.options.size)
            assertTrue(scenario.bestIndex in 0 until 4)
            assertEquals(100, scenario.options[scenario.bestIndex].score)
        }
        assertTrue(GAMES_CATALOG.any { it.id == "social-empathy-lab" })
    }

    @Test
    fun `EnergyCheckIn maps hours and evening auto-Zen ritual`() {
        val catalogIds = GAMES_CATALOG.map { it.id }.toSet()
        assertEquals(EnergyCheckIn.MORNING_FRESH, EnergyCheckIn.suggestedForHour(8))
        assertEquals(EnergyCheckIn.WORK_BREAK, EnergyCheckIn.suggestedForHour(13))
        assertEquals(EnergyCheckIn.PRE_STUDY, EnergyCheckIn.suggestedForHour(17))
        assertEquals(EnergyCheckIn.EVENING_TIRED, EnergyCheckIn.suggestedForHour(22))
        assertTrue(EnergyCheckIn.EVENING_TIRED.preferZen)
        EnergyCheckIn.entries.forEach { ritual ->
            val ids = ritual.circuitGameIds()
            assertEquals(ritual.stageCount, ids.size)
            assertTrue(ids.all { it in catalogIds })
        }
    }

    @Test
    fun `WeeklyTournamentEngine creates deterministic fair seed and round-trips score slips`() {
        val specA = WeeklyTournamentEngine.specForWeek("2026-W48")
        val specB = WeeklyTournamentEngine.specForWeek("2026-W48")
        val specGroup = WeeklyTournamentEngine.specForWeek("2026-W48", customGroupCode = "FAMIGLIA")
        assertEquals(specA.seed, specB.seed)
        assertEquals(specA.game.id, specB.game.id)
        assertNotEquals(specA.seed, specGroup.seed)

        val slip = WeeklyTournamentEngine.buildScoreSlip(specA, "Marco", 740, 92, 620)
        val parsed = WeeklyTournamentEngine.parseScoreSlip(slip, expectedWeekKey = "2026-W48")
        assertNotNull(parsed)
        assertEquals("Marco", parsed?.playerName)
        assertEquals(740, parsed?.score)
        assertEquals(92, parsed?.accuracy)
        assertEquals(620, parsed?.reactionMs)
        assertNull(WeeklyTournamentEngine.parseScoreSlip(slip, expectedWeekKey = "2026-W49"))
    }

    @Test
    fun `WeeklyStoryEngine generates empty and populated narratives safely`() {
        val profile = UserProfile(logicScore = 80, memoryScore = 60, reflexScore = 70, empathyScore = 50, currentStreak = 5)
        val emptyStory = WeeklyStoryEngine.generate(profile, emptyList(), emptyList(), 75)
        assertEquals(0, emptyStory.sessionsThisWeek)
        assertEquals("Empatia", emptyStory.blindSpotPillarIt)

        val sessions = listOf(
            TrainingSession(id = "1", gameId = "social-empathy-lab", pillar = CognitivePillar.EMPATHY.name, score = 600, accuracyPercent = 92, dateKey = "2026-11-28"),
            TrainingSession(id = "2", gameId = "neural-circuit", pillar = CognitivePillar.LOGIC.name, score = 550, accuracyPercent = 88, dateKey = "2026-11-28")
        )
        val populatedStory = WeeklyStoryEngine.generate(profile, sessions, listOf(DailyStat(dateKey = "2026-11-28")), 82)
        assertEquals(2, populatedStory.sessionsThisWeek)
        assertEquals(90, populatedStory.avgAccuracyThisWeek)
        assertTrue(populatedStory.narrativeIt.contains("90%"))
    }

    @Test
    fun `GuidedProgramType schedules 14 valid catalog games per program`() {
        val catalogIds = GAMES_CATALOG.map { it.id }.toSet()
        GuidedProgramType.entries.forEach { program ->
            assertEquals(14, program.scheduleGameIds.size)
            assertTrue(program.scheduleGameIds.all { it in catalogIds })
        }
    }

    @Test
    fun `CognitiveBalanceEngine flags recovery break on low accuracy streak`() {
        val profile = UserProfile(logicScore = 70, memoryScore = 70, reflexScore = 70, empathyScore = 70)
        val today = "2026-11-28"
        val tiredSessions = listOf(
            TrainingSession(id = "a", gameId = "raven-matrix", pillar = CognitivePillar.LOGIC.name, accuracyPercent = 50, dateKey = today),
            TrainingSession(id = "b", gameId = "digit-span", pillar = CognitivePillar.MEMORY.name, accuracyPercent = 55, dateKey = today)
        )
        val insight = CognitiveBalanceEngine.evaluate(profile, tiredSessions, null, today)
        assertTrue(insight.needsRecoveryBreak)
    }

    @Test
    fun `ReminderHelper computes accurate initial delay for same-day and next-day schedules`() {
        val morning = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 29, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Same day 09:30 -> 90 minutes = 5_400_000 ms
        val sameDayDelay = ReminderHelper.computeInitialDelayMs(9, 30, morning)
        assertEquals(90L * 60L * 1000L, sameDayDelay)

        // Past time 07:00 -> rolls to next day (23 hours)
        val nextDayDelay = ReminderHelper.computeInitialDelayMs(7, 0, morning)
        assertEquals(23L * 60L * 60L * 1000L, nextDayDelay)
    }

    @Test
    fun `HabitAndAchievementsEngine evaluates weekly goal, monthly calendar, and 12 badges`() {
        val refCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 26, 12, 0, 0) // Thursday
        }
        val dailyStats = listOf(
            DailyStat(dateKey = "2026-11-23", sessionsCount = 2, logicCompleted = true, memoryCompleted = true, reflexCompleted = true, empathyCompleted = true),
            DailyStat(dateKey = "2026-11-24", sessionsCount = 1, logicCompleted = true),
            DailyStat(dateKey = "2026-11-26", sessionsCount = 1, empathyCompleted = true)
        )
        val weekly3 = HabitAndAchievementsEngine.evaluateWeeklyGoal(dailyStats, targetDays = 3, todayCalendar = refCal)
        assertEquals(3, weekly3.activeDaysThisWeek)
        assertTrue(weekly3.goalReached)

        val weekly5 = HabitAndAchievementsEngine.evaluateWeeklyGoal(dailyStats, targetDays = 5, todayCalendar = refCal)
        assertFalse(weekly5.goalReached)

        val calendar = HabitAndAchievementsEngine.buildMonthlyCalendar(
            dailyStats = dailyStats,
            lastFreezeUsedDate = "2026-11-25",
            referenceCalendar = refCal
        )
        assertEquals(0, calendar.cells.size % 7)
        assertEquals(3, calendar.activeDaysCount)
        assertEquals(1, calendar.perfectDaysCount)
        assertTrue(calendar.cells.any { it.dateKey == "2026-11-23" && it.status == CalendarDayStatus.PERFECT })
        assertTrue(calendar.cells.any { it.dateKey == "2026-11-25" && it.status == CalendarDayStatus.FREEZE })

        val profile = UserProfile(bestStreak = 7, speedIndex = 780, unlockedLevels = mapOf("quick-math" to 5L))
        val sessions = listOf(
            TrainingSession(id = "1", gameId = "quick-math", pillar = CognitivePillar.LOGIC.name, accuracyPercent = 100, zenModeUsed = true),
            TrainingSession(id = "2", gameId = "verbal-compass", pillar = CognitivePillar.MEMORY.name, accuracyPercent = 90, zenModeUsed = true),
            TrainingSession(id = "3", gameId = "social-empathy-lab", pillar = CognitivePillar.EMPATHY.name, accuracyPercent = 95, zenModeUsed = true)
        )
        val badges = HabitAndAchievementsEngine.evaluateAchievements(profile, sessions, dailyStats, balanceIndex = 90)
        assertEquals(12, badges.size)
        assertTrue(badges.first { it.id == "first_spark" }.unlocked)
        assertTrue(badges.first { it.id == "four_rings_day" }.unlocked)
        assertTrue(badges.first { it.id == "week_streak" }.unlocked)
        assertTrue(badges.first { it.id == "accuracy_100" }.unlocked)
        assertTrue(badges.first { it.id == "zen_mind" }.unlocked)
        assertTrue(badges.first { it.id == "level_5" }.unlocked)
        assertTrue(badges.first { it.id == "speed_750" }.unlocked)
        assertTrue(badges.first { it.id == "harmony_85" }.unlocked)
    }

    @Test
    fun `PracticalGamesEngine generates deterministic Calcolo Lampo and Bussola Lessicale rounds`() {
        assertEquals(21, GAMES_CATALOG.size)
        assertTrue(GAMES_CATALOG.any { it.id == "quick-math" })
        assertTrue(GAMES_CATALOG.any { it.id == "verbal-compass" })

        val mathA = PracticalGamesEngine.generateQuickMathRound(level = 4, seed = 999, roundCount = 6)
        val mathB = PracticalGamesEngine.generateQuickMathRound(level = 4, seed = 999, roundCount = 6)
        assertEquals(6, mathA.size)
        assertEquals(mathA, mathB)
        mathA.forEach { q ->
            assertTrue(q.options.size >= 3)
            assertTrue(q.correctIndex in q.options.indices)
            assertTrue(q.explanationIt.isNotBlank())
        }

        val verbalA = PracticalGamesEngine.generateVerbalRound(level = 2, seed = 777, roundCount = 5)
        val verbalB = PracticalGamesEngine.generateVerbalRound(level = 2, seed = 777, roundCount = 5)
        assertEquals(5, verbalA.size)
        assertEquals(verbalA, verbalB)
        verbalA.forEach { ch ->
            assertEquals(4, ch.options.size)
            assertTrue(ch.correctIndex in 0 until 4)
            assertTrue(ch.tipIt.isNotBlank())
        }
    }
}
