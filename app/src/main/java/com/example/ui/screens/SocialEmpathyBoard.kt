package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SocialScenarioEngine
import com.example.engine.SoundSynthEngine
import com.example.ui.theme.LocalPillarColors

/**
 * Idea #1: Playable Empathy & Real-Life Social Intelligence Lab ("Laboratorio Relazionale").
 * Trains negotiation, reading message subtext, team conflict de-escalation, and active listening
 * with immediate explanatory feedback after each choice.
 */
@Composable
fun SocialEmpathyBoard(
    level: Int,
    seed: Int,
    soundEnabled: Boolean,
    nightCalm: Boolean,
    onCompleted: (score: Int, accuracy: Int, avgReactionMs: Int) -> Unit
) {
    val pillars = LocalPillarColors.current
    val rounds = remember(level, seed) {
        SocialScenarioEngine.selectRoundScenarios(level = level, seed = seed, count = 4)
    }

    var currentIndex by remember(rounds) { mutableIntStateOf(0) }
    var selectedOptionIndex by remember(rounds, currentIndex) { mutableStateOf<Int?>(null) }
    var totalScore by remember(rounds) { mutableIntStateOf(0) }
    var totalAccuracyPoints by remember(rounds) { mutableIntStateOf(0) }
    var totalReactionMs by remember(rounds) { mutableLongStateOf(0L) }
    var roundStartMs by remember(rounds, currentIndex) { mutableLongStateOf(System.currentTimeMillis()) }

    val scenario = rounds[currentIndex]
    val answered = selectedOptionIndex != null

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pillars.empathy.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Forum, contentDescription = null, tint = pillars.empathy, modifier = Modifier.size(16.dp))
                    Text(
                        text = scenario.categoryIt,
                        style = MaterialTheme.typography.labelMedium,
                        color = pillars.empathy,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "Scenario ${currentIndex + 1}/${rounds.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LinearProgressIndicator(
            progress = { (currentIndex + if (answered) 1 else 0).toFloat() / rounds.size.toFloat() },
            color = pillars.empathy,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        // Scenario Context Card
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = scenario.contextIt,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = scenario.quoteIt,
                        style = MaterialTheme.typography.titleSmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        Text(
            text = "Come scegli di rispondere?",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        // 4 Response Options
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            scenario.options.forEachIndexed { idx, option ->
                val isSelected = selectedOptionIndex == idx
                val isBest = idx == scenario.bestIndex
                val borderColor = when {
                    answered && isBest -> pillars.success
                    answered && isSelected && !isBest -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val bgColor = when {
                    answered && isBest -> pillars.success.copy(alpha = 0.13f)
                    answered && isSelected && !isBest -> MaterialTheme.colorScheme.error.copy(alpha = 0.11f)
                    else -> MaterialTheme.colorScheme.surface
                }

                Card(
                    onClick = {
                        if (!answered) {
                            val rt = (System.currentTimeMillis() - roundStartMs).coerceIn(400L, 25000L)
                            totalReactionMs += rt
                            selectedOptionIndex = idx
                            totalAccuracyPoints += option.score
                            totalScore += (option.score * 2) + (level * 4)
                            if (isBest) {
                                SoundSynthEngine.playCorrect(soundEnabled, nightCalm)
                            } else {
                                SoundSynthEngine.playTap(soundEnabled, nightCalm)
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    border = BorderStroke(if (answered && (isBest || isSelected)) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("social_option_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (answered && isBest) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Risposta più efficace",
                                    tint = pillars.success,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (answered && isSelected) {
                                Icon(
                                    Icons.Rounded.Cancel,
                                    contentDescription = "Scelta meno efficace",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = option.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (answered && (isSelected || isBest)) {
                            Text(
                                text = option.feedbackIt,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isBest) pillars.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isBest) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Relational Insight + Next button
        AnimatedVisibility(visible = answered) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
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
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Chiave Relazionale",
                                style = MaterialTheme.typography.labelLarge,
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
                        if (currentIndex + 1 < rounds.size) {
                            currentIndex += 1
                            selectedOptionIndex = null
                            roundStartMs = System.currentTimeMillis()
                        } else {
                            val avgAcc = (totalAccuracyPoints / rounds.size).coerceIn(25, 100)
                            val avgRt = (totalReactionMs / rounds.size).toInt().coerceIn(500, 20000)
                            onCompleted(totalScore.coerceIn(200, 1200), avgAcc, avgRt)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("social_next_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (currentIndex + 1 < rounds.size) "Prossimo Scenario" else "Completa Laboratorio",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
