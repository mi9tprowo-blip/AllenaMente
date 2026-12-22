package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CoachVerdict
import com.example.data.model.DailyStat
import com.example.data.model.TrainingSession
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.gameById
import com.example.engine.AchievementBadge
import com.example.engine.EditorialCardExporter
import com.example.engine.HabitAndAchievementsEngine
import com.example.engine.ScoreNormalizer
import com.example.engine.WeeklyStoryEngine
import com.example.ui.components.CognitiveRadarChart
import com.example.ui.components.GameMiniTrendSparkline
import com.example.ui.components.GroupedListItem
import com.example.ui.components.ListGroup
import com.example.ui.components.ListIcon
import com.example.ui.components.MainTabScaffold
import com.example.ui.components.MonthlyHabitCalendarCard
import com.example.ui.components.PerformanceTimelineChart
import com.example.ui.components.PillarShapeIcon
import com.example.ui.components.ProfileAvatarButton
import com.example.ui.components.ProfileBadgesSection
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.components.SubScreenScaffold
import com.example.ui.components.WeeklyGoalBarCard
import com.example.ui.components.pillarColor
import com.example.ui.theme.LocalPillarColors

private enum class ProgressPage(val title: String) {
    STORY("Storia della settimana"),
    BADGES("Medaglie"),
    CALENDAR("Costanza"),
    TREND("Andamento"),
    HISTORY("Partite giocate")
}

/**
 * "Progressi": three headline numbers, the pillar balance, the AI coach. Everything that used to be
 * stacked below (weekly story, goal + monthly calendar + 12 badges, collapsible "deep dive",
 * 15 session rows) is now a list of entries opening dedicated sub-screens.
 */
@Composable
fun ProgressScreen(
    profile: UserProfile,
    sessions: List<TrainingSession>,
    dailyStats: List<DailyStat>,
    badges: List<AchievementBadge>,
    isCloudSynced: Boolean,
    balanceIndex: Int,
    weeklyGoalTarget: Int,
    onSelectWeeklyGoalTarget: (Int) -> Unit,
    coachState: UiState<CoachVerdict>,
    onRequestAiCoach: (forceRefresh: Boolean) -> Unit,
    onLaunchRecommendedGame: (gameId: String) -> Unit,
    onShareCard: () -> Unit,
    onOpenProfile: () -> Unit
) {
    var pageName by rememberSaveable { mutableStateOf<String?>(null) }
    val page = pageName?.let { ProgressPage.valueOf(it) }
    BackHandler(enabled = page != null) { pageName = null }
    val motion = MaterialTheme.motionScheme

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState != null
            (fadeIn(motion.defaultEffectsSpec()) + slideInHorizontally(motion.defaultSpatialSpec()) { if (forward) it / 6 else -it / 6 })
                .togetherWith(fadeOut(motion.fastEffectsSpec()) + slideOutHorizontally(motion.defaultSpatialSpec()) { if (forward) -it / 6 else it / 6 })
        },
        label = "progress_pages"
    ) { current ->
        when (current) {
            null -> ProgressOverview(
                profile, sessions, badges, balanceIndex, coachState, onRequestAiCoach,
                onLaunchRecommendedGame, onOpenProfile, onOpenPage = { pageName = it.name }
            )
            else -> ProgressSubPage(
                page = current,
                profile = profile,
                sessions = sessions,
                dailyStats = dailyStats,
                badges = badges,
                isCloudSynced = isCloudSynced,
                balanceIndex = balanceIndex,
                weeklyGoalTarget = weeklyGoalTarget,
                onSelectWeeklyGoalTarget = onSelectWeeklyGoalTarget,
                onShareCard = onShareCard,
                onBack = { pageName = null }
            )
        }
    }
}

