package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.runtime.getValue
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

        item(key = "bento") {
            PillarBentoGrid(
                todayStat = todayStat,
                onLaunchPillar = { pillar ->
                    val candidate = com.example.data.model.GAMES_CATALOG.firstOrNull { it.pillar == pillar }
                        ?: balanceInsight.recommendedGame
                    onLaunchGame(candidate.id)
                }
            )
        }

        item(key = "hero") {
            RitualHeroCard(
                energyCheckIn = energyCheckIn,
                ringsDone = ringsDone,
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
private fun PillarBentoGrid(
    todayStat: DailyStat?,
    onLaunchPillar: (CognitivePillar) -> Unit
) {
    val rows = listOf(
        listOf(CognitivePillar.LOGIC, CognitivePillar.MEMORY),
        listOf(CognitivePillar.REFLEX, CognitivePillar.EMPATHY)
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { pillar ->
                    val done = when (pillar) {
                        CognitivePillar.LOGIC -> todayStat?.logicCompleted == true
                        CognitivePillar.MEMORY -> todayStat?.memoryCompleted == true
                        CognitivePillar.REFLEX -> todayStat?.reflexCompleted == true
                        CognitivePillar.EMPATHY -> todayStat?.empathyCompleted == true
                    }
                    PillarBentoTile(
                        pillar = pillar,
                        completed = done,
                        onClick = { onLaunchPillar(pillar) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PillarBentoTile(
    pillar: CognitivePillar,
    completed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = com.example.ui.components.pillarColor(pillar)
    val isDark = com.example.ui.theme.LocalStyleTokens.current.isDark
    val tileBg = com.example.ui.theme.BentoTokens.tileFill(accent, isDark)
    val tileBorder = com.example.ui.theme.BentoTokens.tileBorder(accent, active = completed)
    val interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = com.example.ui.theme.LocalReduceMotion.current
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) com.example.ui.theme.BentoTokens.TilePressScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "bento_scale_${pillar.name}"
    )
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.TileCornerRadius),
        color = tileBg,
        border = androidx.compose.foundation.BorderStroke(com.example.ui.theme.BentoTokens.TileBorderWidth, tileBorder),
        modifier = modifier
            .height(118.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("bento_pillar_${pillar.name}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
        ) {
            // Subtle oversized organic M3E watermark shape in the top-right corner
            val shape = com.example.ui.components.rememberPolygonShape(com.example.ui.components.pillarShape(pillar))
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(86.dp)
                    .padding(top = 0.dp)
                    .graphicsLayer {
                        translationX = 18.dp.toPx()
                        translationY = (-16).dp.toPx()
                    }
                    .background(accent.copy(alpha = if (isDark) 0.22f else 0.20f), shape = shape)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = com.example.ui.components.pillarIcon(pillar),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pillar.titleIt,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (completed) accent else accent.copy(alpha = 0.18f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completato",
                                    tint = com.example.ui.components.onAccent(accent),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = if (completed) "Fatto" else "Pronto",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (completed) com.example.ui.components.onAccent(accent) else accent
                            )
                        }
                    }
                }
            }
        }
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
    onSelectEnergyCheckIn: (EnergyCheckIn) -> Unit,
    onStart: () -> Unit
) {
    val heroBrush = androidx.compose.runtime.remember {
        androidx.compose.ui.graphics.Brush.linearGradient(
            colors = listOf(Color(0xFF0E3D36), Color(0xFF175C50))
        )
    }
    Card(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_ritual_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush)
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (ringsDone >= 4) "Obiettivo completo" else "Sfida del giorno",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFD5F7EC)
                        ) {
                            Text(
                                text = energyCheckIn.durationLabelIt.substringBefore(" •"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0B3B33),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    AnimatedContent(targetState = energyCheckIn, label = "ritual_title") { slot ->
                        Text(
                            text = if (ringsDone >= 4) "4/4 pilastri completati · continua pure!" else slot.subtitleIt.substringBefore(" ("),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Compact energy selector pills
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
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White,
                            checkedContainerColor = Color(0xFFD5F7EC),
                            checkedContentColor = Color(0xFF0B3B33)
                        ),
                        contentPadding = ButtonDefaults.ExtraSmallContentPadding,
                        modifier = Modifier.weight(1f).semantics { role = Role.RadioButton }.testTag("energy_chip_${slot.name}")
                    ) {
                        Text(slot.shortLabelIt, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Button(
                onClick = onStart,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0E3D36)
                ),
                contentPadding = ButtonDefaults.MediumContentPadding,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("start_daily_circuit_button")
            ) {
                Icon(
                    if (ringsDone >= 4) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize)
                )
                Spacer(Modifier.width(ButtonDefaults.MediumIconSpacing))
                Text(
                    text = if (ringsDone >= 4) "Allenati ancora" else "Inizia ora →",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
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
