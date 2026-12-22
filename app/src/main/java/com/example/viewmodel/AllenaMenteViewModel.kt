package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiCoachService
import com.example.data.firebase.AllenaMenteRepository
import com.example.data.firebase.AnalyticsTracker
import com.example.data.firebase.GameLaunchSource
import com.example.data.firebase.NoOpAnalyticsTracker
import com.example.data.model.AGE_COHORTS
import com.example.data.model.AppTheme
import com.example.data.model.CoachVerdict
import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.DuelChallenge
import com.example.data.model.FeedbackCategory
import com.example.data.model.GAMES_CATALOG
import com.example.data.model.MascotType
import com.example.data.model.SessionResult
import com.example.data.model.TrainingSession
import com.example.data.model.UiState
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import com.example.engine.AchievementBadge
import com.example.engine.CognitiveBalanceEngine
import com.example.engine.EnergyCheckIn
import com.example.engine.HabitAndAchievementsEngine
import com.example.engine.WeeklyTournamentSpec
import com.example.engine.ProgressionCalculator
import com.example.data.local.LocalProgressStore
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val VM_TAG = "AllenaMenteVM"

data class ActiveGameLaunch(
    val gameId: String,
    val level: Int,
    val seed: Int,
    val zenMode: Boolean,
    val duelChallenge: DuelChallenge? = null,
    val dailyCircuitStage: Int? = null, // 0..(dailyCircuitTotalStages-1)
    val dailyCircuitTotalStages: Int = 4,
    val tournamentSpec: WeeklyTournamentSpec? = null,
    val isMicroSpark: Boolean = false,
    val isPracticeMode: Boolean = false,
    val previousBestScore: Int = 0,
    val previousAvgScore: Int = 0,
    val customCircuitLabel: String? = null
)

