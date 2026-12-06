package com.example.ui.screens

import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.example.R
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialShapes
import com.example.ui.components.MorphPop
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SessionResult
import com.example.data.model.UserProfile
import com.example.data.model.gameById
import com.example.engine.AchievementBadge
import com.example.engine.DuelLinkCodec
import com.example.engine.FocusSoundscape
import com.example.engine.FocusSoundscapeEngine
import com.example.engine.SoundSynthEngine
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.components.AmbientAuraBackdrop
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.CelebrationParticlesCanvas
import com.example.ui.components.NewlyUnlockedBadgesBanner
import com.example.ui.components.ShimmerPrimaryButton
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalStyleTokens
import com.example.viewmodel.ActiveGameLaunch
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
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
    onExit: () -> Unit
) {

    val context = LocalContext.current
    val game = remember(launch.gameId) { gameById(launch.gameId) }
    val pillars = LocalPillarColors.current
    val style = LocalStyleTokens.current
    val adaptive = LocalAdaptiveLayout.current
    val nightCalm = style.nightCalmAudio
    val selectedSoundscape by FocusSoundscapeEngine.selectedSoundscape.collectAsStateWithLifecycle()

    var phase by remember(launch) { mutableStateOf("tutorial") } // tutorial -> countdown -> playing -> result
    var countdown by remember(launch) { mutableIntStateOf(3) }
    // Leaving a game in progress throws the attempt away: ask first (back gesture or top-bar arrow).
    var showExitConfirm by remember(launch) { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        if (phase == "playing" || phase == "countdown") showExitConfirm = true else onExit()
    }
    BackHandler { requestExit() }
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
                Button(onClick = { showExitConfirm = false }) {
                    Text(stringResource(R.string.game_exit_cancel))
                }
            }
        )
    }
    var playStartMs by remember(launch) { mutableLongStateOf(System.currentTimeMillis()) }
    var celebrationTick by remember { mutableIntStateOf(0) }

    DisposableEffect(phase, selectedSoundscape, profile.soundEnabled, nightCalm) {
        if (phase == "playing" && profile.soundEnabled && selectedSoundscape != FocusSoundscape.OFF) {
            FocusSoundscapeEngine.start(selectedSoundscape, true, nightCalm)
        } else {
            FocusSoundscapeEngine.stop()
        }
        onDispose {
            FocusSoundscapeEngine.stop()
        }
    }

    LaunchedEffect(phase) {
        if (phase == "countdown") {
            for (n in 3 downTo 1) {
                countdown = n
                SoundSynthEngine.playTap(profile.soundEnabled, nightCalm)
                delay(650)
            }
            playStartMs = System.currentTimeMillis()
            phase = "playing"
        }
    }

    LaunchedEffect(sessionResult) {
        if (sessionResult != null) {
            phase = "result"
            celebrationTick += 1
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Esci dall'esercizio")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(game.titleIt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = buildString {
                            append("Lv.${launch.level}")
                            if (launch.isPracticeMode) append(" • Modalità Pratica")
                            if (launch.dailyCircuitStage != null) {
                                val lbl = launch.customCircuitLabel ?: "Circuito"
                                append(" • $lbl ${launch.dailyCircuitStage + 1}/${launch.dailyCircuitTotalStages}")
                            }
                            if (launch.tournamentSpec != null) append(" • Torneo ${launch.tournamentSpec.weekKey}")
                            if (launch.isMicroSpark) append(" • Micro-Scintilla 60s")
                            if (launch.duelChallenge != null) append(" • Duello 1v1")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (launch.isPracticeMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "Pratica",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                } else if (launch.zenMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)))
                        .togetherWith(
                            fadeOut(tween(180)) + scaleOut(targetScale = 1.03f, animationSpec = tween(180))
                        )
                },
                label = "game_session_phase_transition"
            ) { activePhase ->
            when (activePhase) {
                "tutorial" -> {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = "${game.pillar.titleIt.uppercase()} • ${game.neuroTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Text(game.titleIt, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                            Text(
                                text = game.microTutorialIt,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (launch.isPracticeMode) {
                                Text(
                                    text = "Modalità Pratica senza penalità: prova liberamente la meccanica senza modificare punteggi o statistiche.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    textAlign = TextAlign.Center
                                )
                            } else if (launch.zenMode) {
                                Text(
                                    text = "Modalità Flusso Zen attiva: nessun timer, concentrati sul ragionamento.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (profile.soundEnabled) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Paesaggio Sonoro Focus",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FocusSoundscape.entries.forEach { scape ->
                                            FilterChip(
                                                selected = selectedSoundscape == scape,
                                                onClick = { FocusSoundscapeEngine.selectSoundscape(context, scape) },
                                                label = { Text(scape.labelIt, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                            ShimmerPrimaryButton(
                                onClick = {
                                    if (launch.zenMode || launch.isPracticeMode) {
                                        playStartMs = System.currentTimeMillis()
                                        phase = "playing"
                                    } else {
                                        phase = "countdown"
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("game_begin_button")
                            ) {
                                Text(
                                    text = when {
                                        launch.isPracticeMode -> "Avvia Prova Guidata"
                                        launch.zenMode -> "Inizia in Flusso Zen"
                                        else -> "Pronto! (3-2-1)"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                "countdown" -> {
                    val primaryAccent = MaterialTheme.colorScheme.primary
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
                        MorphPop(
                            key = countdown,
                            from = MaterialShapes.Circle,
                            to = tickShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(180.dp)
                        ) {
                            Text(
                                text = "$countdown",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                "playing" -> {
                    GameBoardDispatcher(
                        gameId = launch.gameId,
                        level = launch.level,
                        seed = launch.seed,
                        zenMode = launch.zenMode,
                        soundEnabled = profile.soundEnabled,
                        nightCalm = nightCalm,
                        onCompleted = { score, accuracy, avgRt ->
                            val durationSec = ((System.currentTimeMillis() - playStartMs) / 1000L).toInt().coerceIn(1, 3600)
                            onCompleteGame(
                                SessionResult(
                                    gameId = launch.gameId,
                                    pillar = game.pillar,
                                    level = launch.level,
                                    score = score.coerceIn(0, 10000),
                                    accuracyPercent = accuracy.coerceIn(0, 100),
                                    avgReactionMs = avgRt.coerceIn(100, 60000),
                                    durationSec = durationSec,
                                    zenModeUsed = launch.zenMode,
                                    duelSeed = launch.seed
                                )
                            )
                        }
                    )
                }

                "result" -> {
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
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.5.dp,
                                if (isNewPersonalBest) pillars.logic else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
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
                                    text = if (launch.isPracticeMode) "Prova Completata!" else "Sessione Completata!",
                                    style = MaterialTheme.typography.headlineMedium
                                )

                                if (launch.isPracticeMode) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = "Modalità Pratica • Nessun impatto sulle statistiche",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                if (isNewPersonalBest) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = pillars.logic.copy(alpha = 0.18f),
                                        modifier = Modifier.testTag("new_personal_record_badge")
                                    ) {
                                        Text(
                                            text = "Nuovo Record Personale! (prec. ${launch.previousBestScore} pt)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = pillars.logic,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                if (res.unlockedNextLevel) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = pillars.success.copy(alpha = 0.18f)) {
                                        Text(
                                            text = "Livello ${res.level + 1} sbloccato!",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = pillars.success,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnimatedResultStatPill("Punteggio", res.score, " pt", Modifier.weight(1f))
                                    AnimatedResultStatPill("Accuratezza", res.accuracyPercent, "%", Modifier.weight(1f))
                                    AnimatedResultStatPill("Reazione", res.avgReactionMs, "ms", Modifier.weight(1f))
                                }

                                if (newlyUnlockedBadges.isNotEmpty() && !launch.isPracticeMode) {
                                    NewlyUnlockedBadgesBanner(
                                        badges = newlyUnlockedBadges,
                                        isCloudSynced = isCloudSynced
                                    )
                                }

                                if (deltaVsAvgPct != null) {
                                    val deltaText = when {
                                        deltaVsAvgPct > 0 -> "+$deltaVsAvgPct% rispetto alla tua media su questo gioco (${launch.previousAvgScore} pt)"
                                        deltaVsAvgPct < 0 -> "$deltaVsAvgPct% rispetto alla tua media (${launch.previousAvgScore} pt) — ottimo allenamento!"
                                        else -> "Perfettamente in linea con la tua media (${launch.previousAvgScore} pt)"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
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

                                // 1v1 Duel Split Comparison (Tu vs Amico)
                                val duel = launch.duelChallenge
                                if (duel != null) {
                                    val deltaMs = res.avgReactionMs - duel.challengerReactionMs
                                    val userWon = res.score >= duel.challengerScore
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = if (userWon) "Hai vinto il Duello vs ${duel.challengerName}!" else "Duello vs ${duel.challengerName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Punteggio: Tu ${res.score} pt vs ${duel.challengerScore} pt",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = "Accuratezza: Tu ${res.accuracyPercent}% vs ${duel.challengerAccuracy}%",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = "Delta Reazione: ${if (deltaMs <= 0) "${deltaMs}ms (più veloce!)" else "+${deltaMs}ms"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                if (launch.isPracticeMode) {
                                    Button(
                                        onClick = onStartOfficialAfterPractice,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("start_official_after_practice_button")
                                    ) {
                                        Text("Pronto! Inizia Partita Ufficiale")
                                    }
                                    OutlinedButton(
                                        onClick = onExit,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("Torna alla Palestra")
                                    }
                                } else {
                                    if (launch.dailyCircuitStage != null && launch.dailyCircuitStage + 1 < launch.dailyCircuitTotalStages) {
                                        Button(
                                            onClick = onAdvanceCircuit,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().height(52.dp)
                                        ) {
                                            val nextLabel = launch.customCircuitLabel ?: "Prossimo Pilastro"
                                            Text("$nextLabel (${launch.dailyCircuitStage + 2}/${launch.dailyCircuitTotalStages})")
                                        }
                                    } else {
                                        Button(
                                            onClick = onExit,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().height(52.dp)
                                        ) {
                                            Text("Torna alla Dashboard")
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            onClick = { onReplayWithSeed(launch.seed + 101) },
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            // "Nuovo Schema" wrapped onto two clipped lines on phones.
                                            Text("Rigioca", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                            shape = RoundedCornerShape(14.dp),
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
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
