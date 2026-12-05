package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.DailyStat
import com.example.data.model.DuelChallenge
import com.example.data.model.UserProfile
import com.example.data.model.gameById
import com.example.engine.CognitiveBalanceInsight
import com.example.engine.EnergyCheckIn
import com.example.engine.WeeklyGoalProgress
import com.example.ui.components.AmbientAuraBackdrop
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.ShimmerPrimaryButton
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.WeeklyGoalBarCard
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalStyleTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    todayStat: DailyStat?,
    todayDateKey: String,
    pendingDuel: DuelChallenge?,
    balanceInsight: CognitiveBalanceInsight,
    energyCheckIn: EnergyCheckIn,
    weeklyGoalProgress: WeeklyGoalProgress,
    unlockedBadgesCount: Int = 0,
    totalBadgesCount: Int = 12,
    onSelectWeeklyGoalTarget: (Int) -> Unit,
    onSelectEnergyCheckIn: (EnergyCheckIn) -> Unit,
    onStartDailyCircuit: () -> Unit,
    onLaunchGame: (gameId: String) -> Unit,
    onAcceptDuel: (DuelChallenge) -> Unit,
    onDismissDuel: () -> Unit,
    onToggleZenMode: (Boolean) -> Unit,
    onToggleLightDark: () -> Unit,
    onOpenRecoveryBreak: () -> Unit,
    onOpenWeeklyTournament: () -> Unit,
    onLaunchMicroSpark: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFeedback: () -> Unit = {}
) {
    val pillars = LocalPillarColors.current
    val style = LocalStyleTokens.current
    val adaptive = LocalAdaptiveLayout.current
    val ringsDone = todayStat?.completedRingsCount ?: 0
    val freezeProtectedToday = profile.lastFreezeUsedDate == todayDateKey

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        AmbientAuraBackdrop()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (adaptive.useTwoPaneLayout) 1140.dp else 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (adaptive.isTabletOrFoldable) 24.dp else 18.dp,
                    vertical = 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar: Greeting + Streak + Streak Freeze + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenSettings() }
                        .testTag("home_profile_badges_entry")
                ) {
                    Text(
                        text = "Ciao, ${profile.displayName}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${profile.mascotEnum().labelIt} • $unlockedBadgesCount/$totalBadgesCount Badge",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLightDark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (style.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (style.isDark) "Passa al tema chiaro" else "Passa al tema scuro",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_tutorial_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = "Apri Guida Rapida",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Apri Profilo, Badge e Impostazioni",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Status Pills Row: Streak + Ghiaccio della Serie + Speed Index
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Streak Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pillars.streakFlame.copy(alpha = 0.13f),
                    border = BorderStroke(style.cardBorderWidth, pillars.streakFlame.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Serie giorni",
                            tint = pillars.streakFlame,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            AnimatedCounterText(
                                targetValue = profile.currentStreak,
                                suffix = " gg",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Serie attiva",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Ghiaccio della Serie (Monthly Streak Freeze)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pillars.streakIce.copy(alpha = 0.13f),
                    border = BorderStroke(style.cardBorderWidth, pillars.streakIce.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AcUnit,
                            contentDescription = "Ghiaccio della Serie",
                            tint = pillars.streakIce,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "${profile.streakFreezesAvailable}/1 protetto",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ghiaccio Serie",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (freezeProtectedToday) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pillars.streakIce.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, pillars.streakIce.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = pillars.streakIce)
                        Text(
                            text = "Il tuo Ghiaccio della Serie ha protetto lo streak dopo un giorno di pausa!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Incoming 1v1 Duel Banner if opened from deep link
            if (pendingDuel != null) {
                val duelGame = gameById(pendingDuel.gameId)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(style.cardBorderWidth, MaterialTheme.colorScheme.secondary)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = "Sfida 1v1 da ${pendingDuel.challengerName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = "${duelGame.titleIt} (Lv.${pendingDuel.level}) • Record da battere: ${pendingDuel.challengerScore} pt (${pendingDuel.challengerAccuracy}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onAcceptDuel(pendingDuel) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Accetta Sfida")
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .clickable { onDismissDuel() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("Dopo", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Adaptive layout blocks: stacked on Compact/Medium, 2-pane side-by-side on Expanded tablets
            val heroCircuitBlock: @Composable () -> Unit = {
                StaggeredEntrance(index = 0) {
                // MAIN HERO CARD: Circuito Neurale del Giorno (Single Focused Operational Card)
                Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(style.cardBorderWidth, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = if (style.cardBorderWidth > 1.dp) 0.dp else 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Bespoke editorial atmospheric artwork strip with seamless gradient fade
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_neural_hero_art),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = if (style.isDark) 0.52f else 0.72f,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = "RITUALE ADATTIVO • ${energyCheckIn.durationLabelIt.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = "$ringsDone/4",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (ringsDone >= 4) "Circuito completato!" else energyCheckIn.subtitleIt,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )

                    // Idea #2: 3-second Energy / Moment Check-in selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Come ti senti adesso?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            EnergyCheckIn.entries.forEach { slot ->
                                FilterChip(
                                    selected = energyCheckIn == slot,
                                    onClick = { onSelectEnergyCheckIn(slot) },
                                    label = { Text(slot.labelIt, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("energy_chip_${slot.name}")
                                )
                            }
                        }
                    }

                    // 4 Animated Pillar Completion Rings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DailyRingBadge("Logica", todayStat?.logicCompleted == true, pillars.logic)
                        DailyRingBadge("Memoria", todayStat?.memoryCompleted == true, pillars.memory)
                        DailyRingBadge("Riflessi", todayStat?.reflexCompleted == true, pillars.reflex)
                        DailyRingBadge("Empatia", todayStat?.empathyCompleted == true, pillars.empathy)
                    }

                    // Flusso Zen Quick Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = profile.zenFlowMode || energyCheckIn.preferZen,
                            onClick = { onToggleZenMode(!profile.zenFlowMode) },
                            label = {
                                Text(
                                    if (energyCheckIn.preferZen && !profile.zenFlowMode) {
                                        "Flusso Zen (Auto Sera)"
                                    } else {
                                        "Flusso Zen (Senza Timer)"
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.SelfImprovement,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("home_zen_mode_chip")
                        )
                        AnimatedCounterText(
                            targetValue = profile.speedIndex,
                            suffix = " pt",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    ShimmerPrimaryButton(
                        onClick = onStartDailyCircuit,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("start_daily_circuit_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (ringsDone >= 4) {
                                "Ripeti Rituale (${energyCheckIn.shortLabelIt})"
                            } else {
                                "Avvia Rituale ${energyCheckIn.shortLabelIt} (${energyCheckIn.stageCount} tappe)"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                }
            }
            }
            }

            val weeklyAndBalanceBlock: @Composable () -> Unit = {
                StaggeredEntrance(index = 1) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Feature #3: Flexible Weekly Goal Bar (3 / 5 / 7 days)
                    WeeklyGoalBarCard(
                        progress = weeklyGoalProgress,
                        onSelectTargetDays = onSelectWeeklyGoalTarget
                    )

            // Idea #3: Smart Cognitive Balance & Anti-Fatigue Recovery Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    style.cardBorderWidth,
                    if (balanceInsight.needsRecoveryBreak) pillars.memory else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cognitive_balance_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchGame(balanceInsight.recommendedGame.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (balanceInsight.needsRecoveryBreak) Icons.Rounded.Spa else Icons.Rounded.Balance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (balanceInsight.needsRecoveryBreak) {
                                    "Recupero Consigliato • Armonia ${balanceInsight.balanceIndex}%"
                                } else {
                                    "Consiglio Smart • Armonia ${balanceInsight.balanceIndex}%"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (balanceInsight.needsRecoveryBreak) balanceInsight.recoveryReason else balanceInsight.recommendationReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Avvia esercizio consigliato",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenRecoveryBreak,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("home_recovery_break_button")
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pausa 45s", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onLaunchMicroSpark,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("home_micro_spark_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lampo 60s", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
                }
                }
            }

            val calibrationBannerBlock: @Composable () -> Unit = {
            // Optional Calibration Reminder Banner if user skipped earlier
            if (!profile.calibrationCompleted) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCalibration() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calibrazione Iniziale disponibile",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "4 micro-sfide (~2 min) per tarare subito il Radar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
            }

            val exclusiveExperiencesBlock: @Composable () -> Unit = {
                StaggeredEntrance(index = 2) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Extra Bonus & Differentiating Spotlight Quick Access
                    Text(
                        text = "Esperienze Esclusive AllenaMente",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BonusQuickCard(
                    title = "Laboratorio Relazionale",
                    subtitle = "Empatia • Vita Reale",
                    icon = Icons.Rounded.Forum,
                    accent = pillars.empathy,
                    onClick = { onLaunchGame("social-empathy-lab") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_social_empathy_card")
                )
                BonusQuickCard(
                    title = "Torneo Fair-Seed",
                    subtitle = "Sfida Settimanale",
                    icon = Icons.Rounded.EmojiEvents,
                    accent = pillars.logic,
                    onClick = onOpenWeeklyTournament,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_weekly_tournament_card")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BonusQuickCard(
                    title = "Circuito Sinaptico",
                    subtitle = "Logica • BFS 90°",
                    icon = Icons.Rounded.Memory,
                    accent = pillars.memory,
                    onClick = { onLaunchGame("neural-circuit") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_neural_circuit_card")
                )
                BonusQuickCard(
                    title = "Bussola Empatica",
                    subtitle = "Empatia • Director",
                    icon = Icons.Rounded.Explore,
                    accent = pillars.reflex,
                    onClick = { onLaunchGame("perspective-compass") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_perspective_compass_card")
                )
            }
                }
                }
            }

            val feedbackCardBlock: @Composable () -> Unit = {
            StaggeredEntrance(index = 3) {
            val feedbackInteraction = remember { MutableInteractionSource() }
            // Direct Developer Feedback Card (stored in Firestore /feedback)
            Surface(
                onClick = onOpenFeedback,
                interactionSource = feedbackInteraction,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(style.cardBorderWidth, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePressScale(feedbackInteraction, pressedScale = 0.975f)
                    .testTag("open_feedback_dialog_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Feedback,
                            contentDescription = "Invia feedback al team",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Feedback per il Team",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Segnala un problema o suggerisci un miglioramento",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Scrivi",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            }
            }

            if (adaptive.useTwoPaneLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_tablet_two_pane"),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1.12f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        heroCircuitBlock()
                        calibrationBannerBlock()
                        feedbackCardBlock()
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        weeklyAndBalanceBlock()
                        exclusiveExperiencesBlock()
                    }
                }
            } else {
                heroCircuitBlock()
                weeklyAndBalanceBlock()
                calibrationBannerBlock()
                exclusiveExperiencesBlock()
                feedbackCardBlock()
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DailyRingBadge(label: String, completed: Boolean, accent: Color) {
    val sweep by animateFloatAsState(
        targetValue = if (completed) 360f else 54f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessLow
        ),
        label = label
    )
    val iconScale by animateFloatAsState(
        targetValue = if (completed) 1.08f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "${label}_scale"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(58.dp)) {
                val strokePx = 6.5.dp.toPx()
                if (completed) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent)
                        ),
                        radius = size.minDimension * 0.62f
                    )
                }
                drawArc(
                    color = accent.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(accent.copy(alpha = 0.72f), accent, accent)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            if (completed) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "$label completato",
                    tint = accent,
                    modifier = Modifier
                        .size(23.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
            } else {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = "$label da completare",
                    tint = accent.copy(alpha = 0.68f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (completed) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (completed) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun BonusQuickCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalStyleTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(style.cardBorderWidth, accent.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (style.cardBorderWidth > 1.dp) 0.dp else 2.dp),
        modifier = modifier.tactilePressScale(interactionSource, pressedScale = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.12f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
