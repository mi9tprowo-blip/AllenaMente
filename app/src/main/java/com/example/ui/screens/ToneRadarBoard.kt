package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PsychologyAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.SoundSynthEngine
import com.example.engine.ToneRadarEngine
import com.example.ui.components.onAccent
import com.example.ui.theme.BentoTokens
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LocalStyleTokens

/**
 * Playable board for "Radar del Tono" (tone-radar), the 3rd Empathy game.
 * Built with Expressive Bento tokens, Dark/Light/Material You adaptive contrast,
 * GPU press-scale feedback, redundant color-blind cues (✓ / ✗ + labels + TalkBack semantics),
 * and user-paced explanations.
 */
@Composable
fun ToneRadarBoard(
    level: Int,
    seed: Int,
    soundEnabled: Boolean,
    nightCalm: Boolean,
    onCompleted: (score: Int, accuracy: Int, avgReactionMs: Int) -> Unit
) {
    val pillars = LocalPillarColors.current
    val isDark = LocalStyleTokens.current.isDark
    val reduceMotion = LocalReduceMotion.current
    val accent = pillars.empathy

    val rounds = remember(level, seed) {
        ToneRadarEngine.selectRounds(level = level, seed = seed, count = 5)
    }

    var currentIndex by remember(rounds) { mutableIntStateOf(0) }
    var selectedIndex by remember(rounds, currentIndex) { mutableStateOf<Int?>(null) }
    var correctCount by remember(rounds) { mutableIntStateOf(0) }
    var combo by remember(rounds) { mutableIntStateOf(0) }
    var totalReactionMs by remember(rounds) { mutableLongStateOf(0L) }
    var roundStartMs by remember(rounds, currentIndex) { mutableLongStateOf(System.currentTimeMillis()) }

    val scenario = rounds[currentIndex]
    val answered = selectedIndex != null
    val isLast = currentIndex == rounds.lastIndex

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BentoTokens.GridSpacing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = BentoTokens.tileFill(accent, isDark),
                border = BorderStroke(BentoTokens.TileBorderWidth, BentoTokens.tileBorder(accent, active = false))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.PsychologyAlt, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = scenario.channelIt,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = combo >= 2,
                    enter = if (reduceMotion) fadeIn() else fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleIn(initialScale = 0.85f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pillars.success.copy(alpha = if (isDark) 0.24f else 0.16f),
                        border = BorderStroke(BentoTokens.TileBorderWidth, pillars.success.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("tone_combo_pill")
                    ) {
                        Text(
                            text = stringResource(R.string.combo_streak_fmt, combo),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = pillars.success,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "${currentIndex + 1}/${rounds.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LinearProgressIndicator(
            progress = { (currentIndex + if (answered) 1 else 0).toFloat() / rounds.size.toFloat() },
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        // Message card
        Surface(
            shape = RoundedCornerShape(BentoTokens.HeroCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                BentoTokens.TileBorderWidth,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = scenario.contextIt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(BentoTokens.StatCornerRadius),
                    color = BentoTokens.tileFill(accent, isDark),
                    border = BorderStroke(BentoTokens.TileBorderWidth, BentoTokens.tileBorder(accent, active = false)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = scenario.messageIt,
                        style = MaterialTheme.typography.titleMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.tone_radar_prompt),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        // 4 accessible Tone option tiles
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            scenario.options.forEachIndexed { idx, option ->
                val isSelected = selectedIndex == idx
                val isCorrect = idx == scenario.correctIndex
                val interactionSource = remember(currentIndex, idx) { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (!answered && pressed && !reduceMotion) BentoTokens.RowPressScale else 1f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "tone_opt_scale_$idx"
                )

                val borderColor = when {
                    answered && isCorrect -> pillars.success
                    answered && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }
                val bgColor = when {
                    answered && isCorrect -> pillars.success.copy(alpha = if (isDark) 0.22f else 0.14f)
                    answered && isSelected && !isCorrect -> MaterialTheme.colorScheme.error.copy(alpha = if (isDark) 0.22f else 0.12f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                val statusLabel = when {
                    answered && isCorrect -> "Corretto"
                    answered && isSelected && !isCorrect -> "Errato"
                    else -> null
                }
                val semanticsText = buildString {
                    append(option.labelIt)
                    append(". ")
                    append(option.shortNeedIt)
                    if (statusLabel != null) {
                        append(". ")
                        append(statusLabel)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(BentoTokens.StatCornerRadius),
                    color = bgColor,
                    border = BorderStroke(if (answered && (isCorrect || isSelected)) 2.dp else BentoTokens.TileBorderWidth, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = semanticsText
                        }
                        .testTag("tone_option_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                enabled = !answered,
                                interactionSource = interactionSource,
                                indication = androidx.compose.material3.ripple()
                            ) {
                                val rt = (System.currentTimeMillis() - roundStartMs).coerceIn(300L, 25000L)
                                totalReactionMs += rt
                                selectedIndex = idx
                                if (isCorrect) {
                                    correctCount += 1
                                    combo += 1
                                    SoundSynthEngine.playCorrect(soundEnabled, nightCalm)
                                } else {
                                    combo = 0
                                    SoundSynthEngine.playTap(soundEnabled, nightCalm)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = option.labelIt,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = option.shortNeedIt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (answered && isCorrect) {
                            Surface(shape = CircleShape, color = pillars.success) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Risposta corretta",
                                        tint = onAccent(pillars.success),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "✓",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = onAccent(pillars.success),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else if (answered && isSelected) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.error) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Cancel,
                                        contentDescription = "Risposta errata",
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "✗",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onError,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // User-paced explanation card
        AnimatedVisibility(
            visible = answered,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(initialScale = 0.96f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(BentoTokens.StatCornerRadius),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(
                        BentoTokens.TileBorderWidth,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Lettura del sottotesto",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = scenario.insightIt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isLast) {
                            val avgRt = (totalReactionMs / rounds.size).toInt().coerceAtLeast(300)
                            val accuracy = ((correctCount.toFloat() / rounds.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
                            val score = ToneRadarEngine.calculateScore(
                                correctCount = correctCount,
                                totalCount = rounds.size,
                                avgReactionMs = avgRt,
                                level = level
                            )
                            onCompleted(score, accuracy, avgRt)
                        } else {
                            currentIndex += 1
                            roundStartMs = System.currentTimeMillis()
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ButtonDefaults.MediumContainerHeight)
                        .testTag("tone_next_button")
                ) {
                    Text(
                        text = if (isLast) stringResource(R.string.game_feedback_finish) else stringResource(R.string.game_feedback_next),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
