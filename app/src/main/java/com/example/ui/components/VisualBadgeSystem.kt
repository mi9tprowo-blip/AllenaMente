package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.BadgeTier
import com.example.engine.AchievementBadge
import com.example.ui.theme.LocalStyleTokens
import com.example.ui.theme.border
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class BadgeFilter(val labelIt: String, val tagSuffix: String) {
    ALL("Tutti", "all"),
    UNLOCKED("Sbloccati", "unlocked"),
    LOCKED("In corso", "locked")
}

private data class TierPalette(
    val primary: Color,
    val secondary: Color,
    val rimLight: Color,
    val rimDark: Color
)

@Composable
private fun tierPalette(tier: BadgeTier): TierPalette = when (tier) {
    BadgeTier.BRONZE -> TierPalette(
        primary = Color(0xFFCD7F32),
        secondary = Color(0xFF8C4A1B),
        rimLight = Color(0xFFF4C089),
        rimDark = Color(0xFF6B3610)
    )
    BadgeTier.SILVER -> TierPalette(
        primary = Color(0xFF7B90A6),
        secondary = Color(0xFF475B70),
        rimLight = Color(0xFFDCE6F2),
        rimDark = Color(0xFF394B5E)
    )
    BadgeTier.GOLD -> TierPalette(
        primary = Color(0xFFE5A91C),
        secondary = Color(0xFFB37400),
        rimLight = Color(0xFFFFE699),
        rimDark = Color(0xFF8A5600)
    )
    BadgeTier.PLATINUM -> TierPalette(
        primary = Color(0xFF6C63FF),
        secondary = Color(0xFF00A8B5),
        rimLight = Color(0xFFD2F4FF),
        rimDark = Color(0xFF3A2F9E)
    )
}

fun badgeIconFor(badgeId: String): ImageVector = when (badgeId) {
    "first_spark" -> Icons.Rounded.Bolt
    "four_rings_day" -> Icons.Rounded.Verified
    "week_streak" -> Icons.Rounded.LocalFireDepartment
    "accuracy_100" -> Icons.Rounded.GpsFixed
    "explorer_5" -> Icons.Rounded.Explore
    "catalog_10" -> Icons.Rounded.MilitaryTech
    "zen_mind" -> Icons.Rounded.SelfImprovement
    "empathy_heart" -> Icons.Rounded.Favorite
    "harmony_85" -> Icons.Rounded.Balance
    "level_5" -> Icons.AutoMirrored.Rounded.TrendingUp
    "sessions_20" -> Icons.Rounded.WorkspacePremium
    "speed_750" -> Icons.Rounded.Speed
    else -> Icons.Rounded.EmojiEvents
}

private fun formatUnlockDateIt(epochMs: Long?): String? {
    if (epochMs == null || epochMs <= 0L) return null
    return SimpleDateFormat("d MMM yyyy", Locale.ITALIAN).format(Date(epochMs))
}

/**
 * Custom metallic / vector medallion drawn with Canvas + Material Symbols.
 * Unlocked badges display a scalloped tier crest with specular shine; locked badges
 * show a live completion arc around a muted crest.
 */
