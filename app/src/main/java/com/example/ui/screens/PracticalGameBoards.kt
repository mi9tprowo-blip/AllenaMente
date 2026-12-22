package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.PracticalGamesEngine
import com.example.engine.SoundSynthEngine
import com.example.ui.theme.BentoTokens
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LocalStyleTokens

@Composable
fun QuickMathBoard(
    level: Int,
    seed: Int,
    soundEnabled: Boolean,
    nightCalm: Boolean,
    roundCount: Int = 6,
    onCompleted: (score: Int, accuracy: Int, avgReactionMs: Int) -> Unit
) {
    val pillars = LocalPillarColors.current
    val isDark = LocalStyleTokens.current.isDark
    val reduceMotion = LocalReduceMotion.current
    val questions = remember(level, seed, roundCount) {
        PracticalGamesEngine.generateQuickMathRound(level = level, seed = seed, roundCount = roundCount)
    }
    var index by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var chosenIndex by remember { mutableStateOf<Int?>(null) }

    val q = questions[index]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_math_board"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = pillars.logic, modifier = Modifier.size(18.dp))
                Text(q.categoryIt, style = MaterialTheme.typography.titleSmall, color = pillars.logic, fontWeight = FontWeight.Bold)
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
                        modifier = Modifier.testTag("quick_math_combo_pill")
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
                Text("${index + 1}/${questions.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / questions.size },
            color = pillars.logic,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, pillars.logic.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = q.promptIt,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            q.options.forEachIndexed { optIdx, label ->
                val revealed = chosenIndex != null
                val isSelected = chosenIndex == optIdx
                val isCorrect = optIdx == q.correctIndex
                val containerColor = when {
                    revealed && isCorrect -> pillars.success.copy(alpha = 0.22f)
                    revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    revealed && isCorrect -> pillars.success
                    revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Button(
                    onClick = {
                        if (chosenIndex != null) return@Button
                        val rt = (System.currentTimeMillis() - startMs).coerceIn(250L, 12000L)
                        rtSum += rt
                        chosenIndex = optIdx
                        if (optIdx == q.correctIndex) {
                            correctCount += 1
                            combo += 1
                            SoundSynthEngine.playCorrect(soundEnabled, nightCalm)
                        } else {
                            combo = 0
                            SoundSynthEngine.playError(soundEnabled, nightCalm)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = containerColor,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("quick_math_option_$optIdx")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (revealed && isCorrect) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Risposta corretta",
                                tint = pillars.success,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (revealed && isSelected) {
                            Icon(
                                Icons.Rounded.Cancel,
                                contentDescription = "Risposta errata",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (chosenIndex != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = pillars.logic, modifier = Modifier.size(18.dp))
                    Text(q.explanationIt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Button(
                onClick = {
                    if (index + 1 >= questions.size) {
                        val acc = ((correctCount * 100) / questions.size).coerceIn(0, 100)
                        val avgRt = (rtSum / questions.size.coerceAtLeast(1)).toInt()
                        val speedBonus = ((4500 - avgRt).coerceAtLeast(0) / 14)
                        val score = (acc * 7 + speedBonus + level * 4).coerceIn(100, 1600)
                        onCompleted(score, acc, avgRt)
                    } else {
                        index += 1
                        chosenIndex = null
                        startMs = System.currentTimeMillis()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("quick_math_next_button")
            ) {
                Text(if (index + 1 >= questions.size) "Completa Sessione" else "Prossimo Calcolo")
            }
        }
    }
}

@Composable
fun VerbalCompassBoard(
    level: Int,
    seed: Int,
    soundEnabled: Boolean,
    nightCalm: Boolean,
    roundCount: Int = 5,
    onCompleted: (score: Int, accuracy: Int, avgReactionMs: Int) -> Unit
) {
    val pillars = LocalPillarColors.current
    val isDark = LocalStyleTokens.current.isDark
    val reduceMotion = LocalReduceMotion.current
    val challenges = remember(level, seed, roundCount) {
        PracticalGamesEngine.generateVerbalRound(level = level, seed = seed, roundCount = roundCount)
    }
    var index by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var chosenIndex by remember { mutableStateOf<Int?>(null) }

    val ch = challenges[index]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verbal_compass_board"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = pillars.memory, modifier = Modifier.size(18.dp))
                Text(ch.categoryIt, style = MaterialTheme.typography.titleSmall, color = pillars.memory, fontWeight = FontWeight.Bold)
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
                        modifier = Modifier.testTag("verbal_combo_pill")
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
                Text("${index + 1}/${challenges.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / challenges.size },
            color = pillars.memory,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, pillars.memory.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = ch.promptIt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pillars.memory.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = ch.focusWordIt,
                        style = MaterialTheme.typography.titleLarge,
                        color = pillars.memory,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ch.options.forEachIndexed { optIdx, label ->
                val revealed = chosenIndex != null
                val isSelected = chosenIndex == optIdx
                val isCorrect = optIdx == ch.correctIndex
                val containerColor = when {
                    revealed && isCorrect -> pillars.success.copy(alpha = 0.22f)
                    revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    revealed && isCorrect -> pillars.success
                    revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Button(
                    onClick = {
                        if (chosenIndex != null) return@Button
                        val rt = (System.currentTimeMillis() - startMs).coerceIn(300L, 14000L)
                        rtSum += rt
                        chosenIndex = optIdx
                        if (optIdx == ch.correctIndex) {
                            correctCount += 1
                            combo += 1
                            SoundSynthEngine.playCorrect(soundEnabled, nightCalm)
                        } else {
                            combo = 0
                            SoundSynthEngine.playError(soundEnabled, nightCalm)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = containerColor,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("verbal_option_$optIdx")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (revealed && isCorrect) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Risposta corretta",
                                tint = pillars.success,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (revealed && isSelected) {
                            Icon(
                                Icons.Rounded.Cancel,
                                contentDescription = "Risposta errata",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (chosenIndex != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, tint = pillars.memory, modifier = Modifier.size(18.dp))
                    Text(ch.tipIt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = {
                    if (index + 1 >= challenges.size) {
                        val acc = ((correctCount * 100) / challenges.size).coerceIn(0, 100)
                        val avgRt = (rtSum / challenges.size.coerceAtLeast(1)).toInt()
                        val speedBonus = ((5000 - avgRt).coerceAtLeast(0) / 16)
                        val score = (acc * 7 + speedBonus + level * 4).coerceIn(100, 1600)
                        onCompleted(score, acc, avgRt)
                    } else {
                        index += 1
                        chosenIndex = null
                        startMs = System.currentTimeMillis()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("verbal_next_button")
            ) {
                Text(if (index + 1 >= challenges.size) "Completa Sessione" else "Prossima Parola")
            }
        }
    }
}
