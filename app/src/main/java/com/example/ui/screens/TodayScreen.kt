package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.DuelChallenge
import com.example.data.model.UserProfile
import com.example.data.model.gameById
import com.example.engine.CognitiveBalanceInsight
import com.example.engine.EnergyCheckIn
import com.example.engine.WeeklyGoalProgress
import com.example.ui.components.DailyPillarBadge
import com.example.ui.components.GroupedListItem
import com.example.ui.components.ListGroup
import com.example.ui.components.MainTabScaffold
import com.example.ui.components.PillarShapeIcon
import com.example.ui.components.ProfileAvatarButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalPillarColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * "Oggi": one screen, one job. The daily ritual is the hero; everything else is either a single
 * contextual card (duel, calibration, recovery) or lives in another destination:
 * theme toggle / guide / feedback -> Profilo, tournament / 60s spark / programs -> Allenati,
 * speed index / badges -> Progressi.
 */
@Composable
fun TodayScreen(
    profile: UserProfile,
    todayStat: DailyStat?,
    todayDateKey: String,
    pendingDuel: DuelChallenge?,
    balanceInsight: CognitiveBalanceInsight,
    energyCheckIn: EnergyCheckIn,
    weeklyGoalProgress: WeeklyGoalProgress,
    onSelectEnergyCheckIn: (EnergyCheckIn) -> Unit,
    onStartDailyCircuit: () -> Unit,
    onLaunchGame: (gameId: String) -> Unit,
    onAcceptDuel: (DuelChallenge) -> Unit,
    onDismissDuel: () -> Unit,
    onOpenRecoveryBreak: () -> Unit,
    onOpenCalibration: () -> Unit,
    onSkipCalibration: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val ringsDone = todayStat?.completedRingsCount ?: 0
    val dateLabel = androidx.compose.runtime.remember(todayDateKey) {
        val parsedDate = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(todayDateKey)
        }.getOrNull() ?: Date()
        SimpleDateFormat("EEEE d MMMM", Locale.ITALIAN).format(parsedDate)
            .replaceFirstChar { it.uppercase() }
    }

    MainTabScaffold(
        title = "Ciao, ${profile.displayName}",
        subtitle = dateLabel,
        actions = { ProfileAvatarButton(profile.displayName, onOpenProfile) }
    ) {
        item(key = "streak") { StreakStrip(profile, todayDateKey) }

        // At most ONE contextual card, by priority (before: up to five banners stacked on Home).
        val contextual: (@Composable () -> Unit)? = when {
            pendingDuel != null -> { { DuelCard(pendingDuel, onAcceptDuel, onDismissDuel) } }
            !profile.calibrationCompleted -> {
                {
                    ContextCard(
                        icon = Icons.Rounded.Tune,
                        accent = MaterialTheme.colorScheme.tertiary,
                        title = "Taratura iniziale",
                        body = "4 mini prove (circa 2 minuti) per partire dal livello giusto.",
                        actionLabel = "Inizia",
                        onAction = onOpenCalibration,
                        onDismiss = onSkipCalibration
                    )
                }
            }
            balanceInsight.needsRecoveryBreak -> {
                {
                    ContextCard(
                        icon = Icons.Rounded.Spa,
                        accent = LocalPillarColors.current.memory,
                        title = "Fai una pausa",
                        body = balanceInsight.recoveryReason,
                        actionLabel = "Respira 45 s",
                        onAction = onOpenRecoveryBreak
                    )
                }
            }
            else -> null
        }
        if (contextual != null) item(key = "context") { contextual() }

        item(key = "hero") {
            RitualHeroCard(
                energyCheckIn = energyCheckIn,
                ringsDone = ringsDone,
                todayStat = todayStat,
                onSelectEnergyCheckIn = onSelectEnergyCheckIn,
                onStart = onStartDailyCircuit
            )
        }

        item(key = "rec_header") { SectionHeader("Consigliato per te") }
        item(key = "rec") {
            val game = balanceInsight.recommendedGame
            ListGroup {
                GroupedListItem(
                    index = 0,
                    count = 1,
                    headline = game.titleIt,
                    supporting = balanceInsight.recommendationReason,
                    leading = { PillarShapeIcon(game.pillar) },
                    trailing = {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Gioca ${game.titleIt}", tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = { onLaunchGame(game.id) },
                    modifier = Modifier.testTag("home_recommended_game")
                )
            }
        }

        item(key = "week_header") { SectionHeader("Questa settimana") }
        item(key = "week") { WeekStrip(weeklyGoalProgress) }
    }
}

