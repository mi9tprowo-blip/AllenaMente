package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.AiCoachService
import com.example.data.firebase.AllenaMenteRepository
import com.example.data.firebase.AnalyticsTracker
import com.example.data.firebase.FirebaseAnalyticsTracker
import com.example.data.firebase.GameLaunchSource
import com.example.data.firebase.GoogleSignInHelper
import com.example.data.firebase.GoogleSignInResult
import com.example.data.firebase.configureAppCheck
import com.example.data.model.AppTheme
import com.example.data.model.DuelChallenge
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.engine.CognitiveBalanceEngine
import com.example.engine.DuelLinkCodec
import com.example.engine.FavoritesStore
import com.example.engine.FocusSoundscapeEngine
import com.example.engine.GuidedProgramStore
import com.example.engine.HabitAndAchievementsEngine
import com.example.engine.HapticsHelper
import com.example.engine.Mulberry32
import com.example.engine.ReminderHelper
import com.example.engine.TournamentEntry
import com.example.engine.WeeklyGoalStore
import com.example.engine.WeeklyTournamentEngine
import com.example.ui.components.AllenaMenteTutorialDialog
import com.example.ui.components.RecoveryBreathingDialog
import com.example.ui.components.UserFeedbackDialog
import com.example.ui.components.WeeklyTournamentSheet
import com.example.ui.screens.AnalyticsConsentDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameSessionScreen
import com.example.ui.screens.GymCatalogScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InitialCalibrationDialog
import com.example.ui.screens.OnboardingTermsDialog
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ResultsDashboardScreen
import com.example.ui.screens.SettingsBottomSheet
import com.example.ui.theme.AllenaMenteTheme
import com.example.ui.theme.GlobalThemeManager
import com.example.ui.theme.LocalStyleTokens
import com.example.ui.theme.ProvideAdaptiveLayout
import com.example.viewmodel.ActiveGameLaunch
import com.example.viewmodel.AllenaMenteViewModel
import com.example.widget.AllenaMenteMicroSparkWidget
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val PROVISIONAL_SESSION_KEY = "provisional_local_session"

private sealed interface ShellDestination {
    data object Privacy : ShellDestination
    data class Game(val launch: ActiveGameLaunch) : ShellDestination
    data object Main : ShellDestination
}

class MainActivity : ComponentActivity() {

    private var deepLinkDuelState by mutableStateOf<DuelChallenge?>(null)
    private var pendingMicroSparkGameId by mutableStateOf<String?>(null)
    private var pendingOpenDailyCircuit by mutableStateOf(false)
    private lateinit var analyticsTracker: AnalyticsTracker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent BEFORE UI / ViewModels
        configureAppCheck(this, intent)
        analyticsTracker = FirebaseAnalyticsTracker(applicationContext)
        FocusSoundscapeEngine.loadPreference(applicationContext)
        HapticsHelper.init(applicationContext)
        FavoritesStore.load(applicationContext)
        WeeklyGoalStore.load(applicationContext)

        handleLaunchIntent(intent)
        enableEdgeToEdge()

