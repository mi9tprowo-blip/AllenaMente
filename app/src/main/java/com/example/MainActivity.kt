package com.example

import android.content.Intent
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.outlined.Today
import com.example.ui.components.ProfileAvatarButton
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TrainScreen
import com.example.ui.screens.TodayScreen
import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.GdprExportSharer
import com.example.data.local.LocalDataCleaner
import com.example.data.local.LocalProgressStore
import com.example.ui.components.ExpressiveLoading
import com.example.ui.components.ShapeShiftingContainer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.DuelChallenge
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.screens.InitialCalibrationDialog
import com.example.ui.screens.OnboardingTermsDialog
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.theme.AllenaMenteTheme
import com.example.ui.theme.GlobalThemeManager
import com.example.ui.theme.LocalStyleTokens
import com.example.ui.theme.ProvideAdaptiveLayout
import com.example.viewmodel.ActiveGameLaunch
import com.example.viewmodel.AllenaMenteViewModel
import com.example.widget.AllenaMenteMicroSparkWidget
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val SESSION_PREFS_NAME = "allenamente_session_prefs"
private const val KEY_OFFLINE_MODE = "offline_mode"
private const val PROVISIONAL_SESSION_KEY = "provisional_local_session"

private data class MainNavTab(
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String
)

private val MainNavTabs = listOf(
    MainNavTab(R.string.nav_home, Icons.Outlined.Today, Icons.Rounded.Today, "tab_home"),
    MainNavTab(R.string.nav_exercises, Icons.Outlined.FitnessCenter, Icons.Rounded.FitnessCenter, "tab_exercises"),
    MainNavTab(R.string.nav_results, Icons.Outlined.Insights, Icons.Rounded.Insights, "tab_results")
)

private sealed interface ShellDestination {
    data object Privacy : ShellDestination
    data object Profile : ShellDestination
    data class Game(val launch: ActiveGameLaunch) : ShellDestination
    data object Main : ShellDestination
}

class MainActivity : ComponentActivity() {

