package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.example.data.model.CognitivePillar

/** Icon that represents each cognitive pillar everywhere in the app (catalog, home, results). */
fun pillarIcon(pillar: CognitivePillar): ImageVector = when (pillar) {
    CognitivePillar.LOGIC -> Icons.Rounded.GridView
    CognitivePillar.MEMORY -> Icons.Rounded.AutoAwesome
    CognitivePillar.REFLEX -> Icons.Rounded.Bolt
    CognitivePillar.EMPATHY -> Icons.Rounded.Favorite
}

private val staticPolygonShapeCache = java.util.WeakHashMap<RoundedPolygon, Shape>()

/** Static outline of a Material 3 Expressive polygon (e.g. [MaterialShapes.Cookie9Sided]). */
@Composable
fun rememberPolygonShape(polygon: RoundedPolygon): Shape =
    remember(polygon) {
        staticPolygonShapeCache.getOrPut(polygon) { MorphShape(Morph(polygon, polygon), 0f) }
    }

/** Readable content colour for a solid pillar/accent container. */
fun onAccent(accent: Color): Color = if (accent.luminance() > 0.45f) Color(0xFF1B1B1F) else Color.White

/**
 * Pillar avatar: the pillar's signature expressive shape with its icon. Used as the leading element
 * of every game row so the four pillars are recognisable by shape and colour, not only by text.
 */
@Composable
fun PillarShapeIcon(
    pillar: CognitivePillar,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    filled: Boolean = false
) {
    val accent = pillarColor(pillar)
    val shape = rememberPolygonShape(pillarShape(pillar))
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(Modifier),
        contentAlignment = Alignment.Center
    ) {
        Surface(color = if (filled) accent else accent.copy(alpha = 0.18f), modifier = Modifier.fillMaxSize()) {}
        Icon(
            pillarIcon(pillar),
            contentDescription = null,
            tint = if (filled) onAccent(accent) else accent,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

/**
 * Daily pillar badge. Not done yet: tonal circle with the pillar icon. Done: the container morphs
 * (expressive spatial spring) into the pillar's signature shape, filled with the pillar colour, and
 * the icon becomes a check.
 */
@Composable
fun DailyPillarBadge(pillar: CognitivePillar, completed: Boolean, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val accent = pillarColor(pillar)
    val container by animateColorAsState(
        targetValue = if (completed) accent else accent.copy(alpha = 0.16f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "badge_${pillar.name}"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = if (completed) "${pillar.titleIt} completato oggi" else "${pillar.titleIt} da fare"
        }
    ) {
        MorphingIconContainer(
            icon = if (completed) Icons.Rounded.Check else pillarIcon(pillar),
            active = completed,
            restShape = MaterialShapes.Circle,
            activeShape = pillarShape(pillar),
            containerColor = container,
            contentColor = if (completed) onAccent(accent) else accent,
            size = size,
            iconSize = size * 0.44f
        )
        Text(
            text = pillar.titleIt,
            style = MaterialTheme.typography.labelMedium,
            color = if (completed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (completed) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/** Section title used between groups of content (M3 "title medium" + optional trailing action). */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: (@Composable RowScope.() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        action?.invoke(this)
    }
}

private val GroupOuter = CornerSize(24.dp)
private val GroupInner = CornerSize(6.dp)

/**
 * Shape of the item at [index] in a group of [count] items: large outer corners, tight inner
 * corners, separated by 2dp gaps (Material 3 Expressive segmented list style).
 */
fun groupedItemShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(GroupOuter)
    index == 0 -> RoundedCornerShape(GroupOuter, GroupOuter, GroupInner, GroupInner)
    index == count - 1 -> RoundedCornerShape(GroupInner, GroupInner, GroupOuter, GroupOuter)
    else -> RoundedCornerShape(GroupInner)
}

/** Vertical stack of grouped rows separated by the 2dp expressive gap. */
@Composable
fun ListGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
}

/** One row of a [ListGroup]. */
@Composable
fun GroupedListItem(
    index: Int,
    count: Int,
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = com.example.ui.theme.LocalReduceMotion.current
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reduceMotion) 0.98f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "list_item_press_scale"
    )
    Surface(
        shape = groupedItemShape(index, count),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null && !reduceMotion) {
                    Modifier.graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            leading?.invoke()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing?.invoke()
            if (showChevron) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Leading icon for settings-style rows: tonal circle with an icon. */
@Composable
fun ListIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(Modifier),
        contentAlignment = Alignment.Center
    ) {
        Surface(color = tint.copy(alpha = 0.14f), modifier = Modifier.fillMaxSize()) {}
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** Compact number + label tile (results summary, game detail stats). */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, accent: Color = MaterialTheme.colorScheme.primary) {
    val isDark = com.example.ui.theme.LocalStyleTokens.current.isDark
    Surface(
        shape = RoundedCornerShape(com.example.ui.theme.BentoTokens.StatCornerRadius),
        color = com.example.ui.theme.BentoTokens.tileFill(accent, isDark),
        border = androidx.compose.foundation.BorderStroke(
            com.example.ui.theme.BentoTokens.TileBorderWidth,
            com.example.ui.theme.BentoTokens.tileBorder(accent, active = false)
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-screen secondary destination (detail pages reached from a list row). Collapsing top app bar
 * with back arrow; content is a centred, width-limited lazy column.
 */
@Composable
fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = actions,
                windowInsets = WindowInsets(0),
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = com.example.ui.theme.BentoTokens.SubScreenBottomSafePadding
                ),
                verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing),
                content = content
            )
        }
    }
}

/** Bottom breathing room so the last item never sits under the floating navigation bar. */
fun LazyListScope.bottomSpacer() {
    item { Spacer(Modifier.height(com.example.ui.theme.BentoTokens.BottomBarSafePadding)) }
}

/**
 * Top-level tab screen: Material 3 Expressive large flexible top app bar (title + subtitle) that
 * collapses on scroll, with the profile avatar as the only global action.
 */
@Composable
fun MainTabScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            androidx.compose.material3.LargeFlexibleTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                subtitle = if (subtitle != null) {
                    { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                } else {
                    null
                },
                actions = actions,
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = com.example.ui.theme.BentoTokens.BottomBarSafePadding
                ),
                verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing),
                content = content
            )
        }
    }
}

/** Circular avatar with the user's initial: opens Profilo & impostazioni. */
@Composable
fun ProfileAvatarButton(name: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .padding(end = 4.dp)
            .semantics { contentDescription = "Profilo e impostazioni" }
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(rememberPolygonShape(MaterialShapes.Cookie9Sided)),
            contentAlignment = Alignment.Center
        ) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxSize()) {}
            Text(
                text = name.trim().firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
