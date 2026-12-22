package com.example.ui.screens

import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import com.example.ui.components.pillarShape
import com.example.ui.components.pillarColor
import com.example.ui.components.pillarIcon
import com.example.ui.components.onAccent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SessionResult
import com.example.data.model.UserProfile
import com.example.data.model.gameById
import com.example.engine.AchievementBadge
import com.example.engine.DuelLinkCodec
import com.example.engine.FocusSoundscape
import com.example.engine.FocusSoundscapeEngine
import com.example.engine.HapticsHelper
import com.example.engine.ScoreNormalizer
import com.example.engine.SoundSynthEngine
import com.example.ui.components.AmbientAuraBackdrop
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.CelebrationParticlesCanvas
import com.example.ui.components.MorphPop
import com.example.ui.components.NewlyUnlockedBadgesBanner
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalStyleTokens
import com.example.viewmodel.ActiveGameLaunch
import kotlinx.coroutines.delay

private const val MICRO_SPARK_SECONDS = 60

private enum class GamePhase {
    TUTORIAL,
    COUNTDOWN,
    PLAYING,
    RESULT
}

@Composable
fun GameSessionScreen(
    launch: ActiveGameLaunch,
    profile: UserProfile,
    sessionResult: SessionResult?,
    newlyUnlockedBadges: List<AchievementBadge> = emptyList(),
    isCloudSynced: Boolean = true,
    onCompleteGame: (SessionResult) -> Unit,
    onAdvanceCircuit: () -> Unit,
    onStartOfficialAfterPractice: () -> Unit = {},
    onReplayWithSeed: (newSeed: Int) -> Unit,
    onNextLevel: (nextLevel: Int) -> Unit = {},
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val game = remember(launch.gameId) { gameById(launch.gameId) }
    val pillars = LocalPillarColors.current
    val style = LocalStyleTokens.current
    val adaptive = LocalAdaptiveLayout.current
    val nightCalm = style.nightCalmAudio
    val selectedSoundscape by FocusSoundscapeEngine.selectedSoundscape.collectAsStateWithLifecycle()
    val isCompetitiveMatch = launch.duelChallenge != null || launch.tournamentSpec != null
    val hasSparkTimer = launch.isMicroSpark && !launch.zenMode && !launch.isPracticeMode

    var phase by remember(launch) { mutableStateOf(GamePhase.TUTORIAL) }
    var countdown by remember(launch) { mutableIntStateOf(3) }
    var isPaused by remember(launch) { mutableStateOf(false) }
    var pausedAtMs by remember(launch) { mutableLongStateOf(0L) }
    var accumulatedPausedMs by remember(launch) { mutableLongStateOf(0L) }
    var sparkRemainingSec by remember(launch) { mutableIntStateOf(MICRO_SPARK_SECONDS) }
    var sparkTimedOut by remember(launch) { mutableStateOf(false) }

    // Leaving a game in progress throws the attempt away: ask first (back gesture or top-bar arrow).
    var showExitConfirm by remember(launch) { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        if ((phase == GamePhase.PLAYING && !sparkTimedOut) || phase == GamePhase.COUNTDOWN) showExitConfirm = true else onExit()
    }
    BackHandler { requestExit() }

    // Auto-pause when the app moves to the background during active play so timers and audio halt cleanly.
    DisposableEffect(lifecycleOwner, phase, sparkTimedOut) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && phase == GamePhase.PLAYING && !isPaused && !sparkTimedOut) {
                isPaused = true
                pausedAtMs = System.currentTimeMillis()
                FocusSoundscapeEngine.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real 60-second countdown for "Sfida lampo" (pauses cleanly when the game is paused).
    LaunchedEffect(phase, isPaused, hasSparkTimer, sparkTimedOut) {
        if (hasSparkTimer && phase == GamePhase.PLAYING && !isPaused && !sparkTimedOut) {
            while (sparkRemainingSec > 0) {
                delay(1000L)
                sparkRemainingSec = (sparkRemainingSec - 1).coerceAtLeast(0)
                if (sparkRemainingSec in 1..5) {
                    HapticsHelper.playTap()
                }
            }
            if (sparkRemainingSec == 0) {
                sparkTimedOut = true
                FocusSoundscapeEngine.stop()
                HapticsHelper.playError()
                SoundSynthEngine.playError(profile.soundEnabled, nightCalm)
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            icon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) },
            title = { Text(stringResource(R.string.game_exit_title)) },
            text = { Text(stringResource(R.string.game_exit_body)) },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false; onExit() }) {
                    Text(stringResource(R.string.game_exit_confirm))
                }
            },
            dismissButton = {
                Button(onClick = { showExitConfirm = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.game_exit_cancel))
                }
            }
        )
    }

    var playStartMs by remember(launch) { mutableLongStateOf(System.currentTimeMillis()) }
    var celebrationTick by remember { mutableIntStateOf(0) }

    DisposableEffect(phase, isPaused, selectedSoundscape, profile.soundEnabled, nightCalm) {
        if (phase == GamePhase.PLAYING && !isPaused && profile.soundEnabled && selectedSoundscape != FocusSoundscape.OFF) {
            FocusSoundscapeEngine.start(selectedSoundscape, true, nightCalm)
        } else {
            FocusSoundscapeEngine.stop()
        }
        onDispose {
            FocusSoundscapeEngine.stop()
        }
    }

    LaunchedEffect(phase) {
        if (phase == GamePhase.COUNTDOWN) {
            for (n in 3 downTo 1) {
                countdown = n
                SoundSynthEngine.playTap(profile.soundEnabled, nightCalm)
                HapticsHelper.playTap()
                delay(650)
            }
            playStartMs = System.currentTimeMillis()
            accumulatedPausedMs = 0L
            isPaused = false
            phase = GamePhase.PLAYING
        }
    }

    LaunchedEffect(sessionResult) {
        if (sessionResult != null) {
            isPaused = false
            phase = GamePhase.RESULT
            celebrationTick += 1
            if (launch.isPracticeMode) {
                HapticsHelper.playCorrect()
            } else {
                HapticsHelper.playCelebration()
            }
            SoundSynthEngine.playMascotSignature(profile.mascotEnum(), profile.soundEnabled, nightCalm)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        AmbientAuraBackdrop()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = adaptive.gameBoardMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (adaptive.isTabletOrFoldable) 24.dp else 18.dp,
                    vertical = 12.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top HUD bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = requestExit,
                    modifier = Modifier.size(48.dp).testTag("game_exit_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Esci dall'esercizio")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(game.titleIt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = buildString {
                            append("Livello ${launch.level}")
                            if (launch.isPracticeMode) append(" • Prova")
                            if (launch.dailyCircuitStage != null) {
                                val lbl = launch.customCircuitLabel ?: "Circuito"
                                append(" • $lbl ${launch.dailyCircuitStage + 1}/${launch.dailyCircuitTotalStages}")
                            }
                            if (launch.tournamentSpec != null) append(" • Torneo ${launch.tournamentSpec.weekKey}")
                            if (launch.isMicroSpark) append(" • Sfida lampo")
                            if (launch.duelChallenge != null) append(" • Duello 1v1")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (launch.isPracticeMode) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "Pratica",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else if (phase == GamePhase.PLAYING) {
                    IconButton(
                        onClick = {
                            if (!isPaused) {
                                isPaused = true
                                pausedAtMs = System.currentTimeMillis()
                            } else {
                                accumulatedPausedMs += (System.currentTimeMillis() - pausedAtMs).coerceAtLeast(0L)
                                isPaused = false
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("game_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (isPaused) "Riprendi partita" else "Metti in pausa"
                        )
                    }
                } else if (launch.zenMode) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Zen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }

            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow)))
                        .togetherWith(
                            fadeOut(tween(150)) + scaleOut(targetScale = 1.05f, animationSpec = tween(150))
                        )
                },
                label = "game_session_phase_transition"
            ) { activePhase ->
            when (activePhase) {
                GamePhase.TUTORIAL -> {
                    // Intro: pillar shape, rule, one action. The focus-soundscape picker lives in
                    // Profilo > Suoni e vibrazione.
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MorphPop(
                            key = "intro_${launch.gameId}",
                            from = MaterialShapes.Circle,
                            to = pillarShape(game.pillar),
                            color = pillarColor(game.pillar),
                            modifier = Modifier.size(128.dp)
                        ) {
                            Icon(
                                pillarIcon(game.pillar),
                                contentDescription = null,
                                tint = onAccent(pillarColor(game.pillar)),
                                modifier = Modifier.size(56.dp)
                            )
                        }
                        Text(
                            text = game.pillar.titleIt,
                            style = MaterialTheme.typography.labelLarge,
                            color = pillarColor(game.pillar)
                        )
                        Text(
                            game.titleIt,
                            style = MaterialTheme.typography.displaySmallEmphasized,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = game.microTutorialIt,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        val modeNote = when {
                            launch.isPracticeMode -> "Prova libera: il punteggio non viene salvato."
                            launch.zenMode -> "Senza timer: prenditi il tempo che ti serve."
                            isCompetitiveMatch -> "Sfida equa: tutti giocano lo stesso schema."
                            else -> null
                        }
                        if (modeNote != null) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    modeNote,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (launch.zenMode || launch.isPracticeMode) {
                                    playStartMs = System.currentTimeMillis()
                                    accumulatedPausedMs = 0L
                                    isPaused = false
                                    phase = GamePhase.PLAYING
                                } else {
                                    phase = GamePhase.COUNTDOWN
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = ButtonDefaults.MediumContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ButtonDefaults.MediumContainerHeight)
                                .testTag("game_begin_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.MediumIconSize))
                            Spacer(Modifier.width(ButtonDefaults.MediumIconSpacing))
                            Text("Inizia", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                GamePhase.COUNTDOWN -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Each tick pops in as a new M3 Expressive shape (morph + counter-rotation).
                        val tickShape = when (countdown) {
                            3 -> MaterialShapes.Cookie9Sided
                            2 -> MaterialShapes.Pentagon
                            else -> MaterialShapes.Sunny
                        }
                        val tickBg = when (countdown) {
                            1 -> pillarColor(game.pillar)
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                        val tickFg = when (countdown) {
                            1 -> onAccent(pillarColor(game.pillar))
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        MorphPop(
                            key = countdown,
                            from = MaterialShapes.Circle,
                            to = tickShape,
                            color = tickBg,
                            modifier = Modifier.size(192.dp)
                        ) {
                            Text(
                                text = "$countdown",
                                style = MaterialTheme.typography.displayLarge,
                                color = tickFg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                GamePhase.PLAYING -> {
                    if (sparkTimedOut) {
                        Card(
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp)
                                .testTag("spark_timeout_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.spark_timeout_title),
                                    style = MaterialTheme.typography.headlineSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = stringResource(R.string.spark_timeout_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { onReplayWithSeed(launch.seed + 101) },
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight)
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.spark_timeout_retry))
                                }
                                TextButton(onClick = onExit) {
                                    Text(stringResource(R.string.spark_timeout_exit), color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }
                    } else if (isPaused) {
                        Card(
                            shape = RoundedCornerShape(com.example.ui.theme.BentoTokens.HeroCornerRadius),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            border = BorderStroke(
                                com.example.ui.theme.BentoTokens.TileBorderWidth,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp)
                                .testTag("game_pause_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Pause,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.game_pause_title),
                                    style = MaterialTheme.typography.headlineSmallEmphasized
                                )
                                Text(
                                    text = stringResource(R.string.game_pause_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        accumulatedPausedMs += (System.currentTimeMillis() - pausedAtMs).coerceAtLeast(0L)
                                        isPaused = false
                                        HapticsHelper.playTap()
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(ButtonDefaults.MediumContainerHeight)
                                        .testTag("game_resume_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.game_pause_resume))
                                }
                                TextButton(onClick = { showExitConfirm = true }) {
                                    Text(stringResource(R.string.game_pause_exit))
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (hasSparkTimer) {
                                val timerColor = if (sparkRemainingSec <= 15) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                Row(
                                    modifier = Modifier.fillMaxWidth().testTag("spark_timer_bar"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(18.dp))
                                    LinearWavyProgressIndicator(
                                        progress = { sparkRemainingSec.toFloat() / MICRO_SPARK_SECONDS.toFloat() },
                                        color = timerColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = stringResource(R.string.spark_timer_label, sparkRemainingSec),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = timerColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            GameBoardDispatcher(
                                gameId = launch.gameId,
                                level = launch.level,
                                seed = launch.seed,
                                zenMode = launch.zenMode,
                                soundEnabled = profile.soundEnabled,
                                nightCalm = nightCalm,
                                onCompleted = { rawScore, accuracy, avgRt ->
                                    val elapsedMs = (System.currentTimeMillis() - playStartMs - accumulatedPausedMs)
                                        .coerceAtLeast(1000L)
                                    val durationSec = (elapsedMs / 1000L).toInt().coerceIn(1, 3600)
                                    val normalizedScore = ScoreNormalizer.normalize(launch.gameId, rawScore)
                                    onCompleteGame(
                                        SessionResult(
                                            gameId = launch.gameId,
                                            pillar = game.pillar,
                                            level = launch.level,
                                            score = normalizedScore,
                                            accuracyPercent = accuracy.coerceIn(0, 100),
                                            avgReactionMs = avgRt.coerceIn(100, 60000),
                                            durationSec = durationSec,
                                            zenModeUsed = launch.zenMode,
                                            // Only attach duelSeed for real duels or weekly tournaments.
                                            duelSeed = if (isCompetitiveMatch) launch.seed else null
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                GamePhase.RESULT -> {
                    val res = sessionResult
                    if (res != null) {
                        val isNewPersonalBest = !launch.isPracticeMode &&
                            launch.previousBestScore > 0 &&
                            res.score > launch.previousBestScore
                        val deltaVsAvgPct = if (!launch.isPracticeMode && launch.previousAvgScore > 0) {
                            ((res.score - launch.previousAvgScore) * 100) / launch.previousAvgScore
                        } else {
                            null
                        }

                        Card(
                            shape = RoundedCornerShape(com.example.ui.theme.BentoTokens.HeroCornerRadius),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(
                                if (isNewPersonalBest) 1.5.dp else com.example.ui.theme.BentoTokens.TileBorderWidth,
                                if (isNewPersonalBest) pillars.logic else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("session_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val trophyAccent = if (isNewPersonalBest) pillars.logic else MaterialTheme.colorScheme.primary
                                MorphPop(
                                    key = "trophy_${res.score}",
                                    from = MaterialShapes.Circle,
                                    to = if (isNewPersonalBest) MaterialShapes.Burst else MaterialShapes.Cookie12Sided,
                                    color = trophyAccent.copy(alpha = 0.18f),
                                    modifier = Modifier.size(96.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = trophyAccent,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        if (launch.isPracticeMode) R.string.game_practice_completed else R.string.game_session_completed
                                    ),
                                    style = MaterialTheme.typography.headlineMediumEmphasized
                                )

                                if (launch.isPracticeMode) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = "Modalità pratica · nessun impatto sulle statistiche",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                if (isNewPersonalBest) {
                                    Surface(
                                        shape = CircleShape,
                                        color = pillars.logic.copy(alpha = 0.18f),
                                        modifier = Modifier.testTag("new_personal_record_badge")
                                    ) {
                                        Text(
                                            text = "Nuovo record personale (prec. ${launch.previousBestScore} pt)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = pillars.logic,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                if (res.unlockedNextLevel) {
                                    Surface(shape = CircleShape, color = pillars.success.copy(alpha = 0.18f)) {
                                        Text(
                                            text = "Livello ${res.level + 1} sbloccato",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = pillars.success,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnimatedResultStatPill(stringResource(R.string.game_score_label), res.score, " pt", Modifier.weight(1f))
                                    AnimatedResultStatPill(stringResource(R.string.game_accuracy_label), res.accuracyPercent, "%", Modifier.weight(1f))
                                    ReactionTimeStatPill(
                                        reactionMs = res.avgReactionMs,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (newlyUnlockedBadges.isNotEmpty() && !launch.isPracticeMode) {
                                    NewlyUnlockedBadgesBanner(
                                        badges = newlyUnlockedBadges,
                                        isCloudSynced = isCloudSynced
                                    )
                                }

                                if (deltaVsAvgPct != null) {
                                    val deltaText = when {
                                        deltaVsAvgPct > 0 -> "+$deltaVsAvgPct% rispetto alla tua media (${launch.previousAvgScore} pt)"
                                        deltaVsAvgPct < 0 -> "$deltaVsAvgPct% rispetto alla tua media (${launch.previousAvgScore} pt) · ottimo allenamento"
                                        else -> "In linea con la tua media (${launch.previousAvgScore} pt)"
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("session_delta_avg_pill")
                                    ) {
                                        Text(
                                            text = deltaText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                // 1v1 Duel Comparison (supports both scored and open challenges)
                                val duel = launch.duelChallenge
                                if (duel != null) {
                                    val isOpenChallenge = duel.challengerScore <= 0
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.fillMaxWidth().testTag("duel_result_summary")
                                    ) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (isOpenChallenge) {
                                                Text(
                                                    text = "Sfida aperta con ${duel.challengerName}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                val openSec = String.format(java.util.Locale.ITALIAN, "%.1f s", res.avgReactionMs / 1000f)
                                                Text(
                                                    text = "Il tuo punteggio è ${res.score} pt (${res.accuracyPercent}% · $openSec). Condividilo per far vedere chi ha vinto.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            } else {
                                                val deltaMs = res.avgReactionMs - duel.challengerReactionMs
                                                val userWon = res.score > duel.challengerScore
                                                val isTie = res.score == duel.challengerScore
                                                Text(
                                                    text = when {
                                                        userWon -> "Hai superato ${duel.challengerName}"
                                                        isTie -> "Pareggio con ${duel.challengerName}"
                                                        else -> "Duello con ${duel.challengerName}"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Punteggio: Tu ${res.score} pt vs ${duel.challengerScore} pt",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    text = "Precisione: Tu ${res.accuracyPercent}% vs ${duel.challengerAccuracy}%",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                val deltaSec = deltaMs / 1000f
                                                val deltaFormatted = String.format(java.util.Locale.ITALIAN, "%.1f", kotlin.math.abs(deltaSec))
                                                Text(
                                                    text = "Reazione: ${if (deltaMs <= 0) "-$deltaFormatted s (più veloce)" else "+$deltaFormatted s"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (launch.isPracticeMode) {
                                    Button(
                                        onClick = onStartOfficialAfterPractice,
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(ButtonDefaults.MediumContainerHeight)
                                            .testTag("start_official_after_practice_button")
                                    ) {
                                        Text("Inizia partita ufficiale", style = MaterialTheme.typography.titleMedium)
                                    }
                                    OutlinedButton(
                                        onClick = onExit,
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("Torna ad Allenati")
                                    }
                                } else {
                                    if (launch.dailyCircuitStage != null && launch.dailyCircuitStage + 1 < launch.dailyCircuitTotalStages) {
                                        Button(
                                            onClick = onAdvanceCircuit,
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight)
                                        ) {
                                            val nextLabel = launch.customCircuitLabel ?: "Prossimo pilastro"
                                            Text(
                                                "$nextLabel (${launch.dailyCircuitStage + 2}/${launch.dailyCircuitTotalStages})",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    } else if (res.unlockedNextLevel && !isCompetitiveMatch) {
                                        Button(
                                            onClick = { onNextLevel(res.level + 1) },
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(ButtonDefaults.MediumContainerHeight)
                                                .testTag("go_next_level_button")
                                        ) {
                                            Text(
                                                stringResource(R.string.game_next_level_cta, res.level + 1),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        TextButton(
                                            onClick = onExit,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.game_back_home))
                                        }
                                    } else {
                                        Button(
                                            onClick = onExit,
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight)
                                        ) {
                                            Text(stringResource(R.string.game_back_home), style = MaterialTheme.typography.titleMedium)
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            // Competitive matches (tournament/duel) keep their exact fair seed on replay.
                                            onClick = { onReplayWithSeed(if (isCompetitiveMatch) launch.seed else launch.seed + 101) },
                                            shapes = ButtonDefaults.shapes(),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                stringResource(if (isCompetitiveMatch) R.string.game_retry else R.string.game_replay),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val msg = DuelLinkCodec.buildShareMessage(
                                                    gameId = res.gameId,
                                                    level = res.level,
                                                    seed = launch.seed,
                                                    challengerName = profile.displayName,
                                                    score = res.score,
                                                    reactionMs = res.avgReactionMs,
                                                    accuracy = res.accuracyPercent
                                                )
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, msg)
                                                }
                                                context.startActivity(Intent.createChooser(send, "Sfida 1v1 AllenaMente"))
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Sfida 1v1", maxLines = 1, overflow = TextOverflow.Ellipsis)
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

        if (celebrationTick > 0) {
            CelebrationParticlesCanvas(triggerKey = celebrationTick)
        }
    }
}

@Composable
private fun AnimatedResultStatPill(
    label: String,
    numericValue: Int,
    suffix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(com.example.ui.theme.BentoTokens.StatCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            com.example.ui.theme.BentoTokens.TileBorderWidth,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedCounterText(
                targetValue = numericValue,
                suffix = suffix,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReactionTimeStatPill(
    reactionMs: Int,
    modifier: Modifier = Modifier
) {
    val pillars = LocalPillarColors.current
    val isDark = LocalStyleTokens.current.isDark
    val accent = when {
        reactionMs <= 1000 -> pillars.success
        reactionMs <= 2200 -> pillars.memory
        else -> pillars.warning
    }
    val formatted = remember(reactionMs) {
        String.format(java.util.Locale.ITALIAN, "%.1f s", reactionMs.coerceAtLeast(0) / 1000f)
    }
    Surface(
        shape = RoundedCornerShape(com.example.ui.theme.BentoTokens.StatCornerRadius),
        color = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
        border = BorderStroke(
            com.example.ui.theme.BentoTokens.TileBorderWidth,
            accent.copy(alpha = 0.45f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = formatted,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.game_reaction_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