@Composable
private fun ProgressOverview(
    profile: UserProfile,
    sessions: List<TrainingSession>,
    badges: List<AchievementBadge>,
    balanceIndex: Int,
    coachState: UiState<CoachVerdict>,
    onRequestAiCoach: (Boolean) -> Unit,
    onLaunchRecommendedGame: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPage: (ProgressPage) -> Unit
) {
    val pillars = LocalPillarColors.current
    val avgAccuracy = remember(sessions) { if (sessions.isEmpty()) null else sessions.map { it.accuracyPercent }.average().toInt() }
    val unlockedBadges = remember(badges) { badges.count { it.unlocked } }

    MainTabScaffold(
        title = "Progressi",
        subtitle = "Gioco e benessere, senza valore clinico",
        actions = { ProfileAvatarButton(profile.displayName, onOpenProfile) }
    ) {
        item(key = "stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("${profile.bestStreak}", "Serie record", Modifier.weight(1f), pillars.streakFlame)
                StatTile(avgAccuracy?.let { "$it%" } ?: "—", "Precisione", Modifier.weight(1f), pillars.memory)
                StatTile("${profile.speedIndex}", "Velocità", Modifier.weight(1f), MaterialTheme.colorScheme.primary)
            }
        }

        item(key = "balance") {
            val isDark = com.example.ui.theme.LocalStyleTokens.current.isDark
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.HeroCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = androidx.compose.foundation.BorderStroke(
                    com.example.ui.theme.BentoTokens.TileBorderWidth,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Equilibrio tra i pilastri", style = MaterialTheme.typography.titleMedium)
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Armonia $balanceIndex%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        "Più è alta l'armonia, più alleni le 4 aree in modo uniforme.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CognitiveRadarChart(
                        logicScore = profile.logicScore,
                        memoryScore = profile.memoryScore,
                        reflexScore = profile.reflexScore,
                        empathyScore = profile.empathyScore
                    )
                }
            }
        }

        item(key = "coach") { CoachCard(coachState, onRequestAiCoach, onLaunchRecommendedGame) }

        item(key = "more_header") { SectionHeader("Approfondisci") }
        item(key = "more") {
            val rows = listOf(
                Triple(ProgressPage.STORY, Icons.Rounded.AutoStories, "Il riassunto da condividere"),
                Triple(ProgressPage.BADGES, Icons.Rounded.MilitaryTech, "$unlockedBadges su ${badges.size} ottenute"),
                Triple(ProgressPage.CALENDAR, Icons.Rounded.CalendarMonth, "Obiettivo settimanale e calendario"),
                Triple(ProgressPage.TREND, Icons.AutoMirrored.Rounded.ShowChart, "Punteggi giorno per giorno"),
                Triple(ProgressPage.HISTORY, Icons.Rounded.History, "${sessions.size} partite registrate")
            )
            ListGroup {
                rows.forEachIndexed { i, (page, icon, sub) ->
                    GroupedListItem(
                        index = i,
                        count = rows.size,
                        headline = page.title,
                        supporting = sub,
                        leading = { ListIcon(icon) },
                        showChevron = true,
                        onClick = { onOpenPage(page) },
                        modifier = Modifier.testTag("progress_row_${page.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachCard(
    coachState: UiState<CoachVerdict>,
    onRequestAiCoach: (Boolean) -> Unit,
    onLaunchRecommendedGame: (String) -> Unit
) {
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.HeroCornerRadius),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = androidx.compose.foundation.BorderStroke(
            com.example.ui.theme.BentoTokens.TileBorderWidth,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(7.dp)
                    )
                }
                Text(
                    "Coach AI",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
                if (coachState is UiState.Success || coachState is UiState.Error) {
                    IconButton(onClick = { onRequestAiCoach(true) }, modifier = Modifier.testTag("refresh_ai_coach_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Aggiorna analisi", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
            when (coachState) {
                is UiState.Idle -> {
                    Text(
                        "Un'analisi dei tuoi 4 pilastri con un consiglio sul prossimo esercizio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Button(
                        onClick = { onRequestAiCoach(false) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.testTag("start_ai_coach_button")
                    ) { Text("Chiedi al coach") }
                }
                is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LoadingIndicator(modifier = Modifier.size(40.dp))
                    Text("Sto leggendo le tue ultime partite…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                is UiState.Error -> Text(coachState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val v = coachState.data
                    val rec = gameById(v.recommendedGameId)
                    Text(v.headline, style = MaterialTheme.typography.titleLargeEmphasized, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(v.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("Consiglio: ${v.actionableTip}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Button(onClick = { onLaunchRecommendedGame(rec.id) }, shapes = ButtonDefaults.shapes()) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Gioca ${rec.titleIt}")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressSubPage(
    page: ProgressPage,
    profile: UserProfile,
    sessions: List<TrainingSession>,
    dailyStats: List<DailyStat>,
    badges: List<AchievementBadge>,
    isCloudSynced: Boolean,
    balanceIndex: Int,
    weeklyGoalTarget: Int,
    onSelectWeeklyGoalTarget: (Int) -> Unit,
    onShareCard: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val story = remember(page, profile, sessions, dailyStats, balanceIndex) {
        if (page == ProgressPage.STORY) {
            WeeklyStoryEngine.generate(
                profile = profile,
                sessions = sessions,
                dailyStats = dailyStats,
                balanceIndex = balanceIndex,
                isEnglish = java.util.Locale.getDefault().language == "en"
            )
        } else null
    }
    val weeklyGoal = remember(page, dailyStats, weeklyGoalTarget) {
        if (page == ProgressPage.CALENDAR) HabitAndAchievementsEngine.evaluateWeeklyGoal(dailyStats, weeklyGoalTarget) else null
    }
    val monthlyCalendar = remember(page, dailyStats, profile.lastFreezeUsedDate) {
        if (page == ProgressPage.CALENDAR) HabitAndAchievementsEngine.buildMonthlyCalendar(dailyStats, profile.lastFreezeUsedDate) else null
    }
    SubScreenScaffold(title = page.title, onBack = onBack) {
        when (page) {
            ProgressPage.STORY -> if (story != null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth().testTag("weekly_story_card")
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(story.headlineIt, style = MaterialTheme.typography.headlineSmallEmphasized, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(story.narrativeIt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(
                            if (story.sessionsThisWeek == 0) "—" else story.peakTimeWindowIt.substringBefore(" (").trim(),
                            "Momento migliore",
                            Modifier.weight(1f)
                        )
                        StatTile(story.blindSpotPillarIt, "Da allenare", Modifier.weight(1f), MaterialTheme.colorScheme.tertiary)
                    }
                }
                item {
                    Button(
                        onClick = {
                            onShareCard()
                            EditorialCardExporter.shareWeeklyStoryImage(context = context, profile = profile, story = story)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight).testTag("share_weekly_story_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Condividi come immagine")
                    }
                }
            }

            ProgressPage.BADGES -> item { ProfileBadgesSection(badges = badges, isCloudSynced = isCloudSynced) }

            ProgressPage.CALENDAR -> {
                if (weeklyGoal != null) {
                    item {
                        WeeklyGoalBarCard(
                            progress = weeklyGoal,
                            onSelectTargetDays = onSelectWeeklyGoalTarget
                        )
                    }
                }
                if (monthlyCalendar != null) {
                    item { MonthlyHabitCalendarCard(calendar = monthlyCalendar) }
                }
            }

            ProgressPage.TREND -> {
                item {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) { PerformanceTimelineChart(dailyStats = dailyStats) }
                    }
                }
                item {
                    TextButton(
                        onClick = {
                            onShareCard()
                            EditorialCardExporter.shareNeuralPassImage(context = context, profile = profile, balanceIndex = balanceIndex)
                        },
                        modifier = Modifier.testTag("share_neural_pass_png_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Condividi il tuo profilo")
                    }
                }
            }

            ProgressPage.HISTORY -> {
                if (sessions.isEmpty()) {
                    item {
                        Text(
                            "Nessuna partita ancora. Inizia dall'allenamento di oggi.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    val byGame = sessions
                        .groupBy { it.gameId }
                        .entries
                        .sortedByDescending { it.value.size }
                        .take(8)
                    if (byGame.isNotEmpty()) {
                        item {
                            SectionHeader(androidx.compose.ui.res.stringResource(com.example.R.string.history_by_game_title))
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing)) {
                                byGame.forEach { (gameId, list) ->
                                    val g = gameById(gameId)
                                    val accent = pillarColor(g.pillar)
                                    val chronological = list.take(12).reversed()
                                    val scores = chronological.map { ScoreNormalizer.normalize(gameId, it.score) }
                                    val bestScore = scores.maxOrNull() ?: 0
                                    val avgAcc = list.map { it.accuracyPercent }.average().toInt().coerceIn(0, 100)
                                    val isDark = com.example.ui.theme.LocalStyleTokens.current.isDark
                                    androidx.compose.material3.Surface(
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.StatCornerRadius),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = androidx.compose.foundation.BorderStroke(
                                            com.example.ui.theme.BentoTokens.TileBorderWidth,
                                            accent.copy(alpha = if (isDark) 0.35f else 0.25f)
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("history_game_trend_$gameId")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                PillarShapeIcon(g.pillar, size = 34.dp)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = g.titleIt,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = androidx.compose.ui.res.stringResource(
                                                            com.example.R.string.history_game_meta_fmt,
                                                            list.size,
                                                            bestScore,
                                                            avgAcc
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (scores.size >= 2) {
                                                GameMiniTrendSparkline(
                                                    scores = scores,
                                                    accent = accent,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionHeader(androidx.compose.ui.res.stringResource(com.example.R.string.history_recent_title))
                    }
                    val shown = sessions.take(50)
                    item {
                        ListGroup {
                            shown.forEachIndexed { i, s ->
                                val g = gameById(s.gameId)
                                GroupedListItem(
                                    index = i,
                                    count = shown.size,
                                    headline = g.titleIt,
                                    supporting = "${s.dateKey} · liv. ${s.level} · ${s.accuracyPercent}%" + if (s.zenModeUsed) " · senza timer" else "",
                                    leading = { PillarShapeIcon(g.pillar, size = 40.dp) },
                                    trailing = { Text("${s.score}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