        setContent {
            AppRoot(
                analytics = analyticsTracker,
                incomingDuel = deepLinkDuelState,
                onConsumeIncomingDuel = { deepLinkDuelState = null },
                incomingMicroSparkGameId = pendingMicroSparkGameId,
                onConsumeMicroSpark = { pendingMicroSparkGameId = null },
                incomingOpenDailyCircuit = pendingOpenDailyCircuit,
                onConsumeOpenDailyCircuit = { pendingOpenDailyCircuit = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        DuelLinkCodec.parseUri(intent.data)?.let { duel ->
            deepLinkDuelState = duel
            if (::analyticsTracker.isInitialized) {
                analyticsTracker.logDuelReceived(duel.gameId, duel.level)
            }
        }
        if (intent.getBooleanExtra(AllenaMenteMicroSparkWidget.EXTRA_LAUNCH_MICRO_SPARK, false)) {
            val sparkGame = intent.getStringExtra(AllenaMenteMicroSparkWidget.EXTRA_MICRO_SPARK_GAME_ID)
                ?: AllenaMenteMicroSparkWidget.dailySparkForToday().first
            pendingMicroSparkGameId = sparkGame
        }
        if (intent.getBooleanExtra(ReminderHelper.EXTRA_OPEN_DAILY_CIRCUIT, false)) {
            pendingOpenDailyCircuit = true
        }
    }
}

@Composable
private fun AppRoot(
    analytics: AnalyticsTracker,
    incomingDuel: DuelChallenge?,
    onConsumeIncomingDuel: () -> Unit,
    incomingMicroSparkGameId: String?,
    onConsumeMicroSpark: () -> Unit,
    incomingOpenDailyCircuit: Boolean,
    onConsumeOpenDailyCircuit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeManager = remember(context) { GlobalThemeManager.getInstance(context) }
    val globalThemeState by themeManager.state.collectAsStateWithLifecycle()
    val googleSignInHelper = remember(context) { GoogleSignInHelper(context) }
    val firebaseReady = remember(googleSignInHelper) { googleSignInHelper.isFirebaseReady }

    var currentUser by remember { mutableStateOf(googleSignInHelper.currentUser) }
    var isProvisionalMode by remember { mutableStateOf(false) }
    var checkedAutoSignIn by remember {
        mutableStateOf(!googleSignInHelper.isConfigured || currentUser != null)
    }

    LaunchedEffect(googleSignInHelper) {
        googleSignInHelper.authStateFlow().collect { firebaseUser ->
            currentUser = firebaseUser
            if (firebaseUser != null) {
                isProvisionalMode = false
            }
        }
    }

    LaunchedEffect(googleSignInHelper) {
        if (googleSignInHelper.isConfigured && currentUser == null) {
            when (val result = googleSignInHelper.signInSilently(context)) {
                is GoogleSignInResult.Success -> {
                    currentUser = result.user
                    isProvisionalMode = false
                }
                else -> Unit
            }
            checkedAutoSignIn = true
        }
    }

    val user = currentUser
    var showAuthPrivacyPolicy by remember { mutableStateOf(false) }

    if (user == null && !isProvisionalMode) {
        LaunchedEffect(showAuthPrivacyPolicy, checkedAutoSignIn) {
            when {
                showAuthPrivacyPolicy -> analytics.logScreenView("privacy_policy", "PrivacyPolicyScreen")
                checkedAutoSignIn -> analytics.logScreenView("auth_screen", "AuthScreen")
            }
        }
        AllenaMenteTheme(
            appTheme = globalThemeState.appTheme,
            themeMode = globalThemeState.themeMode,
            preset = globalThemeState.preset,
            themeManager = themeManager
        ) {
            ProvideAdaptiveLayout {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when {
                        showAuthPrivacyPolicy -> {
                            PrivacyPolicyScreen(onBack = { showAuthPrivacyPolicy = false })
                        }
                        !checkedAutoSignIn -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        else -> {
                            AuthScreen(
                                googleSignInHelper = googleSignInHelper,
                                onAuthSuccess = { signedInUser ->
                                    analytics.logLogin("google")
                                    isProvisionalMode = false
                                    currentUser = signedInUser
                                },
                                onProvisionalAccess = {
                                    analytics.logLogin("provisional_pin")
                                    isProvisionalMode = true
                                },
                                onOpenPrivacyPolicy = {
                                    showAuthPrivacyPolicy = true
                                }
                            )
                        }
                    }
                }
            }
        }
    } else {
        val sessionKey = if (user != null) user.uid else PROVISIONAL_SESSION_KEY
        val provisionalActive = user == null && isProvisionalMode

        // Strict session-keyed composition & ViewModel scoping
        key(sessionKey) {
            val viewModel: AllenaMenteViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val repo = if (provisionalActive || !firebaseReady) {
                            null
                        } else {
                            val databaseId = app.getString(R.string.firestore_database_id)
                            AllenaMenteRepository(FirebaseFirestore.getInstance(databaseId))
                        }
                        AllenaMenteViewModel(
                            repository = repo,
                            aiCoachService = AiCoachService(),
                            currentUserId = sessionKey,
                            googleDisplayName = user?.displayName ?: "Tester Provvisorio",
                            isProvisionalMode = provisionalActive || !firebaseReady,
                            analytics = analytics
                        )
                    }
                }
            )

            LaunchedEffect(incomingDuel) {
                if (incomingDuel != null) {
                    viewModel.setIncomingDuel(incomingDuel)
                    onConsumeIncomingDuel()
                }
            }

