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
import com.example.data.model.SessionResult
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.engine.DailyReminderWorker
import com.example.engine.FavoritesStore
import com.example.engine.HapticsHelper
import com.example.engine.ReminderHelper
import com.example.engine.WeeklyGoalStore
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
    fun `Feature 1 - WorkManager schedules, cancels, and skips reminder if workout done today`() = runTest {
        val wm = WorkManager.getInstance(context)

        ReminderHelper.scheduleDailyReminder(context, 18, 30)
        val infos = wm.getWorkInfosForUniqueWork(ReminderHelper.UNIQUE_WORK_NAME).get()
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)

        // Record today's workout and verify worker succeeds & skips cleanly
        val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        ReminderHelper.recordWorkoutCompletedToday(context, todayKey)
        assertTrue(ReminderHelper.hasCompletedWorkoutToday(context, todayKey))

        val worker = TestListenableWorkerBuilder<DailyReminderWorker>(context).build()
        val workResult = worker.doWork()
        assertEquals(androidx.work.ListenableWorker.Result.success(), workResult)

        ReminderHelper.cancelDailyReminder(context)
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
}