@Composable
private fun StreakStrip(profile: UserProfile, todayDateKey: String) {
    val pillars = LocalPillarColors.current
    val freezeProtectedToday = profile.lastFreezeUsedDate == todayDateKey
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        InfoPill(
            icon = Icons.Rounded.LocalFireDepartment,
            tint = pillars.streakFlame,
            text = when (profile.currentStreak) {
                0 -> "Nessuna serie"
                1 -> "1 giorno di serie"
                else -> "${profile.currentStreak} giorni di serie"
            }
        )
        InfoPill(
            icon = Icons.Rounded.AcUnit,
            tint = pillars.streakIce,
            text = when {
                freezeProtectedToday -> "Serie protetta oggi"
                profile.streakFreezesAvailable == 1 -> "1 protezione"
                else -> "${profile.streakFreezesAvailable} protezioni"
            }
        )
    }
}

@Composable
private fun InfoPill(icon: ImageVector, tint: Color, text: String) {
    Surface(shape = CircleShape, color = tint.copy(alpha = 0.14f)) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun RitualHeroCard(
    energyCheckIn: EnergyCheckIn,
    ringsDone: Int,
    todayStat: DailyStat?,
    onSelectEnergyCheckIn: (EnergyCheckIn) -> Unit,
    onStart: () -> Unit
) {
    val startColor = MaterialTheme.colorScheme.primaryContainer
    val endColor = androidx.compose.ui.graphics.lerp(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        0.55f
    )
    val heroBrush = androidx.compose.runtime.remember(startColor, endColor) {
        androidx.compose.ui.graphics.Brush.linearGradient(
            colors = listOf(startColor, endColor)
        )
    }
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_ritual_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush)
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Allenamento di oggi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "$ringsDone/4",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    AnimatedContent(targetState = energyCheckIn, label = "ritual_title") { slot ->
                        Text(
                            text = if (ringsDone >= 4) "Hai allenato tutti e 4 i pilastri" else slot.subtitleIt.substringBefore(" ("),
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

            // Connected button group (M3 Expressive): pick the moment in one tap.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                val entries = EnergyCheckIn.entries
                entries.forEachIndexed { i, slot ->
                    ToggleButton(
                        checked = energyCheckIn == slot,
                        onCheckedChange = { onSelectEnergyCheckIn(slot) },
                        shapes = when (i) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)
                        ),
                        contentPadding = ButtonDefaults.ExtraSmallContentPadding,
                        modifier = Modifier.weight(1f).semantics { role = Role.RadioButton }.testTag("energy_chip_${slot.name}")
                    ) {
                        Text(slot.shortLabelIt, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CognitivePillar.entries.forEach { p ->
                    val done = when (p) {
                        CognitivePillar.LOGIC -> todayStat?.logicCompleted == true
                        CognitivePillar.MEMORY -> todayStat?.memoryCompleted == true
                        CognitivePillar.REFLEX -> todayStat?.reflexCompleted == true
                        CognitivePillar.EMPATHY -> todayStat?.empathyCompleted == true
                    }
                    DailyPillarBadge(p, done)
                }
            }

            Button(
                onClick = onStart,
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.MediumContentPadding,
                modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight).testTag("start_daily_circuit_button")
            ) {
                Icon(
                    if (ringsDone >= 4) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize)
                )
                Spacer(Modifier.width(ButtonDefaults.MediumIconSpacing))
                Text(
                    text = when {
                        ringsDone >= 4 -> "Allenati ancora"
                        else -> "Inizia · ${energyCheckIn.durationLabelIt.substringBefore(" •")}"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun DuelCard(duel: DuelChallenge, onAccept: (DuelChallenge) -> Unit, onDismiss: () -> Unit) {
    val game = gameById(duel.gameId)
    // challengerScore == 0 means an open challenge (link shared before playing).
    val body = if (duel.challengerScore > 0) {
        "${game.titleIt} · livello ${duel.level}. Punteggio da battere: ${duel.challengerScore}."
    } else {
        "${game.titleIt} · livello ${duel.level}. Stesso schema per entrambi: chi fa meglio?"
    }
    ContextCard(
        icon = Icons.Rounded.SportsEsports,
        accent = MaterialTheme.colorScheme.secondary,
        title = "${duel.challengerName} ti sfida",
        body = body,
        actionLabel = "Accetta",
        onAction = { onAccept(duel) },
        onDismiss = onDismiss
    )
}

@Composable
private fun ContextCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().testTag("today_context_card")
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f), modifier = Modifier.size(40.dp)) {}
                Icon(icon, contentDescription = null, tint = accent)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Button(onClick = onAction, shapes = ButtonDefaults.shapes()) { Text(actionLabel) }
                    if (onDismiss != null) TextButton(onClick = onDismiss) { Text("Più tardi") }
                }
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Chiudi", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(progress: WeeklyGoalProgress) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = if (progress.goalReached) {
                    "Obiettivo raggiunto: ${progress.activeDaysThisWeek} giorni su ${progress.targetDays}"
                } else {
                    val n = progress.activeDaysThisWeek
                    "${if (n == 1) "1 giorno" else "$n giorni"} su ${progress.targetDays} di obiettivo"
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                progress.weekDayLabelsDone.forEach { (label, done) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.size(34.dp)
                            ) {}
                            if (done) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = label.take(1),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