    private var deepLinkDuelState by mutableStateOf<DuelChallenge?>(null)
    private var pendingMicroSparkGameId by mutableStateOf<String?>(null)
    private var pendingOpenDailyCircuit by mutableStateOf(false)
    private var pendingOpenTournament by mutableStateOf(false)
    private var pendingOpenWeeklyStory by mutableStateOf(false)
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
        com.example.engine.TrainingPreferencesStore.load(applicationContext)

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
                onConsumeOpenDailyCircuit = { pendingOpenDailyCircuit = false },
                incomingOpenTournament = pendingOpenTournament,
                onConsumeOpenTournament = { pendingOpenTournament = false },
                incomingOpenWeeklyStory = pendingOpenWeeklyStory,
                onConsumeOpenWeeklyStory = { pendingOpenWeeklyStory = false }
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
            intent.removeExtra(AllenaMenteMicroSparkWidget.EXTRA_LAUNCH_MICRO_SPARK)
            intent.removeExtra(AllenaMenteMicroSparkWidget.EXTRA_MICRO_SPARK_GAME_ID)
        }
        if (intent.getBooleanExtra(ReminderHelper.EXTRA_OPEN_DAILY_CIRCUIT, false) ||
            intent.getBooleanExtra(ReminderHelper.EXTRA_OPEN_DAILY_CIRCUIT_SHORTCUT, false)
        ) {
            pendingOpenDailyCircuit = true
            intent.removeExtra(ReminderHelper.EXTRA_OPEN_DAILY_CIRCUIT)
            intent.removeExtra(ReminderHelper.EXTRA_OPEN_DAILY_CIRCUIT_SHORTCUT)
        }
        if (intent.getBooleanExtra(ReminderHelper.EXTRA_OPEN_TOURNAMENT, false)) {
            pendingOpenTournament = true
            intent.removeExtra(ReminderHelper.EXTRA_OPEN_TOURNAMENT)
        }
        if (intent.getBooleanExtra(ReminderHelper.EXTRA_OPEN_WEEKLY_STORY, false)) {
            pendingOpenWeeklyStory = true
            intent.removeExtra(ReminderHelper.EXTRA_OPEN_WEEKLY_STORY)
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
    onConsumeOpenDailyCircuit: () -> Unit,
    incomingOpenTournament: Boolean,
    onConsumeOpenTournament: () -> Unit,
    incomingOpenWeeklyStory: Boolean,
    onConsumeOpenWeeklyStory: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeManager = remember(context) { GlobalThemeManager.getInstance(context) }
    val globalThemeState by themeManager.state.collectAsStateWithLifecycle()
    val googleSignInHelper = remember(context) { GoogleSignInHelper(context) }
    val firebaseReady = remember(googleSignInHelper) { googleSignInHelper.isFirebaseReady }

    var currentUser by remember { mutableStateOf(googleSignInHelper.currentUser) }
    // Remember the "senza account" choice across process restarts (before, the user had to pick
    // "Continua senza account" again on every cold start even though the data was on device).
    val sessionPrefs = remember(context) {
        context.getSharedPreferences(SESSION_PREFS_NAME, android.content.Context.MODE_PRIVATE)
    }
    var isProvisionalMode by remember {
        mutableStateOf(sessionPrefs.getBoolean(KEY_OFFLINE_MODE, false))
    }
    LaunchedEffect(isProvisionalMode) {
        sessionPrefs.edit().putBoolean(KEY_OFFLINE_MODE, isProvisionalMode).apply()
    }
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
            useDynamicColor = globalThemeState.useDynamicColor,
            themeManager = themeManager
        ) {
            ProvideAdaptiveLayout {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when {
                        showAuthPrivacyPolicy -> {
                            PrivacyPolicyScreen(onBack = { showAuthPrivacyPolicy = false })
                        }
                        !checkedAutoSignIn -> {
                            ExpressiveLoading(label = null)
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
                        val localOnly = provisionalActive || !firebaseReady
                        AllenaMenteViewModel(
                            repository = repo,
                            aiCoachService = AiCoachService(),
                            currentUserId = sessionKey,
                            googleDisplayName = user?.displayName,
                            isProvisionalMode = localOnly,
                            analytics = analytics,
                            localStore = LocalProgressStore(app)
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
                incomingOpenTournament = incomingOpenTournament,
                onConsumeOpenTournament = onConsumeOpenTournament,
                incomingOpenWeeklyStory = incomingOpenWeeklyStory,
                onConsumeOpenWeeklyStory = onConsumeOpenWeeklyStory,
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
    incomingOpenTournament: Boolean,
    onConsumeOpenTournament: () -> Unit,
    incomingOpenWeeklyStory: Boolean,
    onConsumeOpenWeeklyStory: () -> Unit,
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
    val pendingLocalImport by viewModel.pendingLocalImport.collectAsStateWithLifecycle()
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
    // Saved across rotation / theme changes (it used to reset to Home every time).
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Home, 1=Esercizi, 2=Risultati
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showTutorial by remember { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showWeeklyTournamentSheet by rememberSaveable { mutableStateOf(false) }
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
        }
    }

    // The widget mirrors the real persisted state (rings of *today*, streak, speed index).
    LaunchedEffect(profileUi, todayStat?.completedRingsCount, profile.currentStreak, profile.speedIndex) {
        if (profileUi is UiState.Success) {
            AllenaMenteMicroSparkWidget.saveSnapshotAndRefresh(
                context = context,
                ringsDone = todayStat?.completedRingsCount ?: 0,
                streak = profile.currentStreak,
                speedIndex = profile.speedIndex
            )
        }
    }

    // Passive Firestore backfill for any milestones already achieved by the user
    // and keep a lightweight weekly summary snapshot ready for cloud users on Sunday.
    LaunchedEffect(profileUi, sessionsUi, dailyStatsUi, badgesUi) {
        if (profileUi is UiState.Success &&
            sessionsUi is UiState.Success &&
            dailyStatsUi is UiState.Success &&
            badgesUi is UiState.Success
        ) {
            val story = com.example.engine.WeeklyStoryEngine.generate(
                profile = profile,
                sessions = sessions,
                dailyStats = dailyStats,
                balanceIndex = balanceInsight.balanceIndex,
                isEnglish = java.util.Locale.getDefault().language == "en"
            )
            ReminderHelper.syncWeeklySummarySnapshot(
                context = context,
                headline = story.headlineIt,
                narrative = story.narrativeIt,
                sessionsThisWeek = story.sessionsThisWeek
            )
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

    LaunchedEffect(incomingOpenTournament, profileUi) {
        if (incomingOpenTournament && profileUi is UiState.Success) {
            showWeeklyTournamentSheet = true
            onConsumeOpenTournament()
        }
    }

    LaunchedEffect(incomingOpenWeeklyStory, profileUi) {
        if (incomingOpenWeeklyStory && profileUi is UiState.Success) {
            selectedTab = 2
            onConsumeOpenWeeklyStory()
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
            activeGame != null -> "game_${activeGame?.gameId}" to "GameSessionScreen"
            showTutorial -> "tutorial_dialog" to "AllenaMenteTutorialDialog"
            showFeedbackDialog -> "feedback_dialog" to "UserFeedbackDialog"
            showSettings -> "profile" to "ProfileScreen"
            !loadedTermsAccepted -> "onboarding_terms" to "OnboardingTermsDialog"
            showCalibration -> "initial_calibration" to "InitialCalibrationDialog"
            selectedTab == 0 -> "today" to "TodayScreen"
            selectedTab == 1 -> "train" to "TrainScreen"
            else -> "progress" to "ProgressScreen"
        }
        analytics.logScreenView(screenName, screenClass)
    }

    LaunchedEffect(snackbarMsg) {
        val message = snackbarMsg
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    AllenaMenteTheme(
        appTheme = globalThemeState.appTheme,
        themeMode = globalThemeState.themeMode,
        preset = globalThemeState.preset,
        useDynamicColor = globalThemeState.useDynamicColor,
        themeManager = themeManager
    ) {
        ProvideAdaptiveLayout { adaptive ->
        val currentStyle = LocalStyleTokens.current

        val currentGame = activeGame
        val shellDestination: ShellDestination = when {
            showPrivacyPolicy -> ShellDestination.Privacy
            currentGame != null -> ShellDestination.Game(currentGame)
            showSettings -> ShellDestination.Profile
            else -> ShellDestination.Main
        }

        // Back: Privacy -> app, secondary tab -> Home (the game screen handles its own Back).
        BackHandler(enabled = showPrivacyPolicy) { showPrivacyPolicy = false }
        BackHandler(enabled = !showPrivacyPolicy && !showSettings && currentGame == null && selectedTab != 0) { selectedTab = 0 }

        val motion = MaterialTheme.motionScheme
        AnimatedContent(
            targetState = shellDestination,
            contentKey = { it::class },
            transitionSpec = {
                (fadeIn(motion.defaultEffectsSpec()) +
                    scaleIn(initialScale = 0.92f, animationSpec = motion.slowSpatialSpec()))
                    .togetherWith(
                        fadeOut(motion.fastEffectsSpec()) +
                            scaleOut(targetScale = 1.04f, animationSpec = motion.fastSpatialSpec())
                    )
            },
            label = "shell_to_game_transition"
        ) { destination ->
            when (destination) {
                is ShellDestination.Privacy -> {
                    PrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
                }

                is ShellDestination.Profile -> {
                    ProfileScreen(
                        profile = profile,
                        userEmail = userEmail,
                        isCloudSynced = !isProvisionalMode,
                        themeMode = globalThemeState.themeMode,
                        onSelectThemeMode = { mode ->
                            themeManager.setThemeMode(mode)
                            analytics.logPreferenceChanged("theme_mode", mode.name)
                        },
                        useDynamicColor = globalThemeState.useDynamicColor,
                        onToggleDynamicColor = { enabled ->
                            themeManager.setUseDynamicColor(enabled)
                            analytics.logPreferenceChanged("dynamic_color", enabled.toString())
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
                        onBack = { showSettings = false },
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
                        onSelectReminderTime = { h, m -> viewModel.updatePreferences(reminderHour = h, reminderMinute = m) },
                        analyticsEnabled = analyticsEnabled,
                        onToggleAnalytics = { enabled -> viewModel.setAnalyticsEnabled(enabled) },
                        onOpenTutorial = {
                            analytics.logTutorialBegin()
                            showTutorial = true
                        },
                        onOpenFeedback = {
                            viewModel.resetFeedbackState()
                            showFeedbackDialog = true
                        },
                        onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                        onExportGdprJson = {
                            analytics.logShare("gdpr_export_json", "user_data")
                            viewModel.exportUserDataJson { json ->
                                // Shared as a file via FileProvider: large exports passed as EXTRA_TEXT
                                // crashed with TransactionTooLargeException.
                                runCatching { GdprExportSharer.share(context, json) }
                                    .onFailure { viewModel.showMessage("Impossibile preparare il file di esportazione.") }
                            }
                        },
                        onImportOfflineJson = { rawJson ->
                            val imported = viewModel.importOfflineBackupJson(rawJson)
                            if (imported < 0) {
                                viewModel.showMessage(context.getString(R.string.offline_import_error))
                            }
                        },
                        onConfirmFullReset = {
                            showSettings = false
                            viewModel.deleteAllUserData(onDeleted = {
                                LocalDataCleaner.clearAll(context)
                                onSignOut()
                            })
                        },
                        onSignOut = {
                            showSettings = false
                            onSignOut()
                        }
                    )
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
                            val keepCompetitiveContext = newSeed == currentGame.seed
                            viewModel.launchGame(
                                gameId = currentGame.gameId,
                                level = currentGame.level,
                                zenMode = currentGame.zenMode,
                                customSeed = newSeed,
                                duelChallenge = if (keepCompetitiveContext) currentGame.duelChallenge else null,
                                dailyCircuitStage = currentGame.dailyCircuitStage,
                                dailyCircuitTotalStages = currentGame.dailyCircuitTotalStages,
                                tournamentSpec = if (keepCompetitiveContext) currentGame.tournamentSpec else null,
                                isMicroSpark = currentGame.isMicroSpark,
                                isPracticeMode = currentGame.isPracticeMode,
                                customCircuitLabel = currentGame.customCircuitLabel,
                                source = GameLaunchSource.REPLAY
                            )
                        },
                        onNextLevel = { nextLevel ->
                            viewModel.launchGame(
                                gameId = currentGame.gameId,
                                level = nextLevel,
                                zenMode = currentGame.zenMode,
                                customSeed = currentGame.seed + 137,
                                isMicroSpark = currentGame.isMicroSpark,
                                source = GameLaunchSource.REPLAY
                            )
                        },
                        onExit = { viewModel.exitActiveGame() }
                    )
                }

                is ShellDestination.Main -> {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!adaptive.useNavigationRail) {
                    // Expressive Bento floating rounded pill navigation bar.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 6.dp,
                            shadowElevation = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MainNavTabs.forEachIndexed { index, tab ->
                                    val isSelected = selectedTab == index
                                    val containerColor by androidx.compose.animation.animateColorAsState(
                                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "nav_pill_bg_$index"
                                    )
                                    val contentColor by androidx.compose.animation.animateColorAsState(
                                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "nav_pill_fg_$index"
                                    )
                                    val iconScale by androidx.compose.animation.core.animateFloatAsState(
                                        targetValue = if (isSelected) 1.08f else 0.96f,
                                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                        label = "nav_icon_scale_$index"
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = containerColor,
                                        onClick = { selectedTab = index },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag(tab.testTag)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                                                contentDescription = null,
                                                tint = contentColor,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .graphicsLayer {
                                                        scaleX = iconScale
                                                        scaleY = iconScale
                                                    }
                                            )
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = contentColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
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
                    // Material 3 Expressive wide navigation rail with a shape-shifting brand mark.
                    WideNavigationRail(
                        header = {
                            ShapeShiftingContainer(
                                shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                periodMs = 3200,
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 12.dp)
                                    .size(52.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = stringResource(R.string.app_name),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        },
                        modifier = Modifier.testTag("adaptive_navigation_rail")
                    ) {
                        MainNavTabs.forEachIndexed { index, tab ->
                            WideNavigationRailItem(
                                railExpanded = false,
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        if (selectedTab == index) tab.selectedIcon else tab.icon,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                        ProfileAvatarButton(profile.displayName) { showSettings = true }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                when (profileUi) {
                    is UiState.Loading, is UiState.Idle -> {
                        ExpressiveLoading(label = stringResource(R.string.loading_profile))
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
                        val loadedProfile = (profileUi as UiState.Success).data
                        if (loadedProfile == null) {
                            ExpressiveLoading(label = stringResource(R.string.loading_profile))
                        } else {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                // Lightweight shared-axis X driven by the expressive spring motion scheme.
                                val direction = if (targetState > initialState) 1 else -1
                                (fadeIn(motion.fastEffectsSpec()) +
                                    slideInHorizontally(motion.fastSpatialSpec()) { it / 16 * direction })
                                    .togetherWith(
                                        fadeOut(motion.fastEffectsSpec()) +
                                            slideOutHorizontally(motion.fastSpatialSpec()) { -it / 16 * direction }
                                    )
                            },
                            label = "main_tab_shared_axis"
                        ) { tab ->
                            when (tab) {
                                0 -> TodayScreen(
                                    profile = profile,
                                    todayStat = todayStat,
                                    todayDateKey = viewModel.todayDateKey,
                                    pendingDuel = pendingDuel,
                                    balanceInsight = balanceInsight,
                                    energyCheckIn = energyCheckIn,
                                    weeklyGoalProgress = weeklyGoalProgress,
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
                                    onOpenRecoveryBreak = { showRecoveryDialog = true },
                                    onOpenCalibration = { viewModel.openCalibration() },
                                    onSkipCalibration = { viewModel.skipCalibration() },
                                    onOpenProfile = { showSettings = true }
                                )

                                1 -> TrainScreen(
                                    profile = profile,
                                    sessions = sessions,
                                    favoriteGameIds = favoriteGameIds,
                                    programProgress = programProgress,
                                    onSelectProgram = { chosen ->
                                        programProgress = GuidedProgramStore.selectProgram(context, chosen)
                                        if (chosen.preferZen && !profile.zenFlowMode) {
                                            viewModel.updatePreferences(zenFlowMode = true)
                                            viewModel.showMessage("Modalità senza timer attivata per il percorso \"${chosen.titleIt}\".")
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
                                    onToggleFavorite = { gameId -> FavoritesStore.toggleFavorite(context, gameId) },
                                    onLaunchFavoriteCircuit = { favIds ->
                                        viewModel.launchCustomCircuit(favIds, profile, label = "Preferiti")
                                    },
                                    onOpenWeeklyTournament = { showWeeklyTournamentSheet = true },
                                    onLaunchMicroSpark = {
                                        val sparkGame = AllenaMenteMicroSparkWidget.dailySparkForToday().first
                                        viewModel.launchMicroSpark(sparkGame, profile)
                                    },
                                    onLaunchGame = { gameId, level, zen ->
                                        viewModel.launchGame(gameId = gameId, level = level, zenMode = zen, source = GameLaunchSource.GYM_CATALOG)
                                    },
                                    onLaunchPractice = { gameId, level -> viewModel.launchPracticeGame(gameId, level) },
                                    onShareDuelChallenge = { gameId, level ->
                                        analytics.logShare("duel_challenge", "${gameId}_lv$level")
                                        val seed = Mulberry32.seedFor(gameId, level, (System.currentTimeMillis() and 0xFFFFFF).toInt())
                                        // Open challenge: no score yet (it used to send a fake 750 pt record).
                                        val msg = DuelLinkCodec.buildShareMessage(
                                            gameId = gameId,
                                            level = level,
                                            seed = seed,
                                            challengerName = profile.displayName,
                                            score = 0,
                                            reactionMs = 0,
                                            accuracy = 0
                                        )
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(Intent.createChooser(send, "Sfida un amico"))
                                    },
                                    onOpenProfile = { showSettings = true }
                                )

                                2 -> ProgressScreen(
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
                                    onShareCard = { analytics.logShare("neural_pass_png", "harmony_${balanceInsight.balanceIndex}") },
                                    onOpenProfile = { showSettings = true }
                                )
                            }
                        }

                        // First-launch Onboarding, Under-14 & Non-Clinical Terms Consent
                        if (!loadedProfile.termsAccepted) {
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
                        } else if (pendingLocalImport != null) {
                            val localCount = pendingLocalImport?.sessions?.size ?: 0
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = {},
                                title = { Text(stringResource(R.string.local_import_title)) },
                                text = { Text(stringResource(R.string.local_import_body, localCount)) },
                                confirmButton = {
                                    androidx.compose.material3.Button(
                                        onClick = { viewModel.confirmLocalImport() },
                                        shapes = androidx.compose.material3.ButtonDefaults.shapes(),
                                        modifier = Modifier.testTag("confirm_local_import_button")
                                    ) {
                                        Text(stringResource(R.string.local_import_confirm))
                                    }
                                },
                                dismissButton = {
                                    androidx.compose.material3.TextButton(
                                        onClick = { viewModel.dismissLocalImport() },
                                        modifier = Modifier.testTag("dismiss_local_import_button")
                                    ) {
                                        Text(stringResource(R.string.local_import_dismiss))
                                    }
                                }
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

        }
    }
}
