package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AchievementBadge
import com.example.engine.CalendarDayStatus
import com.example.engine.MonthlyCalendarModel
import com.example.engine.WeeklyGoalProgress
import com.example.engine.WeeklyGoalStore
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalStyleTokens
import com.example.ui.theme.border

/**
 * Flexible Weekly Goal card (3 / 5 / 7 days) showing Mon-Sun activity dots & target chips.
 */
@Composable
fun WeeklyGoalBarCard(
    progress: WeeklyGoalProgress,
    onSelectTargetDays: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillars = LocalPillarColors.current
    val style = LocalStyleTokens.current
    val ratio = (progress.activeDaysThisWeek.toFloat() / progress.targetDays.coerceAtLeast(1)).coerceIn(0f, 1f)

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = style.border(if (progress.goalReached) pillars.success.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_goal_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (progress.goalReached) Icons.Rounded.EmojiEvents else Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = if (progress.goalReached) pillars.success else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Obiettivo settimanale",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (progress.goalReached) {
                                "Traguardo raggiunto (${progress.activeDaysThisWeek}/${progress.targetDays} giorni)"
                            } else {
                                "${progress.activeDaysThisWeek} su ${progress.targetDays} giorni attivi questa settimana"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LinearWavyProgressIndicator(
                progress = { ratio },
                color = if (progress.goalReached) pillars.success else MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )

            // Mon..Sun dots (label appears once below each circle for clarity and accessibility)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                progress.weekDayLabelsDone.forEach { (label, done) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = if (done) "$label completato" else "$label non completato"
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) pillars.success else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = onAccent(pillars.success),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ritmo:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                WeeklyGoalStore.ALLOWED_TARGETS.forEach { target ->
                    FilterChip(
                        selected = progress.targetDays == target,
                        onClick = { onSelectTargetDays(target) },
                        label = { Text("${target}g / sett") },
                        modifier = Modifier.testTag("weekly_goal_chip_$target")
                    )
                }
            }
        }
    }
}

/**
 * Visual Monthly Habit Calendar powered by Firestore/local DailyStats.
 */
@Composable
fun MonthlyHabitCalendarCard(
    calendar: MonthlyCalendarModel,
    modifier: Modifier = Modifier
) {
    val pillars = LocalPillarColors.current
    val style = LocalStyleTokens.current
    val headers = listOf("L", "M", "M", "G", "V", "S", "D")

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = style.border(MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_habit_calendar_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "Calendario costanza · ${calendar.monthTitleIt}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${calendar.activeDaysCount} giorni attivi · ${calendar.perfectDaysCount} giorni 4/4",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Weekday header row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                headers.forEach { h ->
                    Text(
                        text = h,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar rows
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                calendar.cells.chunked(7).forEach { weekRow ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        weekRow.forEach { cell ->
                            if (cell.dayOfMonth == null) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val bg = when (cell.status) {
                                    CalendarDayStatus.PERFECT -> pillars.success
                                    CalendarDayStatus.ACTIVE -> MaterialTheme.colorScheme.primary
                                    CalendarDayStatus.FREEZE -> pillars.streakIce
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                                }
                                val fg = when (cell.status) {
                                    CalendarDayStatus.PERFECT -> onAccent(pillars.success)
                                    CalendarDayStatus.ACTIVE -> MaterialTheme.colorScheme.onPrimary
                                    CalendarDayStatus.FREEZE -> onAccent(pillars.streakIce)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg)
                                        .then(
                                            if (cell.isToday) {
                                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp))
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${cell.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        fontWeight = if (cell.isToday || cell.status == CalendarDayStatus.PERFECT) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendDot(pillars.success, "4/4 Anelli")
                CalendarLegendDot(MaterialTheme.colorScheme.primary, "Attivo")
                CalendarLegendDot(pillars.streakIce, "Ghiaccio")
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Deterministic Milestone Achievements Showcase (12 badges).
 */
@Composable
fun AchievementsShowcaseCard(
    badges: List<AchievementBadge>,
    modifier: Modifier = Modifier
) {
    val pillars = LocalPillarColors.current
    val style = LocalStyleTokens.current
    val unlockedCount = badges.count { it.unlocked }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = style.border(MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("achievements_showcase_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = pillars.logic)
                    Text(
                        text = "Bacheca Medaglie",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$unlockedCount/${badges.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { badge ->
                            val bg = if (badge.unlocked) {
                                pillars.logic.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                            val border = if (badge.unlocked) {
                                pillars.logic.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("badge_${badge.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                            contentDescription = if (badge.unlocked) "Medaglia sbloccata" else "Medaglia bloccata",
                                            tint = if (badge.unlocked) pillars.logic else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = badge.progressLabelIt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (badge.unlocked) pillars.logic else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = badge.titleIt,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = badge.descriptionIt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact score sparkline used inside the Pre-Game Detail Sheet to show personal trend for a single game.
 */
@Composable
fun GameMiniTrendSparkline(
    scores: List<Int>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    if (scores.size < 2) return
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val padX = 10.dp.toPx()
        val padY = 8.dp.toPx()
        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
        val minVal = (scores.minOrNull() ?: 0).toFloat()
        val maxVal = (scores.maxOrNull() ?: 100).toFloat()
        val range = (maxVal - minVal).coerceAtLeast(10f)

        // Subtle baseline
        drawLine(
            color = gridColor,
            start = Offset(padX, size.height - padY),
            end = Offset(size.width - padX, size.height - padY),
            strokeWidth = 1.dp.toPx()
        )

        val stepX = usableW / (scores.size - 1).coerceAtLeast(1)
        val path = Path()
        val points = scores.mapIndexed { idx, v ->
            val x = padX + idx * stepX
            val normY = ((v - minVal) / range).coerceIn(0f, 1f)
            val y = size.height - padY - normY * usableH
            Offset(x, y)
        }
        points.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = path,
            color = accent,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        points.forEach { pt ->
            drawCircle(color = accent, radius = 3.5.dp.toPx(), center = pt)
        }
    }
}