class AllenaMenteViewModel(
    private val repository: AllenaMenteRepository?,
    private val aiCoachService: AiCoachService,
    val currentUserId: String,
    private val googleDisplayName: String?,
    val isProvisionalMode: Boolean = false,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
    private val localStore: LocalProgressStore? = null
) : ViewModel() {

    private val useLocalOnly: Boolean = isProvisionalMode || repository == null

    private val _analyticsEnabled = MutableStateFlow(analytics.isCollectionEnabled)
    val analyticsEnabled: StateFlow<Boolean> = _analyticsEnabled.asStateFlow()

    private val _needsAnalyticsConsent = MutableStateFlow(!analytics.hasUserMadeConsentChoice)
    val needsAnalyticsConsent: StateFlow<Boolean> = _needsAnalyticsConsent.asStateFlow()

    fun respondToAnalyticsConsent(accepted: Boolean) {
        analytics.recordConsentChoice(accepted)
        _analyticsEnabled.value = analytics.isCollectionEnabled
        _needsAnalyticsConsent.value = false
    }

    fun setAnalyticsEnabled(enabled: Boolean) {
        analytics.setCollectionEnabled(enabled)
        _analyticsEnabled.value = analytics.isCollectionEnabled
        _needsAnalyticsConsent.value = false
    }

    /**
     * Today's `yyyy-MM-dd` key, evaluated on every access so sessions played after midnight land
     * on the correct day even if the app stayed open (it used to be frozen at ViewModel creation).
     */
    val todayDateKey: String
        get() = ProgressionCalculator.dateKey()

    private val storedSnapshot = if (useLocalOnly) localStore?.load() else null

    private fun defaultLocalProfile() = UserProfile(
        id = currentUserId,
        userId = currentUserId,
        displayName = googleDisplayName?.takeIf { it.isNotBlank() } ?: DEFAULT_LOCAL_NAME,
        termsAccepted = true,
        calibrationCompleted = false,
        unlockedLevels = GAMES_CATALOG.associate { it.id to 1L }
    )

    // Offline ("senza account") state: never hits Firestore; persisted on device via LocalProgressStore.
    private val localProfile = MutableStateFlow<UiState<UserProfile?>>(
        UiState.Success(
            ProgressionCalculator.streakOnAppOpen(
                profile = storedSnapshot?.profile ?: defaultLocalProfile(),
                todayKey = ProgressionCalculator.dateKey(),
                monthKey = ProgressionCalculator.monthKey()
            )
        )
    )
    private val localSessions = MutableStateFlow<UiState<List<TrainingSession>>>(
        UiState.Success(storedSnapshot?.sessions.orEmpty())
    )
    private val localDailyStats = MutableStateFlow<UiState<List<DailyStat>>>(
        UiState.Success(storedSnapshot?.dailyStats.orEmpty())
    )
    private val localBadges = MutableStateFlow<UiState<List<UserBadge>>>(
        UiState.Success(storedSnapshot?.badges.orEmpty())
    )

    private fun persistLocal() {
        val store = localStore ?: return
        (localProfile.value as? UiState.Success)?.data?.let(store::saveProfile)
        store.saveSessions((localSessions.value as? UiState.Success)?.data.orEmpty())
        store.saveDailyStats((localDailyStats.value as? UiState.Success)?.data.orEmpty())
        store.saveBadges((localBadges.value as? UiState.Success)?.data.orEmpty())
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.asUiStateFlow(
        errorLogLabel: String,
        fallbackErrorMessage: String
    ): StateFlow<UiState<T>> = this
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(VM_TAG, "Error observing $errorLogLabel", root)
            emit(UiState.Error(root.localizedMessage ?: fallbackErrorMessage))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Two-tier Flow error unwrapping (Firestore when authenticated, persisted local state when offline)
    val profileState: StateFlow<UiState<UserProfile?>> = if (useLocalOnly) {
        localProfile.asStateFlow()
    } else {
        repository!!.observeUserProfile(currentUserId)
            .asUiStateFlow("profile", "Errore nel caricamento profilo.")
    }

    val sessionsState: StateFlow<UiState<List<TrainingSession>>> = if (useLocalOnly) {
        localSessions.asStateFlow()
    } else {
        repository!!.observeRecentSessions(currentUserId)
            .asUiStateFlow("sessions", "Errore nel caricamento sessioni.")
    }

    val dailyStatsState: StateFlow<UiState<List<DailyStat>>> = if (useLocalOnly) {
        localDailyStats.asStateFlow()
    } else {
        repository!!.observeDailyStats(currentUserId)
            .asUiStateFlow("daily stats", "Errore nel caricamento statistiche.")
    }

    val badgesState: StateFlow<UiState<List<UserBadge>>> = if (useLocalOnly) {
        localBadges.asStateFlow()
    } else {
        repository!!.observeBadges(currentUserId)
            .asUiStateFlow("badges", "Errore nel caricamento badge.")
    }

    private val _newlyUnlockedBadges = MutableStateFlow<List<AchievementBadge>>(emptyList())
    val newlyUnlockedBadges: StateFlow<List<AchievementBadge>> = _newlyUnlockedBadges.asStateFlow()

    private val inFlightBadgeIds = mutableSetOf<String>()

    private val _coachState = MutableStateFlow<UiState<CoachVerdict>>(UiState.Idle)
    val coachState: StateFlow<UiState<CoachVerdict>> = _coachState.asStateFlow()

    private val _feedbackSubmitState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val feedbackSubmitState: StateFlow<UiState<String>> = _feedbackSubmitState.asStateFlow()

    private val _activeGame = MutableStateFlow<ActiveGameLaunch?>(null)
    val activeGame: StateFlow<ActiveGameLaunch?> = _activeGame.asStateFlow()

    private val _lastResult = MutableStateFlow<SessionResult?>(null)
    val lastResult: StateFlow<SessionResult?> = _lastResult.asStateFlow()

    private val _pendingDuel = MutableStateFlow<DuelChallenge?>(null)
    val pendingDuel: StateFlow<DuelChallenge?> = _pendingDuel.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showCalibrationModal = MutableStateFlow(false)
    val showCalibrationModal: StateFlow<Boolean> = _showCalibrationModal.asStateFlow()

    private val _energyCheckIn = MutableStateFlow(EnergyCheckIn.suggestedForHour())
    val energyCheckIn: StateFlow<EnergyCheckIn> = _energyCheckIn.asStateFlow()

    private val _pendingLocalImport = MutableStateFlow(
        if (!useLocalOnly) localStore?.load()?.takeIf { it.hasProgress() } else null
    )
    val pendingLocalImport: StateFlow<LocalProgressStore.Snapshot?> = _pendingLocalImport.asStateFlow()

    fun confirmLocalImport() {
        val snapshot = _pendingLocalImport.value ?: return
        val cloudProfile = (profileState.value as? UiState.Success)?.data ?: return
        if (useLocalOnly) return
        viewModelScope.launch {
            val res = repository!!.importLocalProgress(currentUserId, cloudProfile, snapshot)
            res.onSuccess { count ->
                localStore?.clear()
                _pendingLocalImport.value = null
                _snackbarMessage.value = "Importazione completata ($count elementi uniti)."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Impossibile importare i progressi locali."
            }
        }
    }

    fun dismissLocalImport() {
        localStore?.clear()
        _pendingLocalImport.value = null
    }

    fun selectEnergyCheckIn(checkIn: EnergyCheckIn) {
        _energyCheckIn.value = checkIn
        analytics.logPreferenceChanged("energy_checkin", checkIn.name)
    }

    private var activeCircuitQueue: List<String> = emptyList()
    private var activeCircuitCustomLabel: String? = null

    // Daily circuit games adapted by active EnergyCheckIn
    fun currentCircuitGameIds(): List<String> = _energyCheckIn.value.circuitGameIds()

    init {
        if (!useLocalOnly) {
            viewModelScope.launch {
                val res = repository!!.ensureProfileExists(currentUserId, googleDisplayName)
                res.onFailure { err ->
                    _snackbarMessage.value = "Sync iniziale: ${err.localizedMessage ?: "modalità offline attiva"}"
                }
            }
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearNewlyUnlockedBadges() {
        _newlyUnlockedBadges.value = emptyList()
    }

    fun resetFeedbackState() {
        _feedbackSubmitState.value = UiState.Idle
    }

    fun submitUserFeedback(
        category: FeedbackCategory,
        rawMessage: String,
        appVersion: String
    ) {
        val trimmed = rawMessage.trim()
        if (trimmed.length < 5) {
            _feedbackSubmitState.value = UiState.Error("Inserisci almeno 5 caratteri per descrivere il tuo feedback.")
            return
        }
        if (trimmed.length > 1000) {
            _feedbackSubmitState.value = UiState.Error("Il messaggio può contenere al massimo 1000 caratteri.")
            return
        }
        if (useLocalOnly) {
            _feedbackSubmitState.value = UiState.Error(
                "Accedi con Google per inviare il feedback direttamente al team di sviluppo."
            )
            return
        }

        val profile = (profileState.value as? UiState.Success)?.data
        val uid = profile?.userId?.takeIf { it.isNotBlank() } ?: currentUserId
        val displayName = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Esploratore"

        viewModelScope.launch {
            _feedbackSubmitState.value = UiState.Loading
            val res = repository!!.submitFeedback(
                userId = uid,
                displayName = displayName,
                category = category,
                message = trimmed,
                appVersion = appVersion
            )
            res.onSuccess { docId ->
                _feedbackSubmitState.value = UiState.Success(docId)
                _snackbarMessage.value = "Grazie! Il tuo feedback è stato inviato al team di sviluppo."
            }.onFailure { err ->
                _feedbackSubmitState.value = UiState.Error(
                    err.localizedMessage ?: "Impossibile inviare il feedback al momento. Riprova."
                )
            }
        }
    }

    fun syncMilestoneBadges(
        profile: UserProfile,
        sessions: List<TrainingSession>,
        dailyStats: List<DailyStat>,
        balanceIndex: Int,
        notifySessionBanner: Boolean = false
    ) {
        val persisted = (badgesState.value as? UiState.Success)?.data ?: return
        val evaluated = HabitAndAchievementsEngine.evaluateAchievements(
            profile = profile,
            sessions = sessions,
            dailyStats = dailyStats,
            balanceIndex = balanceIndex
        )
        val newlyEarned = HabitAndAchievementsEngine.findNewlyUnlockedBadges(evaluated, persisted)
            .filter { it.id !in inFlightBadgeIds }
        if (newlyEarned.isEmpty()) return

        if (useLocalOnly) {
            val nowTs = Timestamp.now()
            val added = newlyEarned.map { badge ->
                UserBadge(
                    id = badge.id,
                    userId = currentUserId,
                    badgeId = badge.id,
                    titleIt = badge.titleIt,
                    tier = badge.tier.name,
                    category = badge.category.name,
                    milestoneValue = badge.currentValue,
                    unlockedAt = nowTs
                )
            }
            val currentList = (localBadges.value as? UiState.Success)?.data.orEmpty()
            localBadges.value = UiState.Success(added + currentList)
            persistLocal()
            if (notifySessionBanner) {
                _newlyUnlockedBadges.value = newlyEarned.map {
                    it.copy(unlocked = true, unlockedAtEpochMs = nowTs.toDate().time, storedInCloud = false)
                }
            }
            return
        }

        val idsToSync = newlyEarned.map { it.id }
        inFlightBadgeIds.addAll(idsToSync)
        if (notifySessionBanner) {
            _newlyUnlockedBadges.value = newlyEarned.map {
                it.copy(unlocked = true, unlockedAtEpochMs = System.currentTimeMillis(), storedInCloud = true)
            }
        }
        viewModelScope.launch {
            val uid = profile.userId.ifBlank { currentUserId }
            val res = repository!!.unlockBadges(uid, newlyEarned)
            res.onFailure {
                inFlightBadgeIds.removeAll(idsToSync.toSet())
            }
        }
    }

    fun setIncomingDuel(duel: DuelChallenge?) {
        _pendingDuel.value = duel
    }

    fun openCalibration() {
        _showCalibrationModal.value = true
    }

    fun closeCalibration() {
        _showCalibrationModal.value = false
    }

    private fun updateLocalProfile(transform: (UserProfile) -> UserProfile) {
        val current = (localProfile.value as? UiState.Success)?.data ?: return
        localProfile.value = UiState.Success(transform(current))
        persistLocal()
    }

    fun acceptOnboarding(displayName: String, ageCohort: String) {
        val safeCohort = if (ageCohort in AGE_COHORTS) ageCohort else "25-34"
        if (useLocalOnly) {
            val safeName = displayName.trim().take(50).ifBlank { DEFAULT_LOCAL_NAME }
            updateLocalProfile { it.copy(displayName = safeName, ageCohort = safeCohort, termsAccepted = true) }
            analytics.logOnboardingCompleted(safeCohort)
            _showCalibrationModal.value = true
            return
        }
        viewModelScope.launch {
            val res = repository!!.acceptOnboarding(currentUserId, displayName, safeCohort)
            res.onSuccess {
                analytics.logOnboardingCompleted(safeCohort)
                _showCalibrationModal.value = true
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Impossibile salvare il profilo."
            }
        }
    }

    fun skipCalibration() {
        if (useLocalOnly) {
            updateLocalProfile { it.copy(calibrationCompleted = true) }
            analytics.logCalibrationSkipped()
            _showCalibrationModal.value = false
            return
        }
        viewModelScope.launch {
            repository!!.completeCalibration(currentUserId, null, null, null, null, null)
            analytics.logCalibrationSkipped()
            _showCalibrationModal.value = false
        }
    }

    fun saveCalibrationScores(logic: Int, memory: Int, reflex: Int, empathy: Int, speedIndex: Int) {
        if (useLocalOnly) {
            updateLocalProfile {
                it.copy(
                    calibrationCompleted = true,
                    logicScore = logic.coerceIn(0, 100),
                    memoryScore = memory.coerceIn(0, 100),
                    reflexScore = reflex.coerceIn(0, 100),
                    empathyScore = empathy.coerceIn(0, 100),
                    speedIndex = speedIndex.coerceIn(0, 1000)
                )
            }
            analytics.logCalibrationCompleted(speedIndex.coerceIn(0, 1000))
            _showCalibrationModal.value = false
            _snackbarMessage.value = "Profilo calibrato! Indice di Velocità: $speedIndex pt."
            return
        }
        viewModelScope.launch {
            val res = repository!!.completeCalibration(currentUserId, logic, memory, reflex, empathy, speedIndex)
            res.onSuccess {
                analytics.logCalibrationCompleted(speedIndex.coerceIn(0, 1000))
                _showCalibrationModal.value = false
                _snackbarMessage.value = "Profilo calibrato! Indice di Velocità: $speedIndex pt."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Errore salvataggio calibrazione."
            }
        }
    }

    fun updatePreferences(
        theme: AppTheme? = null,
        mascot: MascotType? = null,
        soundEnabled: Boolean? = null,
        zenFlowMode: Boolean? = null,
        reminderEnabled: Boolean? = null,
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
        displayName: String? = null
    ) {
        theme?.let { analytics.logPreferenceChanged("theme", it.name) }
        mascot?.let { analytics.logPreferenceChanged("mascot", it.name) }
        soundEnabled?.let { analytics.logPreferenceChanged("sound_enabled", it.toString()) }
        zenFlowMode?.let { analytics.logPreferenceChanged("zen_flow_mode", it.toString()) }
        reminderEnabled?.let { analytics.logPreferenceChanged("reminder_enabled", it.toString()) }

        if (useLocalOnly) {
            updateLocalProfile { p ->
                p.copy(
                    selectedTheme = theme?.name ?: p.selectedTheme,
                    selectedMascot = mascot?.name ?: p.selectedMascot,
                    soundEnabled = soundEnabled ?: p.soundEnabled,
                    zenFlowMode = zenFlowMode ?: p.zenFlowMode,
                    reminderEnabled = reminderEnabled ?: p.reminderEnabled,
                    reminderHour = reminderHour?.coerceIn(0, 23) ?: p.reminderHour,
                    reminderMinute = reminderMinute?.coerceIn(0, 59) ?: p.reminderMinute,
                    displayName = displayName?.trim()?.take(50)?.takeIf { it.isNotBlank() } ?: p.displayName
                )
            }
            return
        }
        viewModelScope.launch {
            val res = repository!!.updatePreferences(
                userId = currentUserId,
                theme = theme,
                mascot = mascot,
                soundEnabled = soundEnabled,
                zenFlowMode = zenFlowMode,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                displayName = displayName
            )
            res.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Errore nel salvataggio preferenze."
            }
        }
    }

    fun launchGame(
        gameId: String,
        level: Int,
        zenMode: Boolean,
        customSeed: Int? = null,
        duelChallenge: DuelChallenge? = null,
        dailyCircuitStage: Int? = null,
        dailyCircuitTotalStages: Int = 4,
        tournamentSpec: WeeklyTournamentSpec? = null,
        isMicroSpark: Boolean = false,
        isPracticeMode: Boolean = false,
        customCircuitLabel: String? = null,
        source: GameLaunchSource = GameLaunchSource.GYM_CATALOG
    ) {
        val game = GAMES_CATALOG.firstOrNull { it.id == gameId } ?: GAMES_CATALOG.first()
        val effectiveZen = if (isPracticeMode) {
            true
        } else {
            zenMode && game.supportsZenMode && duelChallenge == null && tournamentSpec == null
        }
        val safeLevel = level.coerceIn(1, 100)
        val seed = customSeed ?: com.example.engine.Mulberry32.seedFor(gameId, safeLevel)
        val pastForGame = (sessionsState.value as? UiState.Success)?.data
            .orEmpty()
            .filter { it.gameId == gameId }
        val prevBest = pastForGame.maxOfOrNull { it.score } ?: 0
        val prevAvg = if (pastForGame.isEmpty()) 0 else pastForGame.map { it.score }.average().toInt()

        _lastResult.value = null
        _newlyUnlockedBadges.value = emptyList()
        _activeGame.value = ActiveGameLaunch(
            gameId = gameId,
            level = safeLevel,
            seed = seed,
            zenMode = effectiveZen,
            duelChallenge = duelChallenge,
            dailyCircuitStage = dailyCircuitStage,
            dailyCircuitTotalStages = dailyCircuitTotalStages,
            tournamentSpec = tournamentSpec,
            isMicroSpark = isMicroSpark,
            isPracticeMode = isPracticeMode,
            previousBestScore = prevBest,
            previousAvgScore = prevAvg,
            customCircuitLabel = customCircuitLabel
        )
        analytics.logGameStart(
            gameId = gameId,
            pillar = game.pillar.name,
            level = safeLevel,
            zenMode = effectiveZen,
            source = source,
            isDuel = duelChallenge != null || tournamentSpec != null
        )
    }

    fun launchPracticeGame(gameId: String, level: Int) {
        activeCircuitQueue = emptyList()
        activeCircuitCustomLabel = null
        launchGame(
            gameId = gameId,
            level = level,
            zenMode = true,
            customSeed = com.example.engine.Mulberry32.seedFor("practice-$gameId", level, 77),
            isPracticeMode = true,
            source = GameLaunchSource.GYM_CATALOG
        )
    }

    fun launchDailyCircuit(profile: UserProfile, todayStat: DailyStat?) {
        val checkIn = _energyCheckIn.value
        val circuitGames = checkIn.circuitGameIds()
        activeCircuitQueue = circuitGames
        activeCircuitCustomLabel = null
        val totalStages = circuitGames.size
        val nextStage = circuitGames.indexOfFirst { gId ->
            val pillar = GAMES_CATALOG.firstOrNull { it.id == gId }?.pillar
            when (pillar) {
                CognitivePillar.LOGIC -> todayStat?.logicCompleted != true
                CognitivePillar.MEMORY -> todayStat?.memoryCompleted != true
                CognitivePillar.REFLEX -> todayStat?.reflexCompleted != true
                CognitivePillar.EMPATHY -> todayStat?.empathyCompleted != true
                null -> true
            }
        }.let { if (it < 0) 0 else it }

        val gameId = circuitGames[nextStage]
        val level = profile.unlockedLevelFor(gameId)
        val adaptiveZen = profile.zenFlowMode || checkIn.preferZen
        analytics.logDailyCircuitStarted(stage = nextStage, gameId = gameId)
        launchGame(
            gameId = gameId,
            level = level,
            zenMode = adaptiveZen,
            dailyCircuitStage = nextStage,
            dailyCircuitTotalStages = totalStages,
            source = GameLaunchSource.DAILY_CIRCUIT
        )
    }

    fun launchCustomCircuit(
        gameIds: List<String>,
        profile: UserProfile,
        label: String = "Routine Preferiti"
    ) {
        val validIds = GAMES_CATALOG.map { it.id }.toSet()
        val queue = gameIds.filter { it in validIds }.distinct()
        if (queue.isEmpty()) return
        activeCircuitQueue = queue
        activeCircuitCustomLabel = label
        val firstId = queue.first()
        launchGame(
            gameId = firstId,
            level = profile.unlockedLevelFor(firstId),
            zenMode = profile.zenFlowMode,
            dailyCircuitStage = 0,
            dailyCircuitTotalStages = queue.size,
            customCircuitLabel = label,
            source = GameLaunchSource.GYM_CATALOG
        )
    }

    fun launchTournamentGame(spec: WeeklyTournamentSpec) {
        activeCircuitQueue = emptyList()
        activeCircuitCustomLabel = null
        launchGame(
            gameId = spec.game.id,
            level = spec.level,
            zenMode = false,
            customSeed = spec.seed,
            tournamentSpec = spec,
            source = GameLaunchSource.DUEL
        )
    }

    fun launchMicroSpark(gameId: String, profile: UserProfile) {
        activeCircuitQueue = emptyList()
        activeCircuitCustomLabel = null
        launchGame(
            gameId = gameId,
            level = profile.unlockedLevelFor(gameId),
            zenMode = profile.zenFlowMode,
            isMicroSpark = true,
            source = GameLaunchSource.HOME_RECOMMENDATION
        )
    }

    fun exitActiveGame() {
        _activeGame.value = null
        _lastResult.value = null
        _newlyUnlockedBadges.value = emptyList()
        activeCircuitQueue = emptyList()
        activeCircuitCustomLabel = null
    }

    fun finishActiveGame(result: SessionResult) {
        val active = _activeGame.value
        // Penalty-free practice mode: show summary without mutating profile, streak, badges, or Firestore
        if (active?.isPracticeMode == true) {
            _lastResult.value = result.copy(unlockedNextLevel = false)
            return
        }

        val currentProfile = (profileState.value as? UiState.Success)?.data ?: return
        val existingSessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
        val dailyList = (dailyStatsState.value as? UiState.Success)?.data.orEmpty()
        val todayStat = dailyList.firstOrNull { it.dateKey == todayDateKey }

        if (useLocalOnly) {
            val unlocked = recordProvisionalSession(currentProfile, dailyList, todayStat, result)
            logFinishedGameAnalytics(result, unlocked, active)
            return
        }

        // Optimistic: the outcome is computed locally and shown immediately, so the result screen
        // never waits for the network (it used to hang forever while offline).
        val dateKey = todayDateKey
        val projected = projectPostSessionState(currentProfile, existingSessions, dailyList, todayStat, result, dateKey)
        _lastResult.value = result.copy(unlockedNextLevel = projected.unlockedNextLevel)
        logFinishedGameAnalytics(result, projected.unlockedNextLevel, active)
        viewModelScope.launch {
            val saved = repository!!.recordSessionAndProgress(
                userId = currentProfile.userId.ifBlank { currentUserId },
                currentProfile = currentProfile,
                todayStat = todayStat,
                result = result,
                dateKey = dateKey
            )
            if (saved.isSuccess) {
                syncMilestoneBadges(
                    profile = projected.profile,
                    sessions = projected.sessions,
                    dailyStats = projected.dailyStats,
                    balanceIndex = projected.balanceIndex,
                    notifySessionBanner = true
                )
            } else {
                _snackbarMessage.value = "Impossibile salvare la sessione sul cloud. Riprova più tardi."
            }
        }
    }

    private data class ProjectedPostSession(
        val profile: UserProfile,
        val sessions: List<TrainingSession>,
        val dailyStats: List<DailyStat>,
        val todayStat: DailyStat,
        val balanceIndex: Int,
        val unlockedNextLevel: Boolean
    )

    /** Post-session state computed with the shared [ProgressionCalculator] (cloud and offline alike). */
    private fun projectPostSessionState(
        currentProfile: UserProfile,
        existingSessions: List<TrainingSession>,
        dailyList: List<DailyStat>,
        todayStat: DailyStat?,
        result: SessionResult,
        dateKey: String
    ): ProjectedPostSession {
        val uid = currentProfile.userId.ifBlank { currentUserId }
        val outcome = ProgressionCalculator.apply(currentProfile, todayStat, result, dateKey)
        val now = Timestamp.now()
        val newSession = TrainingSession(
            id = UUID.randomUUID().toString(),
            userId = uid,
            gameId = result.gameId,
            pillar = result.pillar.name,
            level = result.level.coerceIn(1, 100),
            score = result.score.coerceIn(0, 10000),
            accuracyPercent = result.accuracyPercent.coerceIn(0, 100),
            avgReactionMs = result.avgReactionMs.coerceIn(0, 60000),
            durationSec = result.durationSec.coerceIn(0, 3600),
            zenModeUsed = result.zenModeUsed,
            duelSeed = result.duelSeed,
            dateKey = dateKey,
            createdAt = now
        )
        val d = outcome.daily
        val updatedToday = DailyStat(
            id = dateKey,
            userId = uid,
            dateKey = dateKey,
            sessionsCount = d.sessionsCount,
            totalScore = d.totalScore,
            logicCompleted = d.logicCompleted,
            memoryCompleted = d.memoryCompleted,
            reflexCompleted = d.reflexCompleted,
            empathyCompleted = d.empathyCompleted,
            avgAccuracy = d.avgAccuracy,
            createdAt = todayStat?.takeIf { it.dateKey == dateKey }?.createdAt ?: now,
            updatedAt = now
        )
        val sessions = (listOf(newSession) + existingSessions).take(LOCAL_SESSION_LIMIT)
        val daily = listOf(updatedToday) + dailyList.filterNot { it.dateKey == dateKey }
        val balance = CognitiveBalanceEngine.evaluate(
            profile = outcome.profile,
            recentSessions = sessions,
            todayStat = updatedToday,
            todayDateKey = dateKey
        ).balanceIndex
        return ProjectedPostSession(outcome.profile, sessions, daily, updatedToday, balance, outcome.unlockedNextLevel)
    }

    private fun logFinishedGameAnalytics(
        result: SessionResult,
        unlockedNextLevel: Boolean,
        active: ActiveGameLaunch?
    ) {
        analytics.logGameEnd(
            gameId = result.gameId,
            pillar = result.pillar.name,
            level = result.level,
            score = result.score,
            accuracyPercent = result.accuracyPercent,
            avgReactionMs = result.avgReactionMs,
            durationSec = result.durationSec,
            zenMode = result.zenModeUsed,
            unlockedNextLevel = unlockedNextLevel,
            isDuel = active?.duelChallenge != null || active?.tournamentSpec != null
        )
        val stage = active?.dailyCircuitStage
        // The circuit length depends on the energy check-in (and custom routines): not always 4.
        if (stage != null && active.customCircuitLabel == null && stage == active.dailyCircuitTotalStages - 1) {
            analytics.logDailyCircuitCompleted()
        }
    }

    private fun recordProvisionalSession(
        currentProfile: UserProfile,
        dailyList: List<DailyStat>,
        todayStat: DailyStat?,
        result: SessionResult
    ): Boolean {
        val existingSessions = (localSessions.value as? UiState.Success)?.data.orEmpty()
        val projected = projectPostSessionState(
            currentProfile = currentProfile,
            existingSessions = existingSessions,
            dailyList = dailyList,
            todayStat = todayStat,
            result = result,
            dateKey = todayDateKey
        )
        localSessions.value = UiState.Success(projected.sessions)
        localDailyStats.value = UiState.Success(projected.dailyStats)
        localProfile.value = UiState.Success(projected.profile)
        _lastResult.value = result.copy(unlockedNextLevel = projected.unlockedNextLevel)
        persistLocal()
        syncMilestoneBadges(
            profile = projected.profile,
            sessions = projected.sessions,
            dailyStats = projected.dailyStats,
            balanceIndex = projected.balanceIndex,
            notifySessionBanner = true
        )
        return projected.unlockedNextLevel
    }

    fun advanceDailyCircuitIfApplicable() {
        val active = _activeGame.value
        val currentProfile = (profileState.value as? UiState.Success)?.data
        val queue = activeCircuitQueue.ifEmpty { currentCircuitGameIds() }
        if (active?.dailyCircuitStage != null && currentProfile != null && active.dailyCircuitStage + 1 < queue.size) {
            val nextStage = active.dailyCircuitStage + 1
            val nextGameId = queue[nextStage]
            val adaptiveZen = if (activeCircuitCustomLabel != null) {
                currentProfile.zenFlowMode
            } else {
                currentProfile.zenFlowMode || _energyCheckIn.value.preferZen
            }
            analytics.logDailyCircuitStageAdvanced(nextStage = nextStage, gameId = nextGameId)
            launchGame(
                gameId = nextGameId,
                level = currentProfile.unlockedLevelFor(nextGameId),
                zenMode = adaptiveZen,
                dailyCircuitStage = nextStage,
                dailyCircuitTotalStages = queue.size,
                customCircuitLabel = activeCircuitCustomLabel,
                source = if (activeCircuitCustomLabel != null) GameLaunchSource.GYM_CATALOG else GameLaunchSource.DAILY_CIRCUIT
            )
        } else {
            exitActiveGame()
        }
    }

    fun requestAiCoachVerdict(forceRefresh: Boolean = false) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val sessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
        analytics.logAiCoachRequested(forceRefresh = forceRefresh, sessionCount = sessions.size)
        viewModelScope.launch {
            _coachState.value = UiState.Loading
            val res = aiCoachService.generateCoachVerdict(profile, sessions, forceRefresh = forceRefresh)
            _coachState.value = res.fold(
                onSuccess = { verdict ->
                    analytics.logAiCoachVerdictShown(
                        recommendedGameId = verdict.recommendedGameId,
                        focusPillar = verdict.focusPillar
                    )
                    UiState.Success(verdict)
                },
                onFailure = { UiState.Error(it.localizedMessage ?: "Coach AI non disponibile.") }
            )
        }
    }

    fun exportUserDataJson(onExportReady: (String) -> Unit) {
        if (useLocalOnly) {
            onExportReady(
                buildOfflineExportJson(
                    profile = (localProfile.value as? UiState.Success)?.data,
                    sessions = (localSessions.value as? UiState.Success)?.data.orEmpty(),
                    dailyStats = (localDailyStats.value as? UiState.Success)?.data.orEmpty(),
                    badges = (localBadges.value as? UiState.Success)?.data.orEmpty()
                )
            )
            return
        }
        viewModelScope.launch {
            val res = repository!!.exportAllDataJson(currentUserId)
            res.onSuccess { json ->
                onExportReady(json)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Errore durante l'esportazione GDPR."
            }
        }
    }

    fun deleteAllUserData(onDeleted: () -> Unit) {
        if (useLocalOnly) {
            analytics.logGdprDataDeleted("provisional")
            analytics.resetConsent()
            _analyticsEnabled.value = false
            localStore?.clear()
            localProfile.value = UiState.Success(defaultLocalProfile())
            localSessions.value = UiState.Success(emptyList())
            localDailyStats.value = UiState.Success(emptyList())
            localBadges.value = UiState.Success(emptyList())
            _newlyUnlockedBadges.value = emptyList()
            inFlightBadgeIds.clear()
            _snackbarMessage.value = "Progressi offline e preferenze azzerati su questo dispositivo."
            onDeleted()
            return
        }
        viewModelScope.launch {
            val res = repository!!.deleteAllUserData(currentUserId)
            res.onSuccess {
                analytics.logGdprDataDeleted("google")
                analytics.resetConsent()
                _analyticsEnabled.value = false
                _snackbarMessage.value = "Tutti i dati cloud e locali sono stati eliminati."
                onDeleted()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Errore durante l'eliminazione dati."
            }
        }
    }

    fun importOfflineBackupJson(rawJson: String): Int {
        val snapshot = LocalProgressStore.parseOfflineBackupJson(rawJson) ?: return -1
        val restoredProfile = snapshot.profile ?: defaultLocalProfile()
        localProfile.value = UiState.Success(restoredProfile)
        localSessions.value = UiState.Success(snapshot.sessions)
        localDailyStats.value = UiState.Success(snapshot.dailyStats)
        localBadges.value = UiState.Success(snapshot.badges)
        persistLocal()
        val count = snapshot.sessions.size + snapshot.badges.size
        _snackbarMessage.value = "Backup locale importato ($count elementi ripristinati)."
        return count
    }

    companion object {
        const val DEFAULT_LOCAL_NAME = "Esploratore"
        private const val LOCAL_SESSION_LIMIT = 200

        /** Builds a complete GDPR-compliant JSON export for offline mode matching cloud export parity. */
        fun buildOfflineExportJson(
            profile: UserProfile?,
            sessions: List<TrainingSession>,
            dailyStats: List<DailyStat>,
            badges: List<UserBadge>,
            now: Date = Date()
        ): String {
            val utcIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                .format(now)
            val root = JSONObject().apply {
                put("app", "AllenaMente")
                put("mode", "offline_locale")
                put("exportedAt", utcIso)
                put("displayName", profile?.displayName ?: DEFAULT_LOCAL_NAME)
                put("speedIndex", profile?.speedIndex ?: 500)
                if (profile != null) {
                    put("profile", LocalProgressStore.profileTo(profile))
                }
                put("sessionsCount", sessions.size)
                put("sessions", JSONArray().apply { sessions.forEach { put(LocalProgressStore.sessionTo(it)) } })
                put("dailyStatsCount", dailyStats.size)
                put("dailyStats", JSONArray().apply { dailyStats.forEach { put(LocalProgressStore.dailyTo(it)) } })
                put("badgesCount", badges.size)
                put("badges", JSONArray().apply { badges.forEach { put(LocalProgressStore.badgeTo(it)) } })
            }
            return root.toString(2)
        }
    }
}