@Composable
fun BadgeMedallion(
    badge: AchievementBadge,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val palette = tierPalette(badge.tier)
    val lockedTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val lockedCoreColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val lockedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val lockChipBg = MaterialTheme.colorScheme.surface
    val lockChipBorder = MaterialTheme.colorScheme.outlineVariant
    val icon = remember(badge.id) { badgeIconFor(badge.id) }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            if (badge.unlocked) {
                // Soft ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.primary.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )

                // 12-point scalloped crest silhouette
                val crestOuter = radius * 0.90f
                val crestInner = radius * 0.80f
                val points = 24
                val crestPath = Path().apply {
                    for (i in 0 until points) {
                        val angle = (i * 2.0 * PI / points) - PI / 2.0
                        val r = if (i % 2 == 0) crestOuter else crestInner
                        val x = center.x + (r * cos(angle)).toFloat()
                        val y = center.y + (r * sin(angle)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(
                    path = crestPath,
                    brush = Brush.linearGradient(
                        colors = listOf(palette.rimLight, palette.rimDark),
                        start = Offset(0f, 0f),
                        end = Offset(this.size.width, this.size.height)
                    )
                )

                // Inner vibrant medallion core
                val innerRadius = radius * 0.72f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(palette.primary, palette.secondary),
                        start = Offset(center.x - innerRadius, center.y - innerRadius),
                        end = Offset(center.x + innerRadius, center.y + innerRadius)
                    ),
                    radius = innerRadius,
                    center = center
                )

                // Crisp metallic inner hairline ring
                drawCircle(
                    color = palette.rimLight.copy(alpha = 0.65f),
                    radius = innerRadius * 0.86f,
                    center = center,
                    style = Stroke(width = (radius * 0.055f).coerceAtLeast(1.2f))
                )

                // Subtle top-left specular arc
                val arcInset = center.x - innerRadius * 0.78f
                val arcSize = innerRadius * 1.56f
                drawArc(
                    color = Color.White.copy(alpha = 0.35f),
                    startAngle = 205f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(arcInset, center.y - innerRadius * 0.78f),
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = (radius * 0.08f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
                )
            } else {
                // Muted circular crest + live progress sweep ring
                val ringRadius = radius * 0.84f
                val strokeW = (radius * 0.11f).coerceAtLeast(3f)

                drawCircle(
                    color = lockedCoreColor,
                    radius = ringRadius - strokeW * 0.5f,
                    center = center
                )
                drawCircle(
                    color = lockedTrackColor,
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = strokeW)
                )
                val sweep = 360f * badge.progressFraction
                if (sweep > 2f) {
                    val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                    drawArc(
                        color = palette.primary.copy(alpha = 0.78f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (badge.unlocked) Color.White else lockedIconColor,
            modifier = Modifier.size(size * 0.42f)
        )

        if (!badge.unlocked) {
            Surface(
                shape = CircleShape,
                color = lockChipBg,
                border = BorderStroke(1.dp, lockChipBorder),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.30f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(size * 0.17f)
                    )
                }
            }
        }
    }
}

/**
 * Rich visual badge showcase card used in the Profile section (and Results profile tab).
 * Displays Firestore-synced unlock state, tier summary, filter chips, 3-column visual medallion
 * cabinet, and tap-to-inspect milestone detail dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileBadgesSection(
    badges: List<AchievementBadge>,
    isCloudSynced: Boolean,
    modifier: Modifier = Modifier
) {
    val style = LocalStyleTokens.current
    var selectedFilter by remember { mutableStateOf(BadgeFilter.ALL) }
    var inspectedBadge by remember { mutableStateOf<AchievementBadge?>(null) }

    val unlockedCount = remember(badges) { badges.count { it.unlocked } }
    val completionRatio = remember(badges, unlockedCount) {
        if (badges.isEmpty()) 0f else unlockedCount.toFloat() / badges.size.toFloat()
    }
    val filteredBadges = remember(badges, selectedFilter) {
        when (selectedFilter) {
            BadgeFilter.ALL -> badges
            BadgeFilter.UNLOCKED -> badges.filter { it.unlocked }
            BadgeFilter.LOCKED -> badges.filter { !it.unlocked }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = style.border(MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_badges_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Title + Cloud sync badge + Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Medaglie & Traguardi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCloudSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isCloudSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isCloudSynced) "Sincronizzati su Firestore" else "Modalità locale",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$unlockedCount/${badges.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Overall completion bar
            LinearProgressIndicator(
                progress = { completionRatio },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            // Tier summary strip (Bronzo / Argento / Oro / Platino)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeTier.entries.forEach { tier ->
                    val pal = tierPalette(tier)
                    val tierTotal = badges.count { it.tier == tier }
                    val tierEarned = badges.count { it.tier == tier && it.unlocked }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = pal.primary.copy(alpha = if (tierEarned > 0) 0.14f else 0.06f),
                        border = BorderStroke(
                            1.dp,
                            if (tierEarned > 0) pal.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$tierEarned/$tierTotal",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (tierEarned > 0) pal.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tier.labelIt,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Filter Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BadgeFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        BadgeFilter.ALL -> badges.size
                        BadgeFilter.UNLOCKED -> unlockedCount
                        BadgeFilter.LOCKED -> badges.size - unlockedCount
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text("${filter.labelIt} ($count)") },
                        modifier = Modifier.testTag("badge_filter_${filter.tagSuffix}")
                    )
                }
            }

            if (filteredBadges.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (selectedFilter == BadgeFilter.UNLOCKED) {
                            "Completa la tua prima sessione per sbloccare il primo badge e salvarlo nel profilo!"
                        } else {
                            "Complimenti! Hai sbloccato tutte le medaglie disponibili."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                // 3-column visual medallion showcase
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredBadges.chunked(3).forEach { rowBadges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowBadges.forEach { badge ->
                                BadgeShowcaseTile(
                                    badge = badge,
                                    onClick = { inspectedBadge = badge },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowBadges.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedBadge?.let { badge ->
        BadgeDetailDialog(
            badge = badge,
            isCloudSynced = isCloudSynced,
            onDismiss = { inspectedBadge = null }
        )
    }
}

@Composable
private fun BadgeShowcaseTile(
    badge: AchievementBadge,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = tierPalette(badge.tier)
    val tileBg = if (badge.unlocked) {
        palette.primary.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val tileBorder = if (badge.unlocked) {
        palette.primary.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val statusDesc = if (badge.unlocked) "Sbloccato" else "Bloccato, progresso ${badge.progressLabelIt}"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tileBg,
        border = BorderStroke(1.dp, tileBorder),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${badge.titleIt}, livello ${badge.tier.labelIt}, $statusDesc"
            }
            .testTag("badge_${badge.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BadgeMedallion(badge = badge, size = 58.dp)

            Text(
                text = badge.titleIt,
                style = MaterialTheme.typography.labelMedium,
                color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (badge.unlocked) {
                    palette.primary.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                }
            ) {
                Text(
                    text = if (badge.unlocked) badge.tier.labelIt else badge.progressLabelIt,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badge.unlocked) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun BadgeDetailDialog(
    badge: AchievementBadge,
    isCloudSynced: Boolean,
    onDismiss: () -> Unit
) {
    val palette = tierPalette(badge.tier)
    val unlockDateText = remember(badge.unlockedAtEpochMs) { formatUnlockDateIt(badge.unlockedAtEpochMs) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("badge_detail_dialog"),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadgeMedallion(badge = badge, size = 92.dp)
                Text(
                    text = badge.titleIt,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.primary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badge.tier.labelIt,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badge.category.labelIt,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = badge.descriptionIt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Avanzamento",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (badge.unlocked) "Completato" else badge.progressLabelIt,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badge.unlocked) palette.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { badge.progressFraction },
                        color = palette.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (badge.unlocked) {
                        palette.primary.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (badge.unlocked) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                badge.unlocked && unlockDateText != null && isCloudSynced ->
                                    "Sbloccato il $unlockDateText • Salvato su Firestore"
                                badge.unlocked && isCloudSynced ->
                                    "Sbloccato • Salvato nel profilo Firestore"
                                badge.unlocked ->
                                    "Sbloccato in modalità locale"
                                else ->
                                    "Continua ad allenarti per sbloccarlo"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("badge_detail_close_button")
            ) {
                Text("Chiudi")
            }
        }
    )
}

/**
 * Celebratory banner displayed on the post-session summary when one or more training
 * milestones are unlocked and persisted to Firestore.
 */
@Composable
fun NewlyUnlockedBadgesBanner(
    badges: List<AchievementBadge>,
    isCloudSynced: Boolean,
    modifier: Modifier = Modifier
) {
    if (badges.isEmpty()) return
    val leadPalette = tierPalette(badges.first().tier)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = leadPalette.primary.copy(alpha = 0.12f),
        border = BorderStroke(1.2.dp, leadPalette.primary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("newly_unlocked_badges_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = leadPalette.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (badges.size == 1) {
                        "Nuova Medaglia Sbloccata!"
                    } else {
                        "${badges.size} Nuove Medaglie Sbloccate!"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = leadPalette.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                badges.take(3).forEach { badge ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BadgeMedallion(badge = badge, size = 54.dp)
                        Text(
                            text = badge.titleIt,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = if (isCloudSynced) {
                    "Salvato nel tuo profilo Firestore"
                } else {
                    "Aggiunto alla bacheca del tuo profilo"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