            AuthenticatedAllenaMenteShell(
                viewModel = viewModel,
                themeManager = themeManager,
                analytics = analytics,
                userEmail = user?.email ?: "Modalità provvisoria (locale)",
                isProvisionalMode = provisionalActive,
                incomingMicroSparkGameId = incomingMicroSparkGameId,
                onConsumeMicroSpark = onConsumeMicroSpark,
                incomingOpenDailyCircuit = incomingOpenDailyCircuit,
                onConsumeOpenDailyCircuit = onConsumeOpenDailyCircuit,
                onSignOut = {
                    if (provisionalActive) {
                        analytics.logSignOut("provisional")
                        isProvisionalMode = false
                    } else {
                        analytics.logSignOut("google")
                        scope.launch {
                            googleSignInHelper.signOut()
                            currentUser = null
                            isProvisionalMode = false
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAllenaMenteShell(
    viewModel: AllenaMenteViewModel,
    themeManager: GlobalThemeManager,
    analytics: AnalyticsTracker,
    userEmail: String?,
    isProvisionalMode: Boolean,
    incomingMicroSparkGameId: String?,
    onConsumeMicroSpark: () -> Unit,
    incomingOpenDailyCircuit: Boolean,
    onConsumeOpenDailyCircuit: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val globalThemeState by themeManager.state.collectAsStateWithLifecycle()
    val selectedSoundscape by FocusSoundscapeEngine.selectedSoundscape.collectAsStateWithLifecycle()
    val hapticsEnabled by HapticsHelper.enabled.collectAsStateWithLifecycle()
    val favoriteGameIds by FavoritesStore.favorites.collectAsStateWithLifecycle()
    val weeklyGoalTarget by WeeklyGoalStore.targetDays.collectAsStateWithLifecycle()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val sessionsUi by viewModel.sessionsState.collectAsStateWithLifecycle()
    val dailyStatsUi by viewModel.dailyStatsState.collectAsStateWithLifecycle()
    val badgesUi by viewModel.badgesState.collectAsStateWithLifecycle()
    val newlyUnlockedBadges by viewModel.newlyUnlockedBadges.collectAsStateWithLifecycle()
    val coachUi by viewModel.coachState.collectAsStateWithLifecycle()
    val activeGame by viewModel.activeGame.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastResult.collectAsStateWithLifecycle()
    val pendingDuel by viewModel.pendingDuel.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val showCalibration by viewModel.showCalibrationModal.collectAsStateWithLifecycle()
    val analyticsEnabled by viewModel.analyticsEnabled.collectAsStateWithLifecycle()
    val needsAnalyticsConsent by viewModel.needsAnalyticsConsent.collectAsStateWithLifecycle()
    val energyCheckIn by viewModel.energyCheckIn.collectAsStateWithLifecycle()
    val feedbackSubmitState by viewModel.feedbackSubmitState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data ?: UserProfile(userId = viewModel.currentUserId)
    val sessions = (sessionsUi as? UiState.Success)?.data.orEmpty()
    val dailyStats = (dailyStatsUi as? UiState.Success)?.data.orEmpty()
    val persistedBadges = (badgesUi as? UiState.Success)?.data.orEmpty()
    val todayStat = remember(dailyStats, viewModel.todayDateKey) {
        dailyStats.firstOrNull { it.dateKey == viewModel.todayDateKey }
    }
    val balanceInsight = remember(profile, sessions, todayStat, viewModel.todayDateKey) {
        CognitiveBalanceEngine.evaluate(profile, sessions, todayStat, viewModel.todayDateKey)
    }
    val weeklyGoalProgress = remember(dailyStats, weeklyGoalTarget) {
        HabitAndAchievementsEngine.evaluateWeeklyGoal(dailyStats, weeklyGoalTarget)
    }
    val mergedBadges = remember(profile, sessions, dailyStats, balanceInsight.balanceIndex, persistedBadges) {
        val evaluated = HabitAndAchievementsEngine.evaluateAchievements(
            profile = profile,
            sessions = sessions,
            dailyStats = dailyStats,
            balanceIndex = balanceInsight.balanceIndex
        )
        HabitAndAchievementsEngine.mergeWithPersistedBadges(evaluated, persistedBadges)
    }
    val unlockedBadgesCount = remember(mergedBadges) { mergedBadges.count { it.unlocked } }

    var programProgress by remember(context) { mutableStateOf(GuidedProgramStore.load(context)) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Home, 1=Esercizi, 2=Risultati
    var showSettings by remember { mutableStateOf(false) }
    var showTutorial by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showWeeklyTournamentSheet by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(profileUi) {
        if (profileUi is UiState.Success) {
            themeManager.syncProfileTheme(profile.themeEnum())
            ReminderHelper.syncScheduleFromProfile(
                context = context,
                enabled = profile.reminderEnabled,
                hour = profile.reminderHour,
                minute = profile.reminderMinute,
                displayName = profile.displayName,
                currentStreak = profile.currentStreak
            )
            if ((todayStat?.sessionsCount ?: 0) > 0) {
                ReminderHelper.recordWorkoutCompletedToday(context, viewModel.todayDateKey)
            }
            AllenaMenteMicroSparkWidget.saveSnapshotAndRefresh(
                context = context,
                ringsDone = todayStat?.completedRingsCount ?: 0,
                streak = profile.currentStreak,
                speedIndex = profile.speedIndex
            )
        }
    }

    // Passive Firestore backfill for any milestones already achieved by the user
    LaunchedEffect(profileUi, sessionsUi, dailyStatsUi, badgesUi) {
        if (profileUi is UiState.Success &&
            sessionsUi is UiState.Success &&
            dailyStatsUi is UiState.Success &&
            badgesUi is UiState.Success
        ) {
            viewModel.syncMilestoneBadges(
                profile = profile,
                sessions = sessions,
                dailyStats = dailyStats,
                balanceIndex = balanceInsight.balanceIndex,
                notifySessionBanner = false
            )
        }
    }

    LaunchedEffect(incomingMicroSparkGameId, profileUi) {
        if (incomingMicroSparkGameId != null && profileUi is UiState.Success) {
            viewModel.launchMicroSpark(incomingMicroSparkGameId, profile)
            onConsumeMicroSpark()
        }
    }

    LaunchedEffect(incomingOpenDailyCircuit, profileUi) {
        if (incomingOpenDailyCircuit && profileUi is UiState.Success) {
            viewModel.launchDailyCircuit(profile, todayStat)
            onConsumeOpenDailyCircuit()
        }
    }

    LaunchedEffect(
        profile.selectedTheme,
        profile.selectedMascot,
        profile.zenFlowMode,
        profile.ageCohort,
        isProvisionalMode,
        analyticsEnabled
    ) {
        if (profileUi is UiState.Success) {
            analytics.syncUserProperties(
                theme = profile.selectedTheme,
                mascot = profile.selectedMascot,
                zenMode = profile.zenFlowMode,
                ageCohort = profile.ageCohort,
                accountMode = if (isProvisionalMode) "provisional" else "google"
            )
        }
    }

    val loadedTermsAccepted = (profileUi as? UiState.Success)?.data?.termsAccepted ?: true
    LaunchedEffect(
        selectedTab,
        activeGame?.gameId,
        showPrivacyPolicy,
        showSettings,
        showTutorial,
        showFeedbackDialog,
        showCalibration,
        loadedTermsAccepted
    ) {
        val (screenName, screenClass) = when {
            showPrivacyPolicy -> "privacy_policy" to "PrivacyPolicyScreen"
            activeGame != null -> "game_${activeGame!!.gameId}" to "GameSessionScreen"
            showTutorial -> "tutorial_dialog" to "AllenaMenteTutorialDialog"
            showFeedbackDialog -> "feedback_dialog" to "UserFeedbackDialog"
            showSettings -> "settings_sheet" to "SettingsBottomSheet"
            !loadedTermsAccepted -> "onboarding_terms" to "OnboardingTermsDialog"
            showCalibration -> "initial_calibration" to "InitialCalibrationDialog"
            selectedTab == 0 -> "home_dashboard" to "HomeDashboardScreen"
            selectedTab == 1 -> "gym_catalog" to "GymCatalogScreen"
            else -> "results_dashboard" to "ResultsDashboardScreen"
        }
        analytics.logScreenView(screenName, screenClass)
    }

    LaunchedEffect(snackbarMsg) {
        if (!snackbarMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            viewModel.clearSnackbar()
        }
    }

    AllenaMenteTheme(
        appTheme = globalThemeState.appTheme,
        themeMode = globalThemeState.themeMode,
        preset = globalThemeState.preset,
        themeManager = themeManager
    ) {
        ProvideAdaptiveLayout { adaptive ->
        val currentStyle = LocalStyleTokens.current

        val shellDestination: ShellDestination = when {
            showPrivacyPolicy -> ShellDestination.Privacy
            activeGame != null -> ShellDestination.Game(activeGame!!)
            else -> ShellDestination.Main
        }

        AnimatedContent(
            targetState = shellDestination,
            transitionSpec = {
                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        fadeOut(tween(190, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 1.02f, animationSpec = tween(190))
                    )
            },
            label = "shell_to_game_transition"
        ) { destination ->
            when (destination) {
                is ShellDestination.Privacy -> {
                    PrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
                }

                is ShellDestination.Game -> {
                    val currentGame = destination.launch
                    GameSessionScreen(
                        launch = currentGame,
                        profile = profile,
                        sessionResult = lastResult,
                        newlyUnlockedBadges = newlyUnlockedBadges,
                        isCloudSynced = !isProvisionalMode,
                        onCompleteGame = { result ->
                            viewModel.finishActiveGame(result)
                            if (!currentGame.isPracticeMode) {
                                ReminderHelper.recordWorkoutCompletedToday(context, viewModel.todayDateKey)
                                programProgress = GuidedProgramStore.markTodayCompletedIfMatching(
                                    context = context,
                                    playedGameId = result.gameId,
                                    todayDateKey = viewModel.todayDateKey
                                )
                                currentGame.tournamentSpec?.let { spec ->
                                    WeeklyTournamentEngine.upsertEntry(
                                        context = context,
                                        spec = spec,
                                        entry = TournamentEntry(
                                            id = "me_${profile.userId}",
                                            playerName = profile.displayName,
                                            score = result.score,
                                            accuracy = result.accuracyPercent,
                                            reactionMs = result.avgReactionMs,
                                            isCurrentUser = true
                                        )
                                    )
                                }
                                AllenaMenteMicroSparkWidget.saveSnapshotAndRefresh(
                                    context = context,
                                    ringsDone = ((todayStat?.completedRingsCount ?: 0) + 1).coerceAtMost(4),
                                    streak = maxOf(1, profile.currentStreak),
                                    speedIndex = profile.speedIndex
                                )
                            }
                        },
                        onAdvanceCircuit = { viewModel.advanceDailyCircuitIfApplicable() },
                        onStartOfficialAfterPractice = {
                            viewModel.launchGame(
                                gameId = currentGame.gameId,
                                level = currentGame.level,
                                zenMode = profile.zenFlowMode,
                                source = GameLaunchSource.GYM_CATALOG
                            )
                        },
                        onReplayWithSeed = { newSeed ->
                            viewModel.launchGame(
                                gameId = currentGame.gameId,
                                level = currentGame.level,
                                zenMode = currentGame.zenMode,
                                customSeed = newSeed,
                                duelChallenge = currentGame.duelChallenge,
                                dailyCircuitStage = currentGame.dailyCircuitStage,
                                dailyCircuitTotalStages = currentGame.dailyCircuitTotalStages,
                                tournamentSpec = currentGame.tournamentSpec,
                                isMicroSpark = currentGame.isMicroSpark,
                                isPracticeMode = currentGame.isPracticeMode,
                                customCircuitLabel = currentGame.customCircuitLabel,
                                source = GameLaunchSource.REPLAY
                            )
                        },
                        onExit = { viewModel.exitActiveGame() }
                    )
                }

                is ShellDestination.Main -> {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (isProvisionalMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("provisional_mode_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.provisional_mode_banner),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            TextButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("provisional_mode_exit_button")
                            ) {
                                Text(text = stringResource(R.string.provisional_mode_exit))
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!adaptive.useNavigationRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(if (selectedTab == 0) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_home)) },
                            modifier = Modifier.testTag("tab_home")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(if (selectedTab == 1) Icons.Rounded.FitnessCenter else Icons.Outlined.FitnessCenter, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_exercises)) },
                            modifier = Modifier.testTag("tab_exercises")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(if (selectedTab == 2) Icons.Rounded.BarChart else Icons.Outlined.BarChart, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_results)) },
                            modifier = Modifier.testTag("tab_results")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (adaptive.useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 12.dp)
                                    .size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Psychology,
                                        contentDescription = stringResource(R.string.app_name),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("adaptive_navigation_rail")
                    ) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(if (selectedTab == 0) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_home)) },
                            modifier = Modifier.testTag("tab_home")
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(if (selectedTab == 1) Icons.Rounded.FitnessCenter else Icons.Outlined.FitnessCenter, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_exercises)) },
                            modifier = Modifier.testTag("tab_exercises")
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(if (selectedTab == 2) Icons.Rounded.BarChart else Icons.Outlined.BarChart, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_results)) },
                            modifier = Modifier.testTag("tab_results")
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                viewModel.resetFeedbackState()
                                showFeedbackDialog = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("rail_feedback_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Feedback,
                                contentDescription = "Invia feedback al team",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { themeManager.toggleLightDark(currentStyle.isDark) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("rail_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (currentStyle.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (currentStyle.isDark) "Passa al tema chiaro" else "Passa al tema scuro",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .size(48.dp)
                                .testTag("rail_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Apri Profilo e Impostazioni",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                when (profileUi) {
                    is UiState.Loading, is UiState.Idle -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(12.dp))
                                Text("Sincronizzazione profilo AllenaMente…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    is UiState.Error -> {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = (profileUi as UiState.Error).message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    is UiState.Success -> {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val direction = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.975f, animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 12 * direction })
                                    .togetherWith(
                                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                            scaleOut(targetScale = 0.985f, animationSpec = tween(180)) +
                                            slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 12 * direction }
                                    )
                            },
                            label = "main_tab_shared_axis"
                        ) { tab ->
                            when (tab) {
                                0 -> HomeDashboardScreen(
                                    profile = profile,
                                    todayStat = todayStat,
                                    todayDateKey = viewModel.todayDateKey,
                                    pendingDuel = pendingDuel,
                                    balanceInsight = balanceInsight,
                                    energyCheckIn = energyCheckIn,
                                    weeklyGoalProgress = weeklyGoalProgress,
                                    unlockedBadgesCount = unlockedBadgesCount,
                                    totalBadgesCount = mergedBadges.size,
                                    onSelectWeeklyGoalTarget = { days ->
                                        WeeklyGoalStore.setTargetDays(context, days)
                                        analytics.logPreferenceChanged("weekly_goal_days", days.toString())
                                    },
                                    onSelectEnergyCheckIn = { viewModel.selectEnergyCheckIn(it) },
                                    onStartDailyCircuit = { viewModel.launchDailyCircuit(profile, todayStat) },
                                    onLaunchGame = { gameId ->
                                        viewModel.launchGame(
                                            gameId = gameId,
                                            level = profile.unlockedLevelFor(gameId),
                                            zenMode = profile.zenFlowMode,
                                            source = GameLaunchSource.HOME_RECOMMENDATION
                                        )
                                    },
                                    onAcceptDuel = { duel ->
                                        analytics.logDuelAccepted(duel.gameId, duel.level)
                                        viewModel.setIncomingDuel(null)
                                        viewModel.launchGame(
                                            gameId = duel.gameId,
                                            level = duel.level,
                                            zenMode = false,
                                            customSeed = duel.seed,
                                            duelChallenge = duel,
                                            source = GameLaunchSource.DUEL
                                        )
                                    },
                                    onDismissDuel = {
                                        pendingDuel?.let { analytics.logDuelDismissed(it.gameId) }
                                        viewModel.setIncomingDuel(null)
                                    },
                                    onToggleZenMode = { enabled -> viewModel.updatePreferences(zenFlowMode = enabled) },
                                    onToggleLightDark = { themeManager.toggleLightDark(currentStyle.isDark) },
                                    onOpenRecoveryBreak = { showRecoveryDialog = true },
                                    onOpenWeeklyTournament = { showWeeklyTournamentSheet = true },
                                    onLaunchMicroSpark = {
                                        val sparkGame = AllenaMenteMicroSparkWidget.dailySparkForToday().first
                                        viewModel.launchMicroSpark(sparkGame, profile)
                                    },
                                    onOpenCalibration = { viewModel.openCalibration() },
                                    onOpenTutorial = {
                                        analytics.logTutorialBegin()
                                        showTutorial = true
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onOpenFeedback = {
                                        viewModel.resetFeedbackState()
                                        showFeedbackDialog = true
                                    }
                                )

                                1 -> GymCatalogScreen(
                                    profile = profile,
                                    sessions = sessions,
                                    favoriteGameIds = favoriteGameIds,
                                    programProgress = programProgress,
                                    onSelectProgram = { chosen ->
                                        programProgress = GuidedProgramStore.selectProgram(context, chosen)
                                        themeManager.setPreset(chosen.recommendedPreset)
                                        if (chosen.preferZen && !profile.zenFlowMode) {
                                            viewModel.updatePreferences(zenFlowMode = true)
                                        }
                                    },
                                    onLaunchProgramDay = { progress ->
                                        val gId = progress.todayGameId
                                        viewModel.launchGame(
                                            gameId = gId,
                                            level = profile.unlockedLevelFor(gId),
                                            zenMode = profile.zenFlowMode || progress.program.preferZen,
                                            source = GameLaunchSource.GYM_CATALOG
                                        )
                                    },
                                    onToggleFavorite = { gameId ->
                                        FavoritesStore.toggleFavorite(context, gameId)
                                    },
                                    onLaunchFavoriteCircuit = { favIds ->
                                        viewModel.launchCustomCircuit(favIds, profile, label = "Routine Preferiti")
                                    },
                                    onOpenWeeklyTournament = { showWeeklyTournamentSheet = true },
                                    onLaunchGame = { gameId, level, zen ->
                                        viewModel.launchGame(
                                            gameId = gameId,
                                            level = level,
                                            zenMode = zen,
                                            source = GameLaunchSource.GYM_CATALOG
                                        )
                                    },
                                    onLaunchPractice = { gameId, level ->
                                        viewModel.launchPracticeGame(gameId, level)
                                    },
                                    onShareDuelChallenge = { gameId, level ->
                                        analytics.logShare("duel_challenge", "${gameId}_lv$level")
                                        val seed = Mulberry32.seedFor(gameId, level, (System.currentTimeMillis() and 0xFFFFFF).toInt())
                                        val msg = DuelLinkCodec.buildShareMessage(
                                            gameId = gameId,
                                            level = level,
                                            seed = seed,
                                            challengerName = profile.displayName,
                                            score = 750,
                                            reactionMs = 680,
                                            accuracy = 85
                                        )
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(Intent.createChooser(send, "Sfida 1v1 AllenaMente"))
                                    }
                                )

                                2 -> ResultsDashboardScreen(
                                    profile = profile,
                                    sessions = sessions,
                                    dailyStats = dailyStats,
                                    badges = mergedBadges,
                                    isCloudSynced = !isProvisionalMode,
                                    balanceIndex = balanceInsight.balanceIndex,
                                    weeklyGoalTarget = weeklyGoalTarget,
                                    onSelectWeeklyGoalTarget = { days ->
                                        WeeklyGoalStore.setTargetDays(context, days)
                                        analytics.logPreferenceChanged("weekly_goal_days", days.toString())
                                    },
                                    coachState = coachUi,
                                    onRequestAiCoach = { force -> viewModel.requestAiCoachVerdict(forceRefresh = force) },
                                    onLaunchRecommendedGame = { recId ->
                                        viewModel.launchGame(
                                            gameId = recId,
                                            level = profile.unlockedLevelFor(recId),
                                            zenMode = profile.zenFlowMode,
                                            source = GameLaunchSource.AI_COACH
                                        )
                                    },
                                    onToggleDeepDive = { expanded ->
                                        analytics.logResultsDeepDiveToggled(expanded)
                                    },
                                    onShareNeuralPass = {
                                        analytics.logShare("neural_pass_png", "harmony_${balanceInsight.balanceIndex}")
                                    }
                                )
                            }
                        }

                        // First-launch Onboarding, Under-14 & Non-Clinical Terms Consent
                        val loadedProfile = (profileUi as UiState.Success).data
                        if (loadedProfile != null && !loadedProfile.termsAccepted) {
                            OnboardingTermsDialog(
                                initialName = loadedProfile.displayName,
                                onOpenLegal = { showPrivacyPolicy = true },
                                onComplete = { name, cohort, optInAnalytics ->
                                    viewModel.respondToAnalyticsConsent(optInAnalytics)
                                    viewModel.acceptOnboarding(name, cohort)
                                }
                            )
                        } else if (needsAnalyticsConsent) {
                            AnalyticsConsentDialog(
                                onAccept = { viewModel.respondToAnalyticsConsent(true) },
                                onReject = { viewModel.respondToAnalyticsConsent(false) },
                                onOpenPrivacyPolicy = { showPrivacyPolicy = true }
                            )
                        } else if (showCalibration) {
                            InitialCalibrationDialog(
                                onSkipToHome = { viewModel.skipCalibration() },
                                onCompleteCalibration = { l, m, r, e, spd ->
                                    viewModel.saveCalibrationScores(l, m, r, e, spd)
                                }
                            )
                        }
                    }
                }
            }
            }
        }
                }
            }
        }

        if (showTutorial) {
            AllenaMenteTutorialDialog(
                onDismiss = {
                    analytics.logTutorialComplete()
                    showTutorial = false
                }
            )
        }

        if (showFeedbackDialog) {
            UserFeedbackDialog(
                submitState = feedbackSubmitState,
                isProvisionalMode = isProvisionalMode,
                onSubmit = { category, message ->
                    viewModel.submitUserFeedback(
                        category = category,
                        rawMessage = message,
                        appVersion = BuildConfig.VERSION_NAME
                    )
                },
                onDismiss = {
                    showFeedbackDialog = false
                    viewModel.resetFeedbackState()
                }
            )
        }

        if (showRecoveryDialog) {
            RecoveryBreathingDialog(
                reasonIt = balanceInsight.recoveryReason,
                soundEnabled = profile.soundEnabled,
                nightCalm = currentStyle.nightCalmAudio,
                onLaunchCalmZenGame = {
                    showRecoveryDialog = false
                    viewModel.launchGame(
                        gameId = "social-empathy-lab",
                        level = profile.unlockedLevelFor("social-empathy-lab"),
                        zenMode = true,
                        source = GameLaunchSource.HOME_RECOMMENDATION
                    )
                },
                onDismiss = { showRecoveryDialog = false }
            )
        }

        if (showWeeklyTournamentSheet) {
            WeeklyTournamentSheet(
                profile = profile,
                onLaunchTournamentGame = { spec ->
                    showWeeklyTournamentSheet = false
                    viewModel.launchTournamentGame(spec)
                },
                onDismiss = { showWeeklyTournamentSheet = false }
            )
        }

        if (showSettings) {
            SettingsBottomSheet(
                profile = profile,
                userEmail = userEmail,
                badges = mergedBadges,
                isCloudSynced = !isProvisionalMode,
                themeMode = globalThemeState.themeMode,
                onSelectThemeMode = { mode ->
                    themeManager.setThemeMode(mode)
                    analytics.logPreferenceChanged("theme_mode", mode.name)
                },
                generationalPreset = globalThemeState.preset,
                onSelectGenerationalPreset = { preset ->
                    themeManager.setPreset(preset)
                    analytics.logPreferenceChanged("generational_preset", preset.name)
                    if (preset.preferZenDefault && !profile.zenFlowMode) {
                        viewModel.updatePreferences(zenFlowMode = true)
                    }
                },
                selectedSoundscape = selectedSoundscape,
                onSelectSoundscape = { scape ->
                    FocusSoundscapeEngine.selectSoundscape(context, scape)
                    analytics.logPreferenceChanged("focus_soundscape", scape.name)
                },
                onDismiss = { showSettings = false },
                onSelectTheme = { theme ->
                    themeManager.setAppTheme(theme)
                    viewModel.updatePreferences(theme = theme)
                },
                onSelectMascot = { mascot -> viewModel.updatePreferences(mascot = mascot) },
                onToggleSound = { enabled -> viewModel.updatePreferences(soundEnabled = enabled) },
                hapticsEnabled = hapticsEnabled,
                onToggleHaptics = { enabled ->
                    HapticsHelper.setEnabled(context, enabled)
                    analytics.logPreferenceChanged("haptics_enabled", enabled.toString())
                },
                onToggleZenMode = { enabled -> viewModel.updatePreferences(zenFlowMode = enabled) },
                onToggleReminder = { enabled -> viewModel.updatePreferences(reminderEnabled = enabled) },
                onSelectReminderTime = { h, m ->
                    viewModel.updatePreferences(reminderHour = h, reminderMinute = m)
                },
                analyticsEnabled = analyticsEnabled,
                onToggleAnalytics = { enabled -> viewModel.setAnalyticsEnabled(enabled) },
                onOpenTutorial = {
                    showSettings = false
                    analytics.logTutorialBegin()
                    showTutorial = true
                },
                onOpenPrivacyPolicy = {
                    showSettings = false
                    showPrivacyPolicy = true
                },
                onExportGdprJson = {
                    analytics.logShare("gdpr_export_json", "user_data")
                    viewModel.exportUserDataJson { json ->
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "AllenaMente Export GDPR JSON")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(send, "Esporta Dati JSON AllenaMente"))
                    }
                },
                onConfirmFullReset = {
                    showSettings = false
                    viewModel.deleteAllUserData(onDeleted = onSignOut)
                },
                onSignOut = {
                    showSettings = false
                    onSignOut()
                }
            )
        }
        }
    }
}
