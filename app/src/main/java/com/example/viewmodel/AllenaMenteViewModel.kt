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
    googleDisplayName: String?,
    val isProvisionalMode: Boolean = false,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker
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

    val todayDateKey: String = repository?.todayDateKey()
        ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // Local in-memory state used exclusively in Modalità provvisoria (never hits Firestore unauthenticated)
    private val localProfile = MutableStateFlow<UiState<UserProfile?>>(
        UiState.Success(
            UserProfile(
                id = currentUserId,
                userId = currentUserId,
                displayName = googleDisplayName?.takeIf { it.isNotBlank() } ?: "Tester Provvisorio",
                termsAccepted = true,
                calibrationCompleted = false,
                unlockedLevels = GAMES_CATALOG.associate { it.id to 1L }
            )
        )
    )
    private val localSessions = MutableStateFlow<UiState<List<TrainingSession>>>(UiState.Success(emptyList()))
    private val localDailyStats = MutableStateFlow<UiState<List<DailyStat>>>(UiState.Success(emptyList()))
    private val localBadges = MutableStateFlow<UiState<List<UserBadge>>>(UiState.Success(emptyList()))

    // Two-tier Flow error unwrapping for UserProfile (Firestore when authenticated, in-memory when provisional)
    val profileState: StateFlow<UiState<UserProfile?>> = if (useLocalOnly) {
        localProfile.asStateFlow()
    } else {
        repository!!.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(VM_TAG, "Error observing profile", root)
                emit(UiState.Error(root.localizedMessage ?: "Errore nel caricamento profilo."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val sessionsState: StateFlow<UiState<List<TrainingSession>>> = if (useLocalOnly) {
        localSessions.asStateFlow()
    } else {
        repository!!.observeRecentSessions(currentUserId)
            .map<List<TrainingSession>, UiState<List<TrainingSession>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(VM_TAG, "Error observing sessions", root)
                emit(UiState.Error(root.localizedMessage ?: "Errore nel caricamento sessioni."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val dailyStatsState: StateFlow<UiState<List<DailyStat>>> = if (useLocalOnly) {
        localDailyStats.asStateFlow()
    } else {
        repository!!.observeDailyStats(currentUserId)
            .map<List<DailyStat>, UiState<List<DailyStat>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(VM_TAG, "Error observing daily stats", root)
                emit(UiState.Error(root.localizedMessage ?: "Errore nel caricamento statistiche."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val badgesState: StateFlow<UiState<List<UserBadge>>> = if (useLocalOnly) {
        localBadges.asStateFlow()
    } else {
        repository!!.observeBadges(currentUserId)
            .map<List<UserBadge>, UiState<List<UserBadge>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(VM_TAG, "Error observing badges", root)
                emit(UiState.Error(root.localizedMessage ?: "Errore nel caricamento badge."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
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
    }

    fun acceptOnboarding(displayName: String, ageCohort: String) {
        val safeCohort = if (ageCohort in AGE_COHORTS) ageCohort else "25-34"
        if (useLocalOnly) {
            val safeName = displayName.trim().take(50).ifBlank { "Tester Provvisorio" }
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
        val activeStage = active?.dailyCircuitStage

        if (useLocalOnly) {
            val unlocked = recordProvisionalSession(currentProfile, dailyList, todayStat, result)
            logFinishedGameAnalytics(result, unlocked, activeStage)
            return
        }

        viewModelScope.launch {
            val saved = repository!!.recordSessionAndProgress(
                userId = currentProfile.userId.ifBlank { currentUserId },
                currentProfile = currentProfile,
                todayStat = todayStat,
                result = result
            )
            val unlocked = saved.getOrDefault(false)
            _lastResult.value = result.copy(unlockedNextLevel = unlocked)
            logFinishedGameAnalytics(result, unlocked, activeStage)
            if (saved.isSuccess) {
                val projected = projectPostSessionState(
                    currentProfile = currentProfile,
                    existingSessions = existingSessions,
                    dailyList = dailyList,
                    todayStat = todayStat,
                    result = result,
                    unlockedNextLevel = unlocked
                )
                syncMilestoneBadges(
                    profile = projected.profile,
                    sessions = projected.sessions,
                    dailyStats = projected.dailyStats,
                    balanceIndex = projected.balanceIndex,
                    notifySessionBanner = true
                )
            } else {
                _snackbarMessage.value = "Sessione salvata in cache offline; sincronizzazione al prossimo accesso."
            }
        }
    }

    private data class ProjectedPostSession(
        val profile: UserProfile,
        val sessions: List<TrainingSession>,
        val dailyStats: List<DailyStat>,
        val balanceIndex: Int
    )

    private fun projectPostSessionState(
        currentProfile: UserProfile,
        existingSessions: List<TrainingSession>,
        dailyList: List<DailyStat>,
        todayStat: DailyStat?,
        result: SessionResult,
        unlockedNextLevel: Boolean
    ): ProjectedPostSession {
        val newSession = TrainingSession(
            id = UUID.randomUUID().toString(),
            userId = currentProfile.userId.ifBlank { currentUserId },
            gameId = result.gameId,
            pillar = result.pillar.name,
            level = result.level.coerceIn(1, 100),
            score = result.score.coerceIn(0, 10000),
            accuracyPercent = result.accuracyPercent.coerceIn(0, 100),
            avgReactionMs = result.avgReactionMs.coerceIn(0, 60000),
            durationSec = result.durationSec.coerceIn(0, 3600),
            zenModeUsed = result.zenModeUsed,
            duelSeed = result.duelSeed,
            dateKey = todayDateKey,
            createdAt = Timestamp.now()
        )
        val updatedSessions = (listOf(newSession) + existingSessions).take(40)

        val prevCount = todayStat?.sessionsCount ?: 0
        val newCount = (prevCount + 1).coerceAtMost(500)
        val newTotalScore = ((todayStat?.totalScore ?: 0) + result.score).coerceIn(0, 1000000)
        val newAvgAcc = if (prevCount == 0) {
            result.accuracyPercent.coerceIn(0, 100)
        } else {
            (((todayStat?.avgAccuracy ?: 0) * prevCount + result.accuracyPercent) / newCount).coerceIn(0, 100)
        }
        val updatedToday = DailyStat(
            id = todayDateKey,
            userId = currentProfile.userId.ifBlank { currentUserId },
            dateKey = todayDateKey,
            sessionsCount = newCount,
            totalScore = newTotalScore,
            logicCompleted = (todayStat?.logicCompleted == true) || result.pillar == CognitivePillar.LOGIC,
            memoryCompleted = (todayStat?.memoryCompleted == true) || result.pillar == CognitivePillar.MEMORY,
            reflexCompleted = (todayStat?.reflexCompleted == true) || result.pillar == CognitivePillar.REFLEX,
            empathyCompleted = (todayStat?.empathyCompleted == true) || result.pillar == CognitivePillar.EMPATHY,
            avgAccuracy = newAvgAcc,
            createdAt = todayStat?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updatedDailyStats = listOf(updatedToday) + dailyList.filterNot { it.dateKey == todayDateKey }

        val updatedLevels = currentProfile.unlockedLevels.toMutableMap()
        if (unlockedNextLevel) {
            updatedLevels[result.gameId] = (currentProfile.unlockedLevelFor(result.gameId) + 1).toLong()
        }
        val performanceRating = ((result.accuracyPercent * 0.72) + ((result.score.coerceAtMost(1000) / 10.0) * 0.28))
            .toInt()
            .coerceIn(10, 100)
        fun blend(old: Int, incoming: Int): Int = ((old * 0.65) + (incoming * 0.35)).toInt().coerceIn(5, 100)
        val newLogic = if (result.pillar == CognitivePillar.LOGIC) blend(currentProfile.logicScore, performanceRating) else currentProfile.logicScore
        val newMemory = if (result.pillar == CognitivePillar.MEMORY) blend(currentProfile.memoryScore, performanceRating) else currentProfile.memoryScore
        val newReflex = if (result.pillar == CognitivePillar.REFLEX) blend(currentProfile.reflexScore, performanceRating) else currentProfile.reflexScore
        val newEmpathy = if (result.pillar == CognitivePillar.EMPATHY) blend(currentProfile.empathyScore, performanceRating) else currentProfile.empathyScore
        val reactionFactor = (1200 - result.avgReactionMs.coerceIn(250, 1150)) / 4
        val newSpeedIndex = (((newLogic + newMemory + newReflex + newEmpathy) / 4.0) * 7.5 + reactionFactor)
            .toInt()
            .coerceIn(100, 1000)
        val newStreak = if (currentProfile.lastWorkoutDate == todayDateKey) {
            currentProfile.currentStreak
        } else {
            maxOf(1, currentProfile.currentStreak + 1)
        }
        val updatedProfile = currentProfile.copy(
            currentStreak = newStreak,
            bestStreak = maxOf(currentProfile.bestStreak, newStreak),
            lastWorkoutDate = todayDateKey,
            logicScore = newLogic,
            memoryScore = newMemory,
            reflexScore = newReflex,
            empathyScore = newEmpathy,
            speedIndex = newSpeedIndex,
            unlockedLevels = updatedLevels
        )
        val balanceIndex = CognitiveBalanceEngine.evaluate(
            profile = updatedProfile,
            recentSessions = updatedSessions,
            todayStat = updatedToday,
            todayDateKey = todayDateKey
        ).balanceIndex

        return ProjectedPostSession(
            profile = updatedProfile,
            sessions = updatedSessions,
            dailyStats = updatedDailyStats,
            balanceIndex = balanceIndex
        )
    }

    private fun logFinishedGameAnalytics(
        result: SessionResult,
        unlockedNextLevel: Boolean,
        dailyCircuitStage: Int?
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
            isDuel = result.duelSeed != null
        )
        if (dailyCircuitStage == 3) {
            analytics.logDailyCircuitCompleted()
        }
    }

    private fun recordProvisionalSession(
        currentProfile: UserProfile,
        dailyList: List<DailyStat>,
        todayStat: DailyStat?,
        result: SessionResult
    ): Boolean {
        val session = TrainingSession(
            id = UUID.randomUUID().toString(),
            userId = currentUserId,
            gameId = result.gameId,
            pillar = result.pillar.name,
            level = result.level.coerceIn(1, 100),
            score = result.score.coerceIn(0, 10000),
            accuracyPercent = result.accuracyPercent.coerceIn(0, 100),
            avgReactionMs = result.avgReactionMs.coerceIn(0, 60000),
            durationSec = result.durationSec.coerceIn(0, 3600),
            zenModeUsed = result.zenModeUsed,
            duelSeed = result.duelSeed,
            dateKey = todayDateKey,
            createdAt = Timestamp.now()
        )
        val existingSessions = (localSessions.value as? UiState.Success)?.data.orEmpty()
        localSessions.value = UiState.Success((listOf(session) + existingSessions).take(40))

        val prevCount = todayStat?.sessionsCount ?: 0
        val newCount = (prevCount + 1).coerceAtMost(500)
        val newTotalScore = ((todayStat?.totalScore ?: 0) + result.score).coerceIn(0, 1000000)
        val newAvgAcc = if (prevCount == 0) {
            result.accuracyPercent.coerceIn(0, 100)
        } else {
            (((todayStat?.avgAccuracy ?: 0) * prevCount + result.accuracyPercent) / newCount).coerceIn(0, 100)
        }
        val updatedToday = DailyStat(
            id = todayDateKey,
            userId = currentUserId,
            dateKey = todayDateKey,
            sessionsCount = newCount,
            totalScore = newTotalScore,
            logicCompleted = (todayStat?.logicCompleted == true) || result.pillar == CognitivePillar.LOGIC,
            memoryCompleted = (todayStat?.memoryCompleted == true) || result.pillar == CognitivePillar.MEMORY,
            reflexCompleted = (todayStat?.reflexCompleted == true) || result.pillar == CognitivePillar.REFLEX,
            empathyCompleted = (todayStat?.empathyCompleted == true) || result.pillar == CognitivePillar.EMPATHY,
            avgAccuracy = newAvgAcc,
            createdAt = todayStat?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val others = dailyList.filterNot { it.dateKey == todayDateKey }
        localDailyStats.value = UiState.Success(listOf(updatedToday) + others)

        val currentUnlocked = currentProfile.unlockedLevelFor(result.gameId)
        val unlockedNext = result.accuracyPercent >= 70 && result.level >= currentUnlocked && currentUnlocked < 100
        val updatedLevels = currentProfile.unlockedLevels.toMutableMap()
        if (unlockedNext) {
            updatedLevels[result.gameId] = (currentUnlocked + 1).toLong()
        }

        val performanceRating = ((result.accuracyPercent * 0.72) + ((result.score.coerceAtMost(1000) / 10.0) * 0.28))
            .toInt()
            .coerceIn(10, 100)
        fun blend(old: Int, incoming: Int): Int = ((old * 0.65) + (incoming * 0.35)).toInt().coerceIn(5, 100)

        val newLogic = if (result.pillar == CognitivePillar.LOGIC) blend(currentProfile.logicScore, performanceRating) else currentProfile.logicScore
        val newMemory = if (result.pillar == CognitivePillar.MEMORY) blend(currentProfile.memoryScore, performanceRating) else currentProfile.memoryScore
        val newReflex = if (result.pillar == CognitivePillar.REFLEX) blend(currentProfile.reflexScore, performanceRating) else currentProfile.reflexScore
        val newEmpathy = if (result.pillar == CognitivePillar.EMPATHY) blend(currentProfile.empathyScore, performanceRating) else currentProfile.empathyScore

        val reactionFactor = (1200 - result.avgReactionMs.coerceIn(250, 1150)) / 4
        val newSpeedIndex = (((newLogic + newMemory + newReflex + newEmpathy) / 4.0) * 7.5 + reactionFactor)
            .toInt()
            .coerceIn(100, 1000)

        val newStreak = if (currentProfile.lastWorkoutDate == todayDateKey) {
            currentProfile.currentStreak
        } else {
            maxOf(1, currentProfile.currentStreak + 1)
        }
        val newBestStreak = maxOf(currentProfile.bestStreak, newStreak)

        val updatedProfile = currentProfile.copy(
            currentStreak = newStreak,
            bestStreak = newBestStreak,
            lastWorkoutDate = todayDateKey,
            logicScore = newLogic,
            memoryScore = newMemory,
            reflexScore = newReflex,
            empathyScore = newEmpathy,
            speedIndex = newSpeedIndex,
            unlockedLevels = updatedLevels
        )
        localProfile.value = UiState.Success(updatedProfile)
        _lastResult.value = result.copy(unlockedNextLevel = unlockedNext)

        val updatedSessions = (localSessions.value as? UiState.Success)?.data.orEmpty()
        val updatedDaily = (localDailyStats.value as? UiState.Success)?.data.orEmpty()
        val balance = CognitiveBalanceEngine.evaluate(
            profile = updatedProfile,
            recentSessions = updatedSessions,
            todayStat = updatedToday,
            todayDateKey = todayDateKey
        ).balanceIndex
        syncMilestoneBadges(
            profile = updatedProfile,
            sessions = updatedSessions,
            dailyStats = updatedDaily,
            balanceIndex = balance,
            notifySessionBanner = true
        )
        return unlockedNext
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
            val profile = (localProfile.value as? UiState.Success)?.data
            val sessions = (localSessions.value as? UiState.Success)?.data.orEmpty()
            val root = JSONObject().apply {
                put("app", "AllenaMente")
                put("mode", "modalita_provvisoria")
                put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
                put("displayName", profile?.displayName ?: "Tester Provvisorio")
                put("speedIndex", profile?.speedIndex ?: 500)
                put("sessionsCount", sessions.size)
                put(
                    "sessions",
                    JSONArray().apply {
                        sessions.forEach { s ->
                            put(
                                JSONObject().apply {
                                    put("gameId", s.gameId)
                                    put("pillar", s.pillar)
                                    put("level", s.level)
                                    put("score", s.score)
                                    put("accuracyPercent", s.accuracyPercent)
                                }
                            )
                        }
                    }
                )
            }
            onExportReady(root.toString(2))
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
            localSessions.value = UiState.Success(emptyList())
            localDailyStats.value = UiState.Success(emptyList())
            localBadges.value = UiState.Success(emptyList())
            _newlyUnlockedBadges.value = emptyList()
            inFlightBadgeIds.clear()
            _snackbarMessage.value = "Sessione provvisoria e preferenze azzerate."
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
}
