package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.engine.FocusSoundscape
import com.example.engine.FocusSoundscapeEngine
import com.example.ui.theme.LocalPillarColors
import kotlinx.coroutines.delay

/**
 * Idea #3: Anti-Fatigue Active Cognitive Recovery Dialog (45-second 4-4-6 rhythmic breathing
 * & ocular decompression pause). Gently protects users from burnout or rushed streak fatigue.
 */
@Composable
fun RecoveryBreathingDialog(
    reasonIt: String,
    soundEnabled: Boolean,
    nightCalm: Boolean,
    onLaunchCalmZenGame: () -> Unit,
    onDismiss: () -> Unit
) {
    val pillars = LocalPillarColors.current
    val totalSeconds = 45
    var secondsLeft by remember { mutableIntStateOf(totalSeconds) }

    DisposableEffect(soundEnabled, nightCalm) {
        if (soundEnabled) {
            FocusSoundscapeEngine.start(FocusSoundscape.ALPHA_PULSE, true, nightCalm)
        }
        onDispose {
            FocusSoundscapeEngine.stop()
        }
    }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    // 14-second breathing cycle: 0..3 Inhale (4s), 4..7 Hold (4s), 8..13 Exhale (6s)
    val elapsed = totalSeconds - secondsLeft
    val cyclePos = elapsed % 14
    val (phaseLabel, targetScale) = when {
        secondsLeft == 0 -> "Recupero completato" to 0.72f
        cyclePos < 4 -> "Inspira lentamente…" to 1.0f
        cyclePos < 8 -> "Trattieni dolcemente…" to 1.0f
        else -> "Espira e rilassa le spalle…" to 0.48f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1200, easing = LinearEasing),
        label = "breathing_ring"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = pillars.memory

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recovery_breathing_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Spa, contentDescription = null, tint = primaryColor)
                    Text(
                        text = "Recupero Cognitivo • 45s",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = reasonIt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .semantics { contentDescription = "Cerchio guida respirazione: $phaseLabel, $secondsLeft secondi rimasti" },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(170.dp)) {
                        val maxR = size.minDimension / 2f
                        drawCircle(
                            color = accentColor.copy(alpha = 0.14f),
                            radius = maxR
                        )
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.24f),
                            radius = maxR * animatedScale
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = maxR * animatedScale,
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (secondsLeft > 0) "${secondsLeft}s" else "Pronto",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = phaseLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Text(
                    text = "Distogli lo sguardo per un istante su un punto lontano per rilassare gli occhi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = {
                        FocusSoundscapeEngine.stop()
                        onLaunchCalmZenGame()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("recovery_launch_zen_button")
                ) {
                    Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Continua in Flusso Zen")
                }

                OutlinedButton(
                    onClick = {
                        FocusSoundscapeEngine.stop()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("recovery_close_button")
                ) {
                    Text(if (secondsLeft == 0) "Torna alla Home" else "Chiudi pausa")
                }
            }
        }
    }
}
