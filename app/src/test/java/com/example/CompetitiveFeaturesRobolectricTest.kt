package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.firebase.AiCoachService
import com.example.data.model.CognitivePillar
import com.example.data.model.FeedbackCategory
import com.example.data.model.SessionResult
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.engine.DailyReminderWorker
import com.example.engine.FavoritesStore
import com.example.engine.HapticsHelper
import com.example.engine.ReminderHelper
import androidx.compose.ui.unit.dp
import com.example.engine.WeeklyGoalStore
import com.example.ui.theme.AdaptiveLayoutCalculator
import com.example.ui.theme.AppWidthClass
import com.example.viewmodel.AllenaMenteViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompetitiveFeaturesRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    }

    @Test
    fun `Feature 1 - WorkManager schedules, syncs without drift, builds streak-aware copy, and skips if workout done today`() = runTest {
        val wm = WorkManager.getInstance(context)

        // 1. Verify initial delay calculation (same-day future vs next-day rollover)
        val morningNow = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 10)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val sameDayDelay = ReminderHelper.computeInitialDelayMs(18, 30, morningNow)
        assertEquals(8 * 3600_000L + 30 * 60_000L, sameDayDelay)

        val nextDayDelay = ReminderHelper.computeInitialDelayMs(8, 30, morningNow)
        assertEquals(22 * 3600_000L + 30 * 60_000L, nextDayDelay)

        // 2. Verify streak-aware & rotating daily reminder copy
        val streakCopy = ReminderHelper.buildReminderCopy("Giulia", currentStreak = 5, dayOfYear = 10)
        assertTrue(streakCopy.title.contains("5"))
        assertTrue(streakCopy.body.contains("Giulia"))

        val day1Copy = ReminderHelper.buildReminderCopy("Giulia", currentStreak = 1, dayOfYear = 1)
        val day2Copy = ReminderHelper.buildReminderCopy("Giulia", currentStreak = 1, dayOfYear = 2)
        assertFalse(day1Copy.title == day2Copy.title)

        // 3. Schedule via drift-free profile sync and verify ENQUEUED state
        ReminderHelper.syncScheduleFromProfile(
            context = context,
            enabled = true,
            hour = 18,
            minute = 30,
            displayName = "Giulia",
            currentStreak = 4
        )
        val infos = wm.getWorkInfosForUniqueWork(ReminderHelper.UNIQUE_WORK_NAME).get()
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)

        // Worker runs cleanly before today's workout
        val preWorkoutWorker = TestListenableWorkerBuilder<DailyReminderWorker>(context).build()
        assertEquals(androidx.work.ListenableWorker.Result.success(), preWorkoutWorker.doWork())

        // Record today's workout and verify worker succeeds & skips cleanly
        val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        ReminderHelper.recordWorkoutCompletedToday(context, todayKey)
        assertTrue(ReminderHelper.hasCompletedWorkoutToday(context, todayKey))

        val postWorkoutWorker = TestListenableWorkerBuilder<DailyReminderWorker>(context).build()
        assertEquals(androidx.work.ListenableWorker.Result.success(), postWorkoutWorker.doWork())

        // Disabling via profile sync cancels WorkManager job cleanly
        ReminderHelper.syncScheduleFromProfile(
            context = context,
            enabled = false,
            hour = 18,
            minute = 30,
            displayName = "Giulia",
            currentStreak = 4
        )
        val afterCancel = wm.getWorkInfosForUniqueWork(ReminderHelper.UNIQUE_WORK_NAME).get()
        assertEquals(WorkInfo.State.CANCELLED, afterCancel.first().state)
    }

    @Test
    fun `Feature 2 and 4 - Practice mode is penalty-free and official runs track personal best and avg`() {
        val vm = AllenaMenteViewModel(
            repository = null,
            aiCoachService = AiCoachService(),
            currentUserId = "test_user",
            googleDisplayName = "Tester",
            isProvisionalMode = true
        )

        // Launch penalty-free practice mode for Calcolo Lampo
        vm.launchPracticeGame("quick-math", level = 1)
        assertTrue(vm.activeGame.value?.isPracticeMode == true)
        vm.finishActiveGame(
            SessionResult(
                gameId = "quick-math",
                pillar = CognitivePillar.LOGIC,
                level = 1,
                score = 450,
                accuracyPercent = 50,
                avgReactionMs = 1200,
                durationSec = 25,
                zenModeUsed = true
            )
        )
        // Result shown, but ZERO sessions saved and streak stays 0
        assertNotNull(vm.lastResult.value)
        assertEquals(0, (vm.sessionsState.value as UiState.Success).data.size)
        assertEquals(0, (vm.profileState.value as UiState.Success).data?.currentStreak)

        // Official session #1
        vm.launchGame("quick-math", level = 1, zenMode = false)
        assertEquals(0, vm.activeGame.value?.previousBestScore)
        vm.finishActiveGame(
            SessionResult(
                gameId = "quick-math",
                pillar = CognitivePillar.LOGIC,
                level = 1,
                score = 600,
                accuracyPercent = 85,
                avgReactionMs = 700,
                durationSec = 30,
                zenModeUsed = false
            )
        )
        assertEquals(1, (vm.sessionsState.value as UiState.Success).data.size)

        // Official session #2 snapshots previous best & avg = 600 so UI can show New Personal Record!
        vm.launchGame("quick-math", level = 2, zenMode = false)
        assertEquals(600, vm.activeGame.value?.previousBestScore)
        assertEquals(600, vm.activeGame.value?.previousAvgScore)
    }

    @Test
    fun `Feature 3 and 4 - WeeklyGoalStore and HapticsHelper persist preferences safely`() {
        WeeklyGoalStore.setTargetDays(context, 3)
        assertEquals(3, WeeklyGoalStore.load(context))
        WeeklyGoalStore.setTargetDays(context, 7)
        assertEquals(7, WeeklyGoalStore.load(context))

        HapticsHelper.init(context)
        HapticsHelper.setEnabled(context, false)
        assertFalse(HapticsHelper.enabled.value)
        HapticsHelper.playCorrect() // Safe no-op when disabled
        HapticsHelper.setEnabled(context, true)
        assertTrue(HapticsHelper.enabled.value)
        HapticsHelper.playTap()
        HapticsHelper.playError()
        HapticsHelper.playCelebration()
    }

    @Test
    fun `Feature 5 - FavoritesStore persists stars and custom favorite circuit advances cleanly`() {
        FavoritesStore.load(context)
        FavoritesStore.toggleFavorite(context, "quick-math")
        FavoritesStore.toggleFavorite(context, "verbal-compass")
        val reloaded = FavoritesStore.load(context)
        assertEquals(listOf("quick-math", "verbal-compass"), reloaded)

        val vm = AllenaMenteViewModel(
            repository = null,
            aiCoachService = AiCoachService(),
            currentUserId = "test_user",
            googleDisplayName = "Tester",
            isProvisionalMode = true
        )
        val profile = (vm.profileState.value as UiState.Success).data ?: UserProfile()
        vm.launchCustomCircuit(reloaded, profile, label = "Routine Preferiti")

        assertEquals("quick-math", vm.activeGame.value?.gameId)
        assertEquals(0, vm.activeGame.value?.dailyCircuitStage)
        assertEquals(2, vm.activeGame.value?.dailyCircuitTotalStages)
        assertEquals("Routine Preferiti", vm.activeGame.value?.customCircuitLabel)

        vm.advanceDailyCircuitIfApplicable()
        assertEquals("verbal-compass", vm.activeGame.value?.gameId)
        assertEquals(1, vm.activeGame.value?.dailyCircuitStage)

        vm.advanceDailyCircuitIfApplicable()
        assertNull(vm.activeGame.value)

        // Clean toggle removal
        FavoritesStore.toggleFavorite(context, "quick-math")
        assertEquals(listOf("verbal-compass"), FavoritesStore.load(context))
    }

    @Test
    fun `Profile Visual Badge System - auto-unlocks milestones on official sessions without duplicating or counting practice runs`() {
        val vm = AllenaMenteViewModel(
            repository = null,
            aiCoachService = AiCoachService(),
            currentUserId = "badge_user",
            googleDisplayName = "Giulia",
            isProvisionalMode = true
        )

        // Practice run at 100% accuracy must NOT unlock any badges
        vm.launchPracticeGame("quick-math", level = 1)
        vm.finishActiveGame(
            SessionResult(
                gameId = "quick-math",
                pillar = CognitivePillar.LOGIC,
                level = 1,
                score = 950,
                accuracyPercent = 100,
                avgReactionMs = 500,
                durationSec = 20,
                zenModeUsed = true
            )
        )
        assertTrue((vm.badgesState.value as UiState.Success).data.isEmpty())
        assertTrue(vm.newlyUnlockedBadges.value.isEmpty())

        // Official session #1 with 100% accuracy unlocks first_spark and accuracy_100
        vm.launchGame("quick-math", level = 1, zenMode = false)
        vm.finishActiveGame(
            SessionResult(
                gameId = "quick-math",
                pillar = CognitivePillar.LOGIC,
                level = 1,
                score = 920,
                accuracyPercent = 100,
                avgReactionMs = 520,
                durationSec = 28,
                zenModeUsed = false
            )
        )
        val unlockedIds = (vm.badgesState.value as UiState.Success).data.map { it.badgeId }.toSet()
        assertTrue("first_spark" in unlockedIds)
        assertTrue("accuracy_100" in unlockedIds)
        val bannerIds = vm.newlyUnlockedBadges.value.map { it.id }.toSet()
        assertTrue("first_spark" in bannerIds)
        assertTrue("accuracy_100" in bannerIds)

        // Official session #2 (same conditions) must NOT re-emit already unlocked badges
        vm.launchGame("quick-math", level = 2, zenMode = false)
        assertTrue(vm.newlyUnlockedBadges.value.isEmpty())
        vm.finishActiveGame(
            SessionResult(
                gameId = "quick-math",
                pillar = CognitivePillar.LOGIC,
                level = 2,
                score = 880,
                accuracyPercent = 100,
                avgReactionMs = 540,
                durationSec = 25,
                zenModeUsed = false
            )
        )
        assertFalse("first_spark" in vm.newlyUnlockedBadges.value.map { it.id })
        assertFalse("accuracy_100" in vm.newlyUnlockedBadges.value.map { it.id })
    }

    @Test
    fun `User Feedback Dialog - validates message length, guards provisional mode, and resets cleanly`() {
        val vm = AllenaMenteViewModel(
            repository = null,
            aiCoachService = AiCoachService(),
            currentUserId = "feedback_tester",
            googleDisplayName = "Marco",
            isProvisionalMode = true
        )

        assertTrue(vm.feedbackSubmitState.value is UiState.Idle)

        // Too short (< 5 chars after trim) -> Error
        vm.submitUserFeedback(FeedbackCategory.BUG, "  hi  ", appVersion = "1.0")
        assertTrue(vm.feedbackSubmitState.value is UiState.Error)

        // Too long (> 1000 chars) -> Error
        vm.submitUserFeedback(FeedbackCategory.IMPROVEMENT, "a".repeat(1001), appVersion = "1.0")
        assertTrue(vm.feedbackSubmitState.value is UiState.Error)

        // Valid message length in provisional (no-Firestore) mode -> Error (does not fake cloud save)
        vm.submitUserFeedback(FeedbackCategory.IMPROVEMENT, "Sarebbe utile una modalità tablet dedicata.", appVersion = "1.0")
        val provisionalState = vm.feedbackSubmitState.value
        assertTrue(provisionalState is UiState.Error)
        assertTrue((provisionalState as UiState.Error).message.contains("Google"))

        // Reset returns cleanly to Idle
        vm.resetFeedbackState()
        assertTrue(vm.feedbackSubmitState.value is UiState.Idle)
    }

    @Test
    fun `Adaptive Tablet and Foldable Layout - computes Compact, Medium, and Expanded breakpoints accurately`() {
        val phone = AdaptiveLayoutCalculator.compute(390.dp, 844.dp)
        assertEquals(AppWidthClass.COMPACT, phone.widthClass)
        assertFalse(phone.useNavigationRail)
        assertFalse(phone.useTwoPaneLayout)
        assertEquals(2, phone.catalogColumns)

        val foldable = AdaptiveLayoutCalculator.compute(700.dp, 820.dp)
        assertEquals(AppWidthClass.MEDIUM, foldable.widthClass)
        assertTrue(foldable.useNavigationRail)
        assertFalse(foldable.useTwoPaneLayout)
        assertEquals(3, foldable.catalogColumns)

        val tablet = AdaptiveLayoutCalculator.compute(1200.dp, 800.dp)
        assertEquals(AppWidthClass.EXPANDED, tablet.widthClass)
        assertTrue(tablet.useNavigationRail)
        assertTrue(tablet.useTwoPaneLayout)
        assertEquals(3, tablet.catalogColumns)
        assertEquals(740.dp, tablet.gameBoardMaxWidth)
    }
}
